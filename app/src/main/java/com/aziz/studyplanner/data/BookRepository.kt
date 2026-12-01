package com.aziz.studyplanner.data

import com.aziz.studyplanner.data.remote.BookDoc
import com.aziz.studyplanner.data.remote.BookSearchResponse
import com.aziz.studyplanner.data.remote.OpenLibraryApi
import retrofit2.HttpException

/**
 * Entry point for book data. The ViewModel only knows this interface, never Retrofit.
 *
 * Errors are thrown as [java.io.IOException] (no connection, timeout) or [ApiException]
 * (the server answered with an error code), so the ViewModel can show a matching message.
 */
interface BookRepository {
    suspend fun searchBooks(query: String): BookSearchResult
}

/** The server answered, but with an HTTP error such as 404 or 503. */
class ApiException(val code: Int, message: String) : Exception(message)

/** [BookRepository] backed by the Open Library REST API through Retrofit. */
class NetworkBookRepository(
    private val api: OpenLibraryApi,
) : BookRepository {

    override suspend fun searchBooks(query: String): BookSearchResult {
        val response = try {
            api.searchBooks(query.trim())
        } catch (e: HttpException) {
            throw ApiException(e.code(), "HTTP ${e.code()} ${e.message()}")
        }
        return response.toSearchResult()
    }
}

/** DTO → domain mapping. Results without a key or title are skipped. */
fun BookSearchResponse.toSearchResult(): BookSearchResult {
    val books = docs.orEmpty().mapNotNull { it.toBook() }.distinctBy { it.id }
    return BookSearchResult(totalFound = numFound ?: books.size, books = books)
}

fun BookDoc.toBook(): Book? {
    val id = key?.takeIf { it.isNotBlank() } ?: return null
    val title = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return Book(
        id = id,
        title = title,
        authors = authorNames.orEmpty(),
        firstPublishYear = firstPublishYear,
        editionCount = editionCount ?: 1,
        pages = pagesMedian,
        coverUrl = coverId?.takeIf { it > 0 }?.let(OpenLibraryApi::coverUrl),
        subjects = subjects.orEmpty().take(MAX_SUBJECTS),
    )
}

private const val MAX_SUBJECTS = 3
