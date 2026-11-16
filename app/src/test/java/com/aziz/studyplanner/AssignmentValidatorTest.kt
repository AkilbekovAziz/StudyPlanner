package com.aziz.studyplanner

import com.aziz.studyplanner.domain.AssignmentValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssignmentValidatorTest {
    @Test
    fun validInputPasses() {
        assertTrue(AssignmentValidator.validate("Essay", "", TEST_TODAY.plusDays(1), TEST_TODAY).isValid)
    }

    @Test
    fun blankAndShortTitlesFail() {
        assertEquals("Title cannot be empty", AssignmentValidator.validate("  ", "", TEST_TODAY, TEST_TODAY).titleError)
        assertEquals("Title must be at least 3 characters", AssignmentValidator.validate("ab", "", TEST_TODAY, TEST_TODAY).titleError)
    }

    @Test
    fun longTextFails() {
        val result = AssignmentValidator.validate("x".repeat(61), "y".repeat(301), TEST_TODAY, TEST_TODAY)
        assertTrue(result.titleError != null && result.notesError != null)
    }

    @Test
    fun pastDueDateFailsUnlessUnchangedOnEdit() {
        val past = TEST_TODAY.minusDays(3)
        assertEquals("Due date cannot be in the past", AssignmentValidator.validate("Essay", "", past, TEST_TODAY).dueDateError)
        assertNull(AssignmentValidator.validate("Essay", "", past, TEST_TODAY, originalDueDate = past).dueDateError)
    }
}
