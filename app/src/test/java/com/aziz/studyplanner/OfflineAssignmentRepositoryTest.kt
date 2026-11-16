package com.aziz.studyplanner

import com.aziz.studyplanner.data.ActivityType
import com.aziz.studyplanner.data.AssignmentDraft
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.domain.StatsCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineAssignmentRepositoryTest {
    private val draft = AssignmentDraft("Essay", "RM", TEST_TODAY.plusDays(2), Priority.HIGH, "  notes ")

    @Test
    fun fullCrudCycleIsReflectedInFlowsAndHistory() = runTest {
        val repo = testRepository()

        // Create
        val id = repo.addAssignment(draft)
        assertEquals("notes", repo.observeAssignments().first().single().notes)

        // Update
        repo.updateAssignment(id, draft.copy(title = "Essay v2", priority = Priority.LOW))
        val updated = repo.observeAssignment(id).first()!!
        assertEquals("Essay v2", updated.title)
        assertEquals(Priority.LOW, updated.priority)

        // Workflow
        repo.changeStatus(id, AssignmentStatus.IN_PROGRESS)
        repo.changeStatus(id, AssignmentStatus.SUBMITTED)
        repo.changeStatus(id, AssignmentStatus.GRADED, grade = 88)
        assertEquals(88, repo.getAssignment(id)!!.grade)

        val history = repo.observeHistory(id).first()
        assertEquals(
            listOf(ActivityType.GRADED, ActivityType.STATUS_CHANGED, ActivityType.STATUS_CHANGED, ActivityType.EDITED, ActivityType.CREATED),
            history.map { it.type },
        )
        assertEquals("Edited title, priority", history[3].message)

        // Delete, then undo
        val deleted = repo.deleteAssignment(id)!!
        assertNull(repo.getAssignment(id))
        assertEquals(ActivityType.DELETED, repo.observeActivity().first().first().type)
        repo.restoreAssignment(deleted)
        assertEquals(AssignmentStatus.GRADED, repo.getAssignment(id)!!.status)
        assertEquals(7, repo.observeHistory(id).first().size)
    }

    @Test
    fun statsFollowTheData() = runTest {
        val repo = testRepository()
        val a = repo.addAssignment(draft)
        repo.addAssignment(draft.copy(title = "Other", courseCode = "ML"))
        repo.changeStatus(a, AssignmentStatus.SUBMITTED)

        val stats = StatsCalculator.compute(
            repo.observeAssignments().first(), repo.observeActivity().first(), repo.courses, TEST_TODAY,
        )
        assertEquals(2, stats.total)
        assertEquals(0.5f, stats.completionRate)
        assertEquals(1, stats.byStatus[AssignmentStatus.SUBMITTED])
        assertEquals(1, stats.onTime)
        assertEquals(2, stats.perCourse.size)
        assertTrue(stats.submissionsLast7Days.size == 7)
    }

    @Test(expected = IllegalStateException::class)
    fun forbiddenTransitionIsRejected() = runTest {
        val repo = testRepository()
        val id = repo.addAssignment(draft)
        repo.changeStatus(id, AssignmentStatus.GRADED, grade = 90)
    }
}

class SampleDataTest {
    @Test
    fun seedFillsAnEmptyDatabaseWithHistory() = runTest {
        val assignments = FakeAssignmentDao()
        val activity = FakeActivityDao()
        com.aziz.studyplanner.data.local.SampleData.seed(assignments, activity, TEST_TODAY)
        val repo = testRepository(assignments, activity)
        val list = repo.observeAssignments().first()
        assertEquals(7, list.size)
        assertEquals(92, list.first { it.status == AssignmentStatus.GRADED }.grade)
        assertTrue(repo.observeActivity().first().size > list.size)
    }
}
