package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.ViewModel
import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentRepository
import com.aziz.studyplanner.data.Course
import com.aziz.studyplanner.data.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

enum class StatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DONE("Done"),
}

/** Everything the planner screen needs to draw itself. */
data class PlannerUiState(
    val today: LocalDate,
    val courses: List<Course>,
    val assignments: List<Assignment>,
    val query: String = "",
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val selectedCourse: Course? = null,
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
            .sortedWith(compareBy<Assignment> { it.isDone }.thenBy { it.dueDate })

    val totalCount: Int get() = assignments.size
    val doneCount: Int get() = assignments.count { it.isDone }
    val overdueCount: Int get() = assignments.count { it.isOverdue(today) }
    val progress: Float get() = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount
}

/**
 * Owns the planner's state and business logic. The UI only reads [uiState]
 * and calls the event functions below; it never changes the list directly.
 *
 * A ViewModel survives configuration changes such as rotation, so the list,
 * the search query and the filters are kept when the Activity is recreated.
 */
class PlannerViewModel(
    today: LocalDate = LocalDate.now(),
) : ViewModel() {

    private val repository = AssignmentRepository(today)

    private val _uiState = MutableStateFlow(
        PlannerUiState(
            today = today,
            courses = repository.courses,
            assignments = repository.initialAssignments(),
        )
    )
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun onStatusFilterChange(filter: StatusFilter) {
        _uiState.update { it.copy(statusFilter = filter) }
    }

    /** Selecting the already selected course clears the course filter. */
    fun onCourseSelected(course: Course) {
        _uiState.update {
            it.copy(selectedCourse = if (it.selectedCourse == course) null else course)
        }
    }

    fun toggleDone(id: Int) {
        _uiState.update { state ->
            state.copy(assignments = state.assignments.map {
                if (it.id == id) it.copy(isDone = !it.isDone) else it
            })
        }
    }

    fun deleteAssignment(id: Int) {
        _uiState.update { state ->
            state.copy(assignments = state.assignments.filterNot { it.id == id })
        }
    }

    /** Returns false (and adds nothing) when the title is blank. */
    fun addAssignment(
        title: String,
        course: Course,
        daysUntilDue: Int,
        priority: Priority,
        notes: String,
    ): Boolean {
        if (title.isBlank()) return false
        _uiState.update { state ->
            val assignment = Assignment(
                id = repository.newId(),
                title = title.trim(),
                course = course,
                dueDate = state.today.plusDays(daysUntilDue.toLong()),
                priority = priority,
                notes = notes.trim(),
            )
            state.copy(assignments = state.assignments + assignment)
        }
        return true
    }
}
