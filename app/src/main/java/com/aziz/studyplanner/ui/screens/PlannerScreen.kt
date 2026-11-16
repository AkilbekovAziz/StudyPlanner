package com.aziz.studyplanner.ui.screens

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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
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
import com.aziz.studyplanner.ui.components.AssignmentCard
import com.aziz.studyplanner.ui.components.ChoiceChipRow
import com.aziz.studyplanner.ui.components.ConfirmDeleteDialog
import com.aziz.studyplanner.ui.components.EmptyState
import com.aziz.studyplanner.ui.components.ProgressHeader
import com.aziz.studyplanner.ui.components.SearchField
import com.aziz.studyplanner.viewmodel.PlannerUiState
import com.aziz.studyplanner.viewmodel.PlannerViewModel
import com.aziz.studyplanner.viewmodel.StatusFilter

/**
 * Stateful entry point of the list screen: collects the ViewModel's state and
 * hands plain values and callbacks to the stateless [PlannerContent].
 */
@Composable
fun PlannerScreen(
    viewModel: PlannerViewModel,
    onOpenAssignment: (Long) -> Unit,
    onAddAssignment: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // `rememberSaveable`: an open delete dialog is still open after rotation.
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    PlannerContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onStatusFilterChange = viewModel::onStatusFilterChange,
        onCourseSelected = viewModel::onCourseSelected,
        onClearFilters = viewModel::clearFilters,
        onToggleDone = viewModel::toggleDone,
        onOpen = onOpenAssignment,
        onDelete = { pendingDeleteId = it },
        onAdd = onAddAssignment,
    )

    val pending = pendingDeleteId?.let { id -> state.assignments.firstOrNull { it.id == id } }
    if (pending != null) {
        ConfirmDeleteDialog(
            title = "Delete assignment?",
            message = "“${pending.title}” will be removed. You can undo this right after.",
            onConfirm = {
                viewModel.deleteAssignment(pending.id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null },
        )
    }
}

/** Pure UI: draws [state] and reports user actions through callbacks. */
@Composable
fun PlannerContent(
    state: PlannerUiState,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onCourseSelected: (Course) -> Unit,
    onClearFilters: () -> Unit,
    onToggleDone: (Long) -> Unit,
    onOpen: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    expandedCardId: Long? = null,
) {
    val visible = state.visibleAssignments

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                ProgressHeader(
                    doneCount = state.doneCount,
                    totalCount = state.totalCount,
                    overdueCount = state.overdueCount,
                    progress = state.progress,
                )
            }
            item(key = "search") {
                SearchField(query = state.query, onQueryChange = onQueryChange)
            }
            item(key = "filters") {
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
            when {
                state.isLoading -> item(key = "loading") {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.assignments.isEmpty() -> item(key = "empty") {
                    EmptyState(
                        title = "No assignments yet",
                        message = "Tap New to add your first assignment. It is saved on the device.",
                        actionLabel = "Add assignment",
                        onAction = onAdd,
                    )
                }
                visible.isEmpty() -> item(key = "no-match") {
                    EmptyState(
                        title = "Nothing matches",
                        message = "No assignments match your search and filters.",
                        icon = Icons.Default.Search,
                        actionLabel = if (state.hasFilters) "Clear filters" else null,
                        onAction = onClearFilters,
                    )
                }
                else -> {
                    item(key = "count") {
                        Text(
                            text = "${visible.size} shown",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // Stable keys: Room ids, so items keep their state when the list changes.
                    items(visible, key = { it.id }) { assignment ->
                        AssignmentCard(
                            assignment = assignment,
                            today = state.today,
                            onToggleDone = { onToggleDone(assignment.id) },
                            onOpen = { onOpen(assignment.id) },
                            onDelete = { onDelete(assignment.id) },
                            initiallyExpanded = assignment.id == expandedCardId,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAdd,
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("New") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }
}
