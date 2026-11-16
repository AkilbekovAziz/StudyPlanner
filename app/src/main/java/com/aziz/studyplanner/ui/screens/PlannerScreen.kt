package com.aziz.studyplanner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aziz.studyplanner.data.Course
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.ui.components.AddAssignmentForm
import com.aziz.studyplanner.ui.components.AssignmentCard
import com.aziz.studyplanner.ui.components.ChoiceChipRow
import com.aziz.studyplanner.ui.components.EmptyState
import com.aziz.studyplanner.ui.components.ProgressHeader
import com.aziz.studyplanner.ui.components.SearchField
import com.aziz.studyplanner.viewmodel.PlannerUiState
import com.aziz.studyplanner.viewmodel.PlannerViewModel
import com.aziz.studyplanner.viewmodel.StatusFilter

/**
 * Stateful entry point: connects the [PlannerViewModel] to the stateless
 * [PlannerContent]. This is the only place the planner UI touches the ViewModel.
 */
@Composable
fun PlannerScreen(viewModel: PlannerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // `rememberSaveable`: if the form is open when the phone rotates, it stays open.
    var showAddForm by rememberSaveable { mutableStateOf(false) }

    PlannerContent(
        state = state,
        showAddForm = showAddForm,
        onShowAddFormChange = { showAddForm = it },
        onQueryChange = viewModel::onQueryChange,
        onStatusFilterChange = viewModel::onStatusFilterChange,
        onCourseSelected = viewModel::onCourseSelected,
        onToggleDone = viewModel::toggleDone,
        onDelete = viewModel::deleteAssignment,
        onAdd = { title, course, days, priority, notes ->
            if (viewModel.addAssignment(title, course, days, priority, notes)) showAddForm = false
        },
    )
}

/** Pure UI: draws [state] and reports user actions through callbacks. */
@Composable
fun PlannerContent(
    state: PlannerUiState,
    showAddForm: Boolean,
    onShowAddFormChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onCourseSelected: (Course) -> Unit,
    onToggleDone: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onAdd: (String, Course, Int, Priority, String) -> Unit,
    modifier: Modifier = Modifier,
    expandedCardId: Int? = null,
    draftTitle: String = "",
) {
    val visible = state.visibleAssignments

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ProgressHeader(
                    doneCount = state.doneCount,
                    totalCount = state.totalCount,
                    overdueCount = state.overdueCount,
                    progress = state.progress,
                )
            }
            item {
                AnimatedVisibility(visible = showAddForm) {
                    AddAssignmentForm(
                        courses = state.courses,
                        onAdd = onAdd,
                        onCancel = { onShowAddFormChange(false) },
                        initialTitle = draftTitle,
                    )
                }
            }
            item {
                SearchField(query = state.query, onQueryChange = onQueryChange)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChoiceChipRow(
                        options = StatusFilter.entries,
                        selected = state.statusFilter,
                        label = { it.label },
                        onSelect = onStatusFilterChange,
                    )
                    ChoiceChipRow(
                        options = state.courses,
                        selected = state.selectedCourse,
                        label = { it.name },
                        onSelect = onCourseSelected,
                    )
                }
            }
            if (visible.isEmpty()) {
                item { EmptyState("No assignments match your search and filters.") }
            } else {
                item {
                    Text(
                        text = "${visible.size} shown",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(visible, key = { it.id }) { assignment ->
                    AssignmentCard(
                        assignment = assignment,
                        today = state.today,
                        onToggleDone = { onToggleDone(assignment.id) },
                        onDelete = { onDelete(assignment.id) },
                        initiallyExpanded = assignment.id == expandedCardId,
                    )
                }
            }
        }

        if (!showAddForm) {
            ExtendedFloatingActionButton(
                onClick = { onShowAddFormChange(true) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }
}
