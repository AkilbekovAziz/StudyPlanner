package com.aziz.studyplanner

import com.aziz.studyplanner.data.ApiException
import com.aziz.studyplanner.data.NetworkBookRepository
import com.aziz.studyplanner.data.remote.NetworkModule
import com.aziz.studyplanner.data.remote.OpenLibraryApi
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Runs the real Retrofit + Gson setup against a local MockWebServer that answers
 * with JSON shaped like Open Library's, so no internet is needed.
 */
class OpenLibraryApiTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: NetworkBookRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val client = OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build()
        val api = NetworkModule.createOpenLibraryApi(baseUrl = server.url("/").toString(), client = client)
        repository = NetworkBookRepository(api)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun parsesResponseAndMapsToBooks() = runTest {
        server.enqueue(MockResponse().setBody(SAMPLE_JSON))

        val result = repository.searchBooks("  kotlin ")

        val request = server.takeRequest()
        assertEquals("/search.json", request.requestUrl!!.encodedPath)
        assertEquals("kotlin", request.requestUrl!!.queryParameter("q"))
        assertEquals(OpenLibraryApi.SEARCH_FIELDS, request.requestUrl!!.queryParameter("fields"))

        assertEquals(52, result.totalFound)
        // The doc without a title is skipped.
        assertEquals(listOf("Kotlin in Action", "Atomic Kotlin"), result.books.map { it.title })

        val first = result.books[0]
        assertEquals("/works/OL17818237W", first.id)
        assertEquals(listOf("Dmitry Jemerov", "Svetlana Isakova"), first.authors)
        assertEquals(2017, first.firstPublishYear)
        assertEquals(4, first.editionCount)
        assertEquals(360, first.pages)
        assertEquals("https://covers.openlibrary.org/b/id/8739161-M.jpg", first.coverUrl)
        assertEquals("https://openlibrary.org/works/OL17818237W", first.webUrl)
        assertEquals(3, first.subjects.size)

        // Missing optional fields become null / defaults instead of crashing.
        val second = result.books[1]
        assertNull(second.coverUrl)
        assertNull(second.firstPublishYear)
        assertEquals("Unknown author", second.authorsText)
        assertEquals(1, second.editionCount)
    }

    @Test
    fun emptyResponseGivesEmptyList() = runTest {
        server.enqueue(MockResponse().setBody("""{"numFound":0,"docs":[]}"""))
        val result = repository.searchBooks("qwertyuiop")
        assertEquals(0, result.totalFound)
        assertTrue(result.books.isEmpty())
    }

    @Test
    fun httpErrorBecomesApiException() = runTest {
        server.enqueue(MockResponse().setResponseCode(503).setBody("busy"))
        try {
            repository.searchBooks("kotlin")
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(503, e.code)
        }
    }

    @Test
    fun brokenConnectionBecomesIOException() = runTest {
        server.shutdown()
        try {
            repository.searchBooks("kotlin")
            fail("expected IOException")
        } catch (e: IOException) {
            // expected: the ViewModel shows "No internet connection"
        }
    }

    companion object {
        val SAMPLE_JSON = """
            {
              "numFound": 52,
              "start": 0,
              "docs": [
                {
                  "key": "/works/OL17818237W",
                  "title": "Kotlin in Action",
                  "author_name": ["Dmitry Jemerov", "Svetlana Isakova"],
                  "first_publish_year": 2017,
                  "cover_i": 8739161,
                  "edition_count": 4,
                  "number_of_pages_median": 360,
                  "subject": ["Kotlin (Computer program language)", "Java (Computer program language)", "Android", "Programming"]
                },
                { "key": "/works/OL0000001W" },
                { "key": "/works/OL20000000W", "title": "Atomic Kotlin" }
              ]
            }
        """.trimIndent()
    }
}
