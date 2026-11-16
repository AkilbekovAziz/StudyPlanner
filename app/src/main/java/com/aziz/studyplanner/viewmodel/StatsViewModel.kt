package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aziz.studyplanner.data.ActivityEntry
import com.aziz.studyplanner.data.AssignmentRepository
import com.aziz.studyplanner.domain.Stats
import com.aziz.studyplanner.domain.StatsCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatsUiState(
    val stats: Stats = Stats(),
    val recentActivity: List<ActivityEntry> = emptyList(),
    val isLoading: Boolean = false,
)

/** Progress screen: statistics and the activity history, both read live from Room. */
class StatsViewModel(
    private val repository: AssignmentRepository,
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> =
        combine(repository.observeAssignments(), repository.observeActivity()) { assignments, history ->
            StatsUiState(
                stats = StatsCalculator.compute(assignments, history, repository.courses, repository.today()),
                recentActivity = history.take(RECENT_LIMIT),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState(isLoading = true))

    /** Called after the user confirms the "clear history" dialog. Assignments are not touched. */
    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    companion object {
        const val RECENT_LIMIT = 30
    }
}
