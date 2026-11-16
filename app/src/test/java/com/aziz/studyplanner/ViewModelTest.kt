package com.aziz.studyplanner

import androidx.lifecycle.SavedStateHandle
import com.aziz.studyplanner.data.AssignmentDraft
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.ui.navigation.Routes
import com.aziz.studyplanner.viewmodel.AssignmentDetailViewModel
import com.aziz.studyplanner.viewmodel.AssignmentFormViewModel
import com.aziz.studyplanner.viewmodel.DetailUiState
import com.aziz.studyplanner.viewmodel.FormEvent
import com.aziz.studyplanner.viewmodel.PlannerEvent
import com.aziz.studyplanner.viewmodel.PlannerViewModel
import com.aziz.studyplanner.viewmodel.StatusFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun formValidatesThenSavesAndListUpdates() = runTest(dispatcher) {
        val repo = testRepository()
        val planner = PlannerViewModel(repo)
        backgroundScope.launch { planner.uiState.collect {} }

        val form = AssignmentFormViewModel(SavedStateHandle(), repo)
        form.onTitleChange(" ")
        form.save()
        assertEquals("Title cannot be empty", form.uiState.value.titleError)

        val saved = backgroundScope.launch { assertTrue(form.eventFlow.first() is FormEvent.Saved) }
        form.onTitleChange("Project report")
        form.onPriorityChange(Priority.HIGH)
        form.save()
        saved.join()

        val list = planner.uiState.value.assignments
        assertEquals(listOf("Project report"), list.map { it.title })
        assertEquals(Priority.HIGH, list.single().priority)
    }

    @Test
    fun editFormLoadsExistingValues() = runTest(dispatcher) {
        val repo = testRepository()
        val id = repo.addAssignment(AssignmentDraft("Essay", "DS", TEST_TODAY.plusDays(4), Priority.LOW, "n"))
        val form = AssignmentFormViewModel(SavedStateHandle(mapOf(Routes.ARG_ID to id)), repo)
        val state = form.uiState.value
        assertTrue(state.isEdit)
        assertEquals("Essay", state.title)
        assertEquals("DS", state.courseCode)
    }

    @Test
    fun checkboxDeleteAndUndoGoThroughTheViewModel() = runTest(dispatcher) {
        val repo = testRepository()
        val id = repo.addAssignment(AssignmentDraft("Essay", "DS", TEST_TODAY.plusDays(4), Priority.LOW, ""))
        val planner = PlannerViewModel(repo)
        backgroundScope.launch { planner.uiState.collect {} }

        planner.toggleDone(id)
        assertEquals(AssignmentStatus.SUBMITTED, planner.uiState.value.assignments.single().status)
        planner.onStatusFilterChange(StatusFilter.ACTIVE)
        assertTrue(planner.uiState.value.visibleAssignments.isEmpty())

        planner.deleteAssignment(id)
        val event = planner.eventFlow.first()
        assertTrue(event is PlannerEvent.Deleted)
        assertTrue(planner.uiState.value.assignments.isEmpty())

        planner.undoDelete((event as PlannerEvent.Deleted).assignment)
        assertEquals(1, planner.uiState.value.assignments.size)
    }

    @Test
    fun detailGradeDialogValidates() = runTest(dispatcher) {
        val repo = testRepository()
        val id = repo.addAssignment(AssignmentDraft("Essay", "DS", TEST_TODAY.plusDays(4), Priority.LOW, ""))
        repo.changeStatus(id, AssignmentStatus.SUBMITTED)
        val detail = AssignmentDetailViewModel(SavedStateHandle(mapOf(Routes.ARG_ID to id)), repo)
        backgroundScope.launch { detail.uiState.collect {} }

        val loaded = detail.uiState.value as DetailUiState.Loaded
        detail.onAction(loaded.actions.first { it.requiresGrade })
        detail.onGradeInputChange("150")
        detail.confirmGrade()
        assertNotNull(detail.gradeDialog.value?.error)

        detail.onGradeInputChange("95")
        detail.confirmGrade()
        val after = detail.uiState.value as DetailUiState.Loaded
        assertEquals(AssignmentStatus.GRADED, after.assignment.status)
        assertEquals(95, after.assignment.grade)
    }
}
