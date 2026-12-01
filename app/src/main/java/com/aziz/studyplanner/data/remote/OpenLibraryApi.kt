package com.aziz.studyplanner.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit description of the Open Library search endpoint (https://openlibrary.org/dev/docs/api/search).
 * Free, no API key needed. Retrofit generates the implementation; `suspend` makes the call
 * run asynchronously with coroutines (Retrofit moves the network work off the main thread).
 */
interface OpenLibraryApi {

    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String,
        @Query("fields") fields: String = SEARCH_FIELDS,
        @Query("limit") limit: Int = PAGE_SIZE,
    ): BookSearchResponse

    companion object {
        const val BASE_URL = "https://openlibrary.org/"
        const val PAGE_SIZE = 30

        /** Only ask for the fields the app shows, which keeps the response small. */
        const val SEARCH_FIELDS =
            "key,title,author_name,first_publish_year,cover_i,edition_count,number_of_pages_median,subject"

        fun coverUrl(coverId: Long): String = "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
    }
}
