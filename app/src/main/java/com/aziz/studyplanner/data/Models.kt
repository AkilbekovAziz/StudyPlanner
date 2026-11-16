package com.aziz.studyplanner.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Priority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

data class Course(
    val code: String,
    val name: String,
)

/** The fixed list of courses the student is taking. Assignments store only the course code. */
object CourseCatalog {
    val courses = listOf(
        Course("MP", "Mobile Programming"),
        Course("ML", "Machine Learning"),
        Course("DS", "Distributed Systems"),
        Course("RM", "Research Methods"),
    )

    fun byCode(code: String): Course = courses.firstOrNull { it.code == code } ?: Course(code, code)
}

/**
 * Where an assignment is in its life cycle. The allowed moves between these
 * steps are defined in [com.aziz.studyplanner.domain.StatusWorkflow].
 */
enum class AssignmentStatus(val label: String, val isDone: Boolean) {
    TODO("To do", false),
    IN_PROGRESS("In progress", false),
    SUBMITTED("Submitted", true),
    GRADED("Graded", true),
}

/** An assignment as the UI and ViewModels see it (mapped from the Room entity). */
data class Assignment(
    val id: Long,
    val title: String,
    val course: Course,
    val dueDate: LocalDate,
    val priority: Priority,
    val notes: String = "",
    val status: AssignmentStatus = AssignmentStatus.TODO,
    val grade: Int? = null,
    val submittedOn: LocalDate? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val isDone: Boolean get() = status.isDone

    fun daysLeft(today: LocalDate): Long = ChronoUnit.DAYS.between(today, dueDate)

    fun isOverdue(today: LocalDate): Boolean = !isDone && dueDate.isBefore(today)

    /** Days between the due date and the submission, or 0 if it was on time / not submitted. */
    val daysLate: Long
        get() = submittedOn?.let { ChronoUnit.DAYS.between(dueDate, it).coerceAtLeast(0) } ?: 0

    val submittedLate: Boolean get() = daysLate > 0
}

/** The fields a user fills in on the create / edit form. */
data class AssignmentDraft(
    val title: String,
    val courseCode: String,
    val dueDate: LocalDate,
    val priority: Priority,
    val notes: String,
)

enum class ActivityType {
    CREATED,
    EDITED,
    STATUS_CHANGED,
    GRADED,
    DELETED,
    RESTORED,
}

/** One line of the activity history. Kept even after its assignment is deleted. */
data class ActivityEntry(
    val id: Long,
    val assignmentId: Long,
    val assignmentTitle: String,
    val type: ActivityType,
    val fromStatus: AssignmentStatus?,
    val toStatus: AssignmentStatus?,
    val message: String,
    val timestamp: Long,
)
