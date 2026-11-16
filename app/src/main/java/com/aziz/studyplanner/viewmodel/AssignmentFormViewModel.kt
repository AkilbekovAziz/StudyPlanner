package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aziz.studyplanner.data.AssignmentDraft
import com.aziz.studyplanner.data.AssignmentRepository
import com.aziz.studyplanner.data.Course
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.domain.AssignmentValidator
import com.aziz.studyplanner.ui.navigation.Routes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class FormUiState(
    val isEdit: Boolean,
    val isLoading: Boolean,
    val courses: List<Course>,
    val today: LocalDate,
    val title: String = "",
    val notes: String = "",
    val courseCode: String = "",
    val priority: Priority = Priority.MEDIUM,
    val dueDate: LocalDate? = null,
    val originalDueDate: LocalDate? = null,
    val titleError: String? = null,
    val notesError: String? = null,
    val dueDateError: String? = null,
    val isSaving: Boolean = false,
    val notFound: Boolean = false,
)

sealed interface FormEvent {
    data class Saved(val message: String) : FormEvent
}

/**
 * Create / edit form. The fields live here (not in the composable), so a
 * half-filled form survives rotation, and the validation rules are testable.
 * The route argument `id` is -1 for a new assignment.
 */
class AssignmentFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: AssignmentRepository,
) : ViewModel() {

    private val editId: Long? = savedStateHandle.get<Long>(Routes.ARG_ID)?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(
        FormUiState(
            isEdit = editId != null,
            isLoading = editId != null,
            courses = repository.courses,
            today = repository.today(),
            courseCode = repository.courses.first().code,
            dueDate = repository.today().plusDays(7),
        )
    )
    val uiState: StateFlow<FormUiState> = _uiState.asStateFlow()

    private val events = Channel<FormEvent>(Channel.BUFFERED)
    val eventFlow: Flow<FormEvent> = events.receiveAsFlow()

    init {
        if (editId != null) {
            viewModelScope.launch {
                val existing = repository.getAssignment(editId)
                _uiState.update { state ->
                    if (existing == null) {
                        state.copy(isLoading = false, notFound = true)
                    } else {
                        state.copy(
                            isLoading = false,
                            title = existing.title,
                            notes = existing.notes,
                            courseCode = existing.course.code,
                            priority = existing.priority,
                            dueDate = existing.dueDate,
                            originalDueDate = existing.dueDate,
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, titleError = null) }
    fun onNotesChange(value: String) = _uiState.update { it.copy(notes = value, notesError = null) }
    fun onCourseChange(course: Course) = _uiState.update { it.copy(courseCode = course.code) }
    fun onPriorityChange(priority: Priority) = _uiState.update { it.copy(priority = priority) }
    fun onDueDateChange(date: LocalDate) = _uiState.update { it.copy(dueDate = date, dueDateError = null) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return
        val result = AssignmentValidator.validate(
            title = state.title,
            notes = state.notes,
            dueDate = state.dueDate,
            today = state.today,
            originalDueDate = state.originalDueDate,
        )
        _uiState.update {
            it.copy(titleError = result.titleError, notesError = result.notesError, dueDateError = result.dueDateError)
        }
        if (!result.isValid) return

        val draft = AssignmentDraft(
            title = state.title,
            courseCode = state.courseCode,
            dueDate = checkNotNull(state.dueDate),
            priority = state.priority,
            notes = state.notes,
        )
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            if (editId == null) {
                repository.addAssignment(draft)
                events.send(FormEvent.Saved("Added “${draft.title.trim()}”"))
            } else {
                repository.updateAssignment(editId, draft)
                events.send(FormEvent.Saved("Saved changes"))
            }
            _uiState.update { it.copy(isSaving = false) }
        }
    }
}
