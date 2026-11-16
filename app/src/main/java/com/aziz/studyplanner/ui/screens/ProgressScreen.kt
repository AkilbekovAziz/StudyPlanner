package com.aziz.studyplanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.domain.Stats
import com.aziz.studyplanner.ui.components.ConfirmDeleteDialog
import com.aziz.studyplanner.ui.components.EmptyState
import com.aziz.studyplanner.ui.components.HistoryItem
import com.aziz.studyplanner.ui.components.StatTile
import com.aziz.studyplanner.ui.components.WeeklyBarChart
import com.aziz.studyplanner.ui.components.statusColor
import com.aziz.studyplanner.viewmodel.StatsUiState
import com.aziz.studyplanner.viewmodel.StatsViewModel

@Composable
fun ProgressScreen(
    viewModel: StatsViewModel,
    onShowMessage: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    ProgressContent(state = state, onClearHistory = { confirmClear = true })

    if (confirmClear) {
        ConfirmDeleteDialog(
            title = "Clear activity history?",
            message = "All history entries will be deleted. Your assignments are not affected.",
            confirmLabel = "Clear",
            onConfirm = {
                confirmClear = false
                viewModel.clearHistory()
                onShowMessage("Activity history cleared")
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
fun ProgressContent(
    state: StatsUiState,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val stats = state.stats
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (stats.total == 0) {
            item(key = "empty") {
                EmptyState(
                    title = "No statistics yet",
                    message = "Add assignments on the Planner tab and move them through the workflow to see your progress here.",
                )
            }
        } else {
            item(key = "tiles") { SummaryTiles(stats) }
            item(key = "status") { StatusBreakdown(stats) }
            item(key = "week") {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text("Submissions in the last 7 days", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (stats.streakDays > 0) "Activity streak: ${stats.streakDays} day(s)" else "No activity streak yet",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        WeeklyBarChart(stats.submissionsLast7Days)
                    }
                }
            }
            item(key = "courses") { CourseBreakdown(stats) }
        }
        item(key = "activity-title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recent activity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (state.recentActivity.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) { Text("Clear") }
                }
            }
        }
        if (state.recentActivity.isEmpty()) {
            item(key = "activity-empty") {
                EmptyState(
                    message = "No activity yet. Creating, editing and moving assignments is recorded here.",
                    icon = Icons.Default.DateRange,
                )
            }
        } else {
            items(state.recentActivity, key = { it.id }) { entry ->
                HistoryItem(entry = entry, showTitle = true)
            }
        }
    }
}

@Composable
private fun SummaryTiles(stats: Stats) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("${(stats.completionRate * 100).toInt()}%", "completed", Modifier.weight(1f))
            StatTile(stats.averageGrade?.let { "$it" } ?: "–", "average grade", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("${stats.onTime}", "on time", Modifier.weight(1f))
            StatTile(
                "${stats.late}",
                "submitted late",
                Modifier.weight(1f),
                valueColor = if (stats.late > 0) MaterialTheme.colorScheme.error else null,
            )
            StatTile(
                "${stats.overdue}",
                "overdue",
                Modifier.weight(1f),
                valueColor = if (stats.overdue > 0) MaterialTheme.colorScheme.error else null,
            )
        }
    }
}

@Composable
private fun StatusBreakdown(stats: Stats) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("By status", style = MaterialTheme.typography.titleMedium)
            // One stacked bar, one segment per workflow step.
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp)),
            ) {
                AssignmentStatus.entries.forEach { status ->
                    val count = stats.byStatus[status] ?: 0
                    if (count > 0) {
                        Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(statusColor(status)))
                    }
                }
            }
            AssignmentStatus.entries.forEach { status ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(statusColor(status), CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(status.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("${stats.byStatus[status] ?: 0}", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun CourseBreakdown(stats: Stats) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("By course", style = MaterialTheme.typography.titleMedium)
            stats.perCourse.forEach { course ->
                Column {
                    Row {
                        Text(course.course.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("${course.done}/${course.total}", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { course.fraction },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        strokeCap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
