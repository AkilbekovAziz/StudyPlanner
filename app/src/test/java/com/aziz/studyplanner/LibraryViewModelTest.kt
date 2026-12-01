package com.aziz.studyplanner

import com.aziz.studyplanner.data.ApiException
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.Book
import com.aziz.studyplanner.data.BookRepository
import com.aziz.studyplanner.data.BookSearchResult
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.data.StudyTopics
import com.aziz.studyplanner.viewmodel.BooksUiState
import com.aziz.studyplanner.viewmodel.LibraryViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Fake API layer: answers from a lambda, and can hold a request open to observe the Loading state. */
class FakeBookRepository(var answer: suspend (String) -> BookSearchResult) : BookRepository {
    val queries = mutableListOf<String>()
    override suspend fun searchBooks(query: String): BookSearchResult {
        queries += query
        return answer(query)
    }
}

fun book(n: Int, title: String = "Book $n") =
    Book("/works/OL${n}W", title, listOf("Author $n"), 2000 + n, 1, 200, null, emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsDefaultTopicOnStartLoadingThenSuccess() = runTest(dispatcher) {
        val gate = CompletableDeferred<BookSearchResult>()
        val books = FakeBookRepository { gate.await() }
        val vm = LibraryViewModel(books, testRepository())

        assertEquals(BooksUiState.Loading, vm.uiState.value.books)
        assertEquals(listOf(StudyTopics.default.query), books.queries)

        gate.complete(BookSearchResult(2, listOf(book(1), book(2))))
        advanceUntilIdle()
        val state = vm.uiState.value.books as BooksUiState.Success
        assertEquals(2, state.books.size)
        assertEquals(StudyTopics.default.query, state.query)
    }

    @Test
    fun emptyResultIsSuccessWithNoBooks() = runTest(dispatcher) {
        val vm = LibraryViewModel(FakeBookRepository { BookSearchResult(0, emptyList()) }, testRepository())
        val state = vm.uiState.value.books as BooksUiState.Success
        assertTrue(state.books.isEmpty())
    }

    @Test
    fun networkErrorShowsMessageAndRetryRecovers() = runTest(dispatcher) {
        val books = FakeBookRepository { throw IOException("offline") }
        val vm = LibraryViewModel(books, testRepository())
        val error = vm.uiState.value.books as BooksUiState.Error
        assertTrue(error.message.startsWith("No internet connection"))

        books.answer = { BookSearchResult(1, listOf(book(1))) }
        vm.retry()
        assertTrue(vm.uiState.value.books is BooksUiState.Success)
        assertEquals(2, books.queries.size)
        assertEquals(books.queries[0], books.queries[1])
    }

    @Test
    fun serverErrorHasItsOwnMessage() = runTest(dispatcher) {
        val vm = LibraryViewModel(FakeBookRepository { throw ApiException(503, "busy") }, testRepository())
        val error = vm.uiState.value.books as BooksUiState.Error
        assertTrue(error.message.contains("503"))
    }

    @Test
    fun freeTextSearchAndTopicChips() = runTest(dispatcher) {
        val books = FakeBookRepository { q -> BookSearchResult(1, listOf(book(q.length))) }
        val vm = LibraryViewModel(books, testRepository())

        vm.onQueryChange("   ")
        vm.search() // blank: ignored
        assertEquals(1, books.queries.size)

        vm.onQueryChange("compose ")
        vm.search()
        assertEquals("compose", books.queries.last())
        assertEquals(null, vm.uiState.value.selectedTopic)

        val ml = StudyTopics.all.first { it.courseCode == "ML" }
        vm.selectTopic(ml)
        assertEquals(ml.query, books.queries.last())
        assertEquals("ML", vm.uiState.value.courseCode)
        assertEquals("", vm.uiState.value.query)
    }

    @Test
    fun addToPlannerSavesReadingTaskOnceThroughRepository() = runTest(dispatcher) {
        val repo = testRepository()
        val longTitle = "A Very Long Book Title About Distributed Systems Principles and Paradigms"
        val vm = LibraryViewModel(FakeBookRepository { BookSearchResult(1, listOf(book(1, longTitle))) }, repo)
        val target = (vm.uiState.value.books as BooksUiState.Success).books.single()

        val message = backgroundScope.launch { assertTrue(vm.messageFlow.first().startsWith("Added")) }
        vm.addToPlanner(target)
        vm.addToPlanner(target) // second tap does nothing
        message.join()

        val saved = repo.observeAssignments().first()
        assertEquals(1, saved.size)
        val task = saved.single()
        assertTrue(task.title.startsWith("Read: "))
        assertTrue(task.title.length <= 60)
        assertEquals("MP", task.course.code)
        assertEquals(TEST_TODAY.plusDays(7), task.dueDate)
        assertEquals(Priority.LOW, task.priority)
        assertEquals(AssignmentStatus.TODO, task.status)
        assertTrue(task.notes.contains("openlibrary.org/works/OL1W"))
        assertTrue(target.id in vm.uiState.value.addedBookIds)
    }
}
