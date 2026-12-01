package com.aziz.studyplanner.data

/** A book as the ViewModel and UI see it (mapped from the API's [com.aziz.studyplanner.data.remote.BookDoc]). */
data class Book(
    /** Open Library work key, e.g. "/works/OL17818237W". Unique, used as the LazyColumn key. */
    val id: String,
    val title: String,
    val authors: List<String>,
    val firstPublishYear: Int?,
    val editionCount: Int,
    val pages: Int?,
    val coverUrl: String?,
    val subjects: List<String>,
) {
    val authorsText: String get() = if (authors.isEmpty()) "Unknown author" else authors.take(3).joinToString(", ")
    val webUrl: String get() = "https://openlibrary.org$id"
}

/** One page of search results. */
data class BookSearchResult(
    val totalFound: Int,
    val books: List<Book>,
)

/** A subject the student can browse, linked to one of their courses. */
data class StudyTopic(
    val label: String,
    val query: String,
    val courseCode: String,
)

object StudyTopics {
    val all = listOf(
        StudyTopic("Android", "android programming", "MP"),
        StudyTopic("Kotlin", "kotlin programming", "MP"),
        StudyTopic("Machine learning", "machine learning", "ML"),
        StudyTopic("Distributed systems", "distributed systems", "DS"),
        StudyTopic("Research methods", "research methods", "RM"),
    )
    val default = all.first()
}
