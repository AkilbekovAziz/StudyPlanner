package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentRepository
import com.aziz.studyplanner.data.Course
import com.aziz.studyplanner.domain.StatusWorkflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class StatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DONE("Done"),
}

/** Everything the planner list screen needs to draw itself. */
data class PlannerUiState(
    val today: LocalDate,
    val courses: List<Course>,
    val assignments: List<Assignment> = emptyList(),
    val query: String = "",
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val selectedCourse: Course? = null,
    val isLoading: Boolean = false,
) {
    val visibleAssignments: List<Assignment>
        get() = assignments
            .filter { selectedCourse == null || it.course == selectedCourse }
            .filter {
                when (statusFilter) {
                    StatusFilter.ALL -> true
                    StatusFilter.ACTIVE -> !it.isDone
                    StatusFilter.DONE -> it.isDone
                }
            }
            .filter {
                query.isBlank() ||
                    it.title.contains(query, ignoreCase = true) ||
                    it.notes.contains(query, ignoreCase = true) ||
                    it.course.name.contains(query, ignoreCase = true)
            }
            .sortedWith(compareBy<Assignment> { it.isDone }.thenBy { it.dueDate }.thenBy { it.id })

    val hasFilters: Boolean get() = query.isNotBlank() || statusFilter != StatusFilter.ALL || selectedCourse != null
    val totalCount: Int get() = assignments.size
    val doneCount: Int get() = assignments.count { it.isDone }
    val overdueCount: Int get() = assignments.count { it.isOverdue(today) }
    val progress: Float get() = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount
}

/** One-off messages for the snackbar. */
sealed interface PlannerEvent {
    data class Message(val text: String) : PlannerEvent
    data class Deleted(val assignment: Assignment) : PlannerEvent
}

private data class Filters(
    val query: String = "",
    val status: StatusFilter = StatusFilter.ALL,
    val course: Course? = null,
)

/**
 * Owns the list screen's state. The assignments come from Room through the
 * repository's Flow, so any change made anywhere in the app (form, detail
 * screen, checkbox) shows up here automatically. Search and filters are kept in
 * the ViewModel, so they survive rotation.
 */
class PlannerViewModel(
    private val repository: AssignmentRepository,
) : ViewModel() {

    private val today = repository.today()
    private val filters = MutableStateFlow(Filters())
    private val events = Channel<PlannerEvent>(Channel.BUFFERED)

    val eventFlow: Flow<PlannerEvent> = events.receiveAsFlow()

    val uiState: StateFlow<PlannerUiState> =
        combine(repository.observeAssignments(), filters) { assignments, f ->
            PlannerUiState(
                today = today,
                courses = repository.courses,
                assignments = assignments,
                query = f.query,
                statusFilter = f.status,
                selectedCourse = f.course,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlannerUiState(today = today, courses = repository.courses, isLoading = true),
        )

    fun onQueryChange(query: String) = filters.update { it.copy(query = query) }

    fun onStatusFilterChange(filter: StatusFilter) = filters.update { it.copy(status = filter) }

    /** Selecting the already selected course clears the course filter. */
    fun onCourseSelected(course: Course) = filters.update {
        it.copy(course = if (it.course == course) null else course)
    }

    fun clearFilters() = filters.update { Filters() }

    /** Checkbox on a card: marks the assignment submitted, or reopens it. */
    fun toggleDone(id: Long) {
        val assignment = uiState.value.assignments.firstOrNull { it.id == id } ?: return
        val target = StatusWorkflow.quickToggleTarget(assignment.status)
        if (target == null) {
            events.trySend(PlannerEvent.Message("Graded assignments can't be reopened"))
            return
        }
        viewModelScope.launch {
            runCatching { repository.changeStatus(id, target) }
                .onSuccess { updated ->
                    if (updated.submittedLate) {
                        events.send(PlannerEvent.Message("Submitted ${updated.daysLate} day(s) late"))
                    }
                }
                .onFailure { events.send(PlannerEvent.Message(it.message ?: "Could not update the status")) }
        }
    }

    /** Called after the user confirms the delete dialog. Sends an event so the UI can offer Undo. */
    fun deleteAssignment(id: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteAssignment(id)
            if (deleted != null) events.send(PlannerEvent.Deleted(deleted))
        }
    }

    fun undoDelete(assignment: Assignment) {
        viewModelScope.launch {
            repository.restoreAssignment(assignment)
            events.send(PlannerEvent.Message("Restored “${assignment.title}”"))
        }
    }
}
