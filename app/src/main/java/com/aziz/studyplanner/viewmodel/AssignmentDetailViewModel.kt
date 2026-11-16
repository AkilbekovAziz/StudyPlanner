package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aziz.studyplanner.data.ActivityEntry
import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentRepository
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.domain.GradeInput
import com.aziz.studyplanner.domain.StatusAction
import com.aziz.studyplanner.domain.StatusWorkflow
import com.aziz.studyplanner.ui.navigation.Routes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data object NotFound : DetailUiState
    data class Loaded(
        val assignment: Assignment,
        val history: List<ActivityEntry>,
        val actions: List<StatusAction>,
        val today: LocalDate,
    ) : DetailUiState
}

/** State of the "enter grade" dialog, kept in the ViewModel so it survives rotation. */
data class GradeDialogState(val input: String = "", val error: String? = null)

/**
 * Detail screen: shows one assignment, its status workflow and its history.
 * The id comes from the navigation route through [SavedStateHandle].
 */
class AssignmentDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: AssignmentRepository,
) : ViewModel() {

    val assignmentId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_ID))

    private val messages = Channel<String>(Channel.BUFFERED)
    val messageFlow: Flow<String> = messages.receiveAsFlow()

    private val _gradeDialog = MutableStateFlow<GradeDialogState?>(null)
    val gradeDialog: StateFlow<GradeDialogState?> = _gradeDialog.asStateFlow()

    val uiState: StateFlow<DetailUiState> =
        combine(repository.observeAssignment(assignmentId), repository.observeHistory(assignmentId)) { assignment, history ->
            if (assignment == null) {
                DetailUiState.NotFound
            } else {
                DetailUiState.Loaded(assignment, history, StatusWorkflow.actionsFor(assignment.status), repository.today())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    fun onAction(action: StatusAction) {
        if (action.requiresGrade) {
            val current = (uiState.value as? DetailUiState.Loaded)?.assignment?.grade
            _gradeDialog.value = GradeDialogState(input = current?.toString() ?: "")
        } else {
            changeStatus(action.target, grade = null)
        }
    }

    fun onGradeInputChange(input: String) {
        _gradeDialog.value = GradeDialogState(input = input.filter { it.isDigit() }.take(3))
    }

    fun dismissGradeDialog() {
        _gradeDialog.value = null
    }

    fun confirmGrade() {
        val dialog = _gradeDialog.value ?: return
        when (val result = StatusWorkflow.parseGrade(dialog.input)) {
            is GradeInput.Invalid -> _gradeDialog.value = dialog.copy(error = result.error)
            is GradeInput.Valid -> {
                _gradeDialog.value = null
                changeStatus(AssignmentStatus.GRADED, result.grade)
            }
        }
    }

    private fun changeStatus(target: AssignmentStatus, grade: Int?) {
        viewModelScope.launch {
            runCatching { repository.changeStatus(assignmentId, target, grade) }
                .onSuccess { updated ->
                    val text = when {
                        updated.status == AssignmentStatus.GRADED -> "Grade saved: ${updated.grade}/100"
                        updated.status == AssignmentStatus.SUBMITTED && updated.submittedLate ->
                            "Submitted ${updated.daysLate} day(s) late"
                        else -> "Moved to ${updated.status.label}"
                    }
                    messages.send(text)
                }
                .onFailure { messages.send(it.message ?: "Could not change the status") }
        }
    }
}
