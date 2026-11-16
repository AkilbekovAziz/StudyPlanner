package com.aziz.studyplanner.domain

import java.time.LocalDate

data class ValidationResult(
    val titleError: String? = null,
    val notesError: String? = null,
    val dueDateError: String? = null,
) {
    val isValid: Boolean get() = titleError == null && notesError == null && dueDateError == null
}

/** Input rules for the create / edit form. */
object AssignmentValidator {
    const val MAX_TITLE = 60
    const val MAX_NOTES = 300

    fun validate(
        title: String,
        notes: String,
        dueDate: LocalDate?,
        today: LocalDate,
        originalDueDate: LocalDate? = null,
    ): ValidationResult = ValidationResult(
        titleError = when {
            title.isBlank() -> "Title cannot be empty"
            title.trim().length < 3 -> "Title must be at least 3 characters"
            title.trim().length > MAX_TITLE -> "Title must be at most $MAX_TITLE characters"
            else -> null
        },
        notesError = if (notes.trim().length > MAX_NOTES) "Notes must be at most $MAX_NOTES characters" else null,
        dueDateError = when {
            dueDate == null -> "Choose a due date"
            // Editing may keep an old due date that is already in the past.
            dueDate.isBefore(today) && dueDate != originalDueDate -> "Due date cannot be in the past"
            else -> null
        },
    )
}
