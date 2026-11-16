package com.aziz.studyplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aziz.studyplanner.data.ActivityEntry
import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.domain.StatusAction
import com.aziz.studyplanner.ui.components.ConfirmDeleteDialog
import com.aziz.studyplanner.ui.components.CourseTag
import com.aziz.studyplanner.ui.components.EmptyState
import com.aziz.studyplanner.ui.components.GradeDialog
import com.aziz.studyplanner.ui.components.HistoryItem
import com.aziz.studyplanner.ui.components.PriorityBadge
import com.aziz.studyplanner.ui.components.StatusBadge
import com.aziz.studyplanner.ui.components.StatusStepper
import com.aziz.studyplanner.ui.components.dueText
import com.aziz.studyplanner.ui.components.shortDate
import com.aziz.studyplanner.viewmodel.AssignmentDetailViewModel
import com.aziz.studyplanner.viewmodel.DetailUiState
import java.time.LocalDate

@Composable
fun AssignmentDetailScreen(
    viewModel: AssignmentDetailViewModel,
    onEdit: (Long) -> Unit,
    onDeleteConfirmed: (Long) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val gradeDialog by viewModel.gradeDialog.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.messageFlow.collect { onShowMessage(it) }
    }

    when (val s = state) {
        DetailUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        DetailUiState.NotFound -> EmptyState(
            title = "Assignment not found",
            message = "It may have been deleted.",
            icon = Icons.Default.Warning,
            actionLabel = "Back to list",
            onAction = onBack,
        )
        is DetailUiState.Loaded -> AssignmentDetailContent(
            assignment = s.assignment,
            history = s.history,
            actions = s.actions,
            today = s.today,
            onAction = viewModel::onAction,
            onEdit = { onEdit(s.assignment.id) },
            onDelete = { confirmDelete = true },
        )
    }

    gradeDialog?.let { dialog ->
        GradeDialog(
            input = dialog.input,
            error = dialog.error,
            onInputChange = viewModel::onGradeInputChange,
            onConfirm = viewModel::confirmGrade,
            onDismiss = viewModel::dismissGradeDialog,
        )
    }

    val loaded = state as? DetailUiState.Loaded
    if (confirmDelete && loaded != null) {
        ConfirmDeleteDialog(
            title = "Delete assignment?",
            message = "“${loaded.assignment.title}” will be removed. Its history stays in the activity log.",
            onConfirm = {
                confirmDelete = false
                onDeleteConfirmed(loaded.assignment.id)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignmentDetailContent(
    assignment: Assignment,
    history: List<ActivityEntry>,
    actions: List<StatusAction>,
    today: LocalDate,
    onAction: (StatusAction) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "info") {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(assignment.title, style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CourseTag(assignment.course.code)
                        StatusBadge(assignment.status)
                        PriorityBadge(assignment.priority)
                    }
                    InfoLine("Course", assignment.course.name)
                    InfoLine("Due", "${assignment.dueDate.format(shortDate)} · ${dueText(assignment, today)}")
                    assignment.submittedOn?.let {
                        InfoLine("Submitted", it.format(shortDate) + if (assignment.submittedLate) " (${assignment.daysLate} day(s) late)" else " (on time)")
                    }
                    assignment.grade?.let { InfoLine("Grade", "$it / 100") }
                    if (assignment.notes.isNotBlank()) {
                        HorizontalDivider()
                        Text(assignment.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
        item(key = "workflow") {
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Workflow", style = MaterialTheme.typography.titleMedium)
                    StatusStepper(current = assignment.status)
                    if (assignment.isOverdue(today)) {
                        Text(
                            "This assignment is overdue. Submitting now will be recorded as late.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        actions.forEachIndexed { index, action ->
                            if (index == 0) {
                                Button(onClick = { onAction(action) }) { Text(action.label) }
                            } else {
                                OutlinedButton(onClick = { onAction(action) }) { Text(action.label) }
                            }
                        }
                    }
                }
            }
        }
        item(key = "history-title") {
            Text("History", style = MaterialTheme.typography.titleMedium)
        }
        if (history.isEmpty()) {
            item(key = "history-empty") {
                Text(
                    "No activity recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(history, key = { it.id }) { entry ->
                HistoryItem(entry = entry, showTitle = false)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
