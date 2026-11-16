package com.aziz.studyplanner.domain

import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentStatus
import java.time.LocalDate

/** A button the user can press to move an assignment to [target]. */
data class StatusAction(
    val target: AssignmentStatus,
    val label: String,
    val requiresGrade: Boolean = false,
)

sealed interface GradeInput {
    data class Valid(val grade: Int) : GradeInput
    data class Invalid(val error: String) : GradeInput
}

/**
 * The assignment workflow: To do → In progress → Submitted → Graded.
 *
 * Rules:
 *  - a step can only move to the steps listed in [actionsFor];
 *  - moving to Graded needs a whole-number grade from 0 to 100;
 *  - submitting records the submission date, so late work is detected;
 *  - reopening (Submitted → In progress) clears the submission date;
 *  - a graded assignment is final, only its grade can be corrected.
 */
object StatusWorkflow {

    fun actionsFor(status: AssignmentStatus): List<StatusAction> = when (status) {
        AssignmentStatus.TODO -> listOf(
            StatusAction(AssignmentStatus.IN_PROGRESS, "Start working"),
            StatusAction(AssignmentStatus.SUBMITTED, "Mark submitted"),
        )
        AssignmentStatus.IN_PROGRESS -> listOf(
            StatusAction(AssignmentStatus.SUBMITTED, "Submit"),
            StatusAction(AssignmentStatus.TODO, "Back to To do"),
        )
        AssignmentStatus.SUBMITTED -> listOf(
            StatusAction(AssignmentStatus.GRADED, "Enter grade", requiresGrade = true),
            StatusAction(AssignmentStatus.IN_PROGRESS, "Reopen"),
        )
        AssignmentStatus.GRADED -> listOf(
            StatusAction(AssignmentStatus.GRADED, "Change grade", requiresGrade = true),
        )
    }

    fun canMove(from: AssignmentStatus, to: AssignmentStatus): Boolean =
        actionsFor(from).any { it.target == to }

    fun parseGrade(input: String): GradeInput {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return GradeInput.Invalid("Enter a grade")
        val value = trimmed.toIntOrNull() ?: return GradeInput.Invalid("Grade must be a whole number")
        if (value !in 0..100) return GradeInput.Invalid("Grade must be between 0 and 100")
        return GradeInput.Valid(value)
    }

    /**
     * Returns [assignment] moved to [target]. Throws [IllegalStateException] if the
     * move is not allowed and [IllegalArgumentException] if the grade is missing or invalid.
     */
    fun apply(assignment: Assignment, target: AssignmentStatus, grade: Int?, today: LocalDate, now: Long): Assignment {
        check(canMove(assignment.status, target)) {
            "Can't move from ${assignment.status.label} to ${target.label}"
        }
        return when (target) {
            AssignmentStatus.TODO, AssignmentStatus.IN_PROGRESS ->
                assignment.copy(status = target, submittedOn = null, grade = null, updatedAt = now)
            AssignmentStatus.SUBMITTED ->
                assignment.copy(status = target, submittedOn = today, grade = null, updatedAt = now)
            AssignmentStatus.GRADED -> {
                require(grade != null && grade in 0..100) { "Grade must be between 0 and 100" }
                assignment.copy(status = target, grade = grade, submittedOn = assignment.submittedOn ?: today, updatedAt = now)
            }
        }
    }

    /** One-tap toggle used by the list checkbox: not done → Submitted, Submitted → In progress. */
    fun quickToggleTarget(status: AssignmentStatus): AssignmentStatus? = when (status) {
        AssignmentStatus.TODO, AssignmentStatus.IN_PROGRESS -> AssignmentStatus.SUBMITTED
        AssignmentStatus.SUBMITTED -> AssignmentStatus.IN_PROGRESS
        AssignmentStatus.GRADED -> null
    }

    /** Text stored in the history for a status change. */
    fun describe(before: Assignment, after: Assignment): String = when {
        before.status == AssignmentStatus.GRADED && after.status == AssignmentStatus.GRADED ->
            "Grade changed ${before.grade}/100 → ${after.grade}/100"
        after.status == AssignmentStatus.GRADED -> "Graded ${after.grade}/100"
        after.status == AssignmentStatus.SUBMITTED && after.submittedLate ->
            "${before.status.label} → Submitted (${after.daysLate} ${if (after.daysLate == 1L) "day" else "days"} late)"
        else -> "${before.status.label} → ${after.status.label}"
    }
}
