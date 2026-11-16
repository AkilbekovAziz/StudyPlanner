package com.aziz.studyplanner

import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.CourseCatalog
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.domain.GradeInput
import com.aziz.studyplanner.domain.StatusWorkflow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusWorkflowTest {
    private val base = Assignment(1, "Lab", CourseCatalog.courses[0], TEST_TODAY, Priority.LOW)

    @Test
    fun cannotSkipFromTodoToGraded() {
        assertFalse(StatusWorkflow.canMove(AssignmentStatus.TODO, AssignmentStatus.GRADED))
    }

    @Test(expected = IllegalStateException::class)
    fun applyRejectsForbiddenMove() {
        StatusWorkflow.apply(base, AssignmentStatus.GRADED, 90, TEST_TODAY, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun gradingNeedsAGrade() {
        val submitted = base.copy(status = AssignmentStatus.SUBMITTED, submittedOn = TEST_TODAY)
        StatusWorkflow.apply(submitted, AssignmentStatus.GRADED, null, TEST_TODAY, 0)
    }

    @Test
    fun lateSubmissionIsDetected() {
        val overdue = base.copy(dueDate = TEST_TODAY.minusDays(2), status = AssignmentStatus.IN_PROGRESS)
        val submitted = StatusWorkflow.apply(overdue, AssignmentStatus.SUBMITTED, null, TEST_TODAY, 0)
        assertTrue(submitted.submittedLate)
        assertEquals(2L, submitted.daysLate)
        assertEquals("In progress → Submitted (2 days late)", StatusWorkflow.describe(overdue, submitted))
    }

    @Test
    fun reopeningClearsSubmission() {
        val submitted = base.copy(status = AssignmentStatus.SUBMITTED, submittedOn = TEST_TODAY)
        val reopened = StatusWorkflow.apply(submitted, AssignmentStatus.IN_PROGRESS, null, TEST_TODAY, 0)
        assertNull(reopened.submittedOn)
        assertFalse(reopened.isDone)
    }

    @Test
    fun gradedIsFinalExceptForGradeCorrection() {
        assertEquals(listOf(AssignmentStatus.GRADED), StatusWorkflow.actionsFor(AssignmentStatus.GRADED).map { it.target })
        assertNull(StatusWorkflow.quickToggleTarget(AssignmentStatus.GRADED))
    }

    @Test
    fun gradeParsing() {
        assertEquals(GradeInput.Valid(85), StatusWorkflow.parseGrade(" 85 "))
        assertTrue(StatusWorkflow.parseGrade("") is GradeInput.Invalid)
        assertTrue(StatusWorkflow.parseGrade("101") is GradeInput.Invalid)
        assertTrue(StatusWorkflow.parseGrade("abc") is GradeInput.Invalid)
    }
}
