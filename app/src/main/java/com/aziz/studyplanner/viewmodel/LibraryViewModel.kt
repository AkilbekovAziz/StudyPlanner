package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aziz.studyplanner.data.ApiException
import com.aziz.studyplanner.data.AssignmentDraft
import com.aziz.studyplanner.data.AssignmentRepository
import com.aziz.studyplanner.data.Book
import com.aziz.studyplanner.data.BookRepository
import com.aziz.studyplanner.data.CourseCatalog
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.data.StudyTopic
import com.aziz.studyplanner.data.StudyTopics
import com.aziz.studyplanner.domain.AssignmentValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/** The three states of a network request. */
sealed interface BooksUiState {
    data object Loading : BooksUiState
    data class Success(val query: String, val totalFound: Int, val books: List<Book>) : BooksUiState
    data class Error(val message: String) : BooksUiState
}

data class LibraryUiState(
    /** Text in the search box (not searched until the user submits). */
    val query: String = "",
    /** The topic chip that is selected, or null after a free-text search. */
    val selectedTopic: StudyTopic? = StudyTopics.default,
    /** Course that "Add to planner" files new reading tasks under. */
    val courseCode: String = StudyTopics.default.courseCode,
    /** What was last sent to the API, used by Retry. */
    val lastQuery: String = StudyTopics.default.query,
    val books: BooksUiState = BooksUiState.Loading,
    /** Books already added to the planner in this session, so they cannot be added twice. */
    val addedBookIds: Set<String> = emptySet(),
) {
    val topics: List<StudyTopic> get() = StudyTopics.all
    val canSearch: Boolean get() = query.isNotBlank()
}

/**
 * Library tab: searches study books through [BookRepository] (Retrofit, Open Library)
 * and turns a book into a reading task through [AssignmentRepository] (Room).
 *
 * The UI never calls Retrofit; it only reads [uiState] and calls these methods.
 */
class LibraryViewModel(
    private val bookRepository: BookRepository,
    private val assignmentRepository: AssignmentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val messages = Channel<String>(Channel.BUFFERED)
    val messageFlow: Flow<String> = messages.receiveAsFlow()

    private var searchJob: Job? = null

    init {
        // Show something useful on first open. Because this runs in the ViewModel,
        // it is not repeated on rotation: the loaded list is kept.
        load(StudyTopics.default.query)
    }

    fun onQueryChange(text: String) {
        _uiState.update { it.copy(query = text) }
    }

    /** Free-text search from the search box. */
    fun search() {
        val text = _uiState.value.query.trim()
        if (text.isEmpty()) return
        _uiState.update { it.copy(selectedTopic = null) }
        load(text)
    }

    /** A topic chip was tapped: search its subject and file new tasks under its course. */
    fun selectTopic(topic: StudyTopic) {
        _uiState.update { it.copy(selectedTopic = topic, courseCode = topic.courseCode, query = "") }
        load(topic.query)
    }

    /** Repeats the last request, used by the Retry button on the error state. */
    fun retry() = load(_uiState.value.lastQuery)

    private fun load(query: String) {
        // A new search replaces a running one, so an old slow response cannot overwrite a newer one.
        searchJob?.cancel()
        _uiState.update { it.copy(lastQuery = query, books = BooksUiState.Loading) }
        searchJob = viewModelScope.launch {
            val result = try {
                val page = bookRepository.searchBooks(query)
                BooksUiState.Success(query = query, totalFound = page.totalFound, books = page.books)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BooksUiState.Error(errorMessage(e))
            }
            _uiState.update { it.copy(books = result) }
        }
    }

    /** Saves the book as a "To do" reading task, due in a week, in the selected course. */
    fun addToPlanner(book: Book) {
        val state = _uiState.value
        if (book.id in state.addedBookIds) return
        _uiState.update { it.copy(addedBookIds = it.addedBookIds + book.id) }
        viewModelScope.launch {
            val draft = readingTaskDraft(book, state.courseCode, assignmentRepository.today().plusDays(READING_DAYS))
            try {
                assignmentRepository.addAssignment(draft)
                messages.send("Added “${draft.title}” to ${CourseCatalog.byCode(state.courseCode).name}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(addedBookIds = it.addedBookIds - book.id) }
                messages.send("Could not add the book: ${e.message}")
            }
        }
    }

    companion object {
        const val READING_DAYS = 7L

        fun errorMessage(e: Throwable): String = when (e) {
            is IOException -> "No internet connection. Check your network and try again."
            is ApiException -> "Open Library is not available right now (error ${e.code}). Try again later."
            else -> "Something went wrong while loading books."
        }

        /** Builds a form-valid assignment from a book (title 3–60 chars, notes ≤ 300). */
        fun readingTaskDraft(book: Book, courseCode: String, dueDate: java.time.LocalDate): AssignmentDraft {
            val prefix = "Read: "
            val max = AssignmentValidator.MAX_TITLE
            val title = (prefix + book.title).let { if (it.length > max) it.take(max - 1).trimEnd() + "…" else it }
            val notes = buildString {
                append("By ").append(book.authorsText)
                book.firstPublishYear?.let { append(" (").append(it).append(")") }
                book.pages?.let { append(", about ").append(it).append(" pages") }
                append(". From Open Library: ").append(book.webUrl)
            }.take(AssignmentValidator.MAX_NOTES)
            return AssignmentDraft(title = title, courseCode = courseCode, dueDate = dueDate, priority = Priority.LOW, notes = notes)
        }
    }
}
