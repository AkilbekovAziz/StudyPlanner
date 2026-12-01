package com.aziz.studyplanner.data.remote

import com.google.gson.annotations.SerializedName

/*
 * Data classes that match the JSON returned by the Open Library search API:
 * GET https://openlibrary.org/search.json?q=kotlin
 *
 * {
 *   "numFound": 52,
 *   "docs": [
 *     { "key": "/works/OL17818237W", "title": "Kotlin in Action", "author_name": ["Dmitry Jemerov"],
 *       "first_publish_year": 2017, "cover_i": 8739161, "edition_count": 4, "subject": ["Kotlin", ...] }
 *   ]
 * }
 *
 * Every field is nullable because the API leaves out fields it has no value for
 * (many books have no cover or no year). Gson fills missing fields with null.
 * These DTOs are only used in the data layer; the rest of the app sees [com.aziz.studyplanner.data.Book].
 */

/** The whole response of `/search.json`. */
data class BookSearchResponse(
    @SerializedName("numFound") val numFound: Int? = null,
    @SerializedName("docs") val docs: List<BookDoc>? = null,
)

/** One search result ("doc") in [BookSearchResponse.docs]. */
data class BookDoc(
    @SerializedName("key") val key: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("author_name") val authorNames: List<String>? = null,
    @SerializedName("first_publish_year") val firstPublishYear: Int? = null,
    @SerializedName("cover_i") val coverId: Long? = null,
    @SerializedName("edition_count") val editionCount: Int? = null,
    @SerializedName("number_of_pages_median") val pagesMedian: Int? = null,
    @SerializedName("subject") val subjects: List<String>? = null,
)
