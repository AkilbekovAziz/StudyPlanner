package com.aziz.studyplanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.Priority

/** Small coloured pill showing an assignment's priority. */
@Composable
fun PriorityBadge(priority: Priority, modifier: Modifier = Modifier) {
    val (container, content) = when (priority) {
        Priority.HIGH -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        Priority.MEDIUM -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        Priority.LOW -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Pill(text = priority.label, container = container, content = content, modifier = modifier)
}

/** Course code tag, e.g. "MP". */
@Composable
fun CourseTag(code: String, modifier: Modifier = Modifier) {
    Pill(
        text = code,
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier,
    )
}

/** The colour used for each workflow step, shared by the badge, the stepper and the charts. */
@Composable
fun statusColor(status: AssignmentStatus): Color = when (status) {
    AssignmentStatus.TODO -> MaterialTheme.colorScheme.outline
    AssignmentStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary
    AssignmentStatus.SUBMITTED -> MaterialTheme.colorScheme.primary
    AssignmentStatus.GRADED -> Color(0xFF2E7D32)
}

/** Pill with the workflow status, e.g. "In progress". */
@Composable
fun StatusBadge(status: AssignmentStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Pill(text = status.label, container = color.copy(alpha = 0.16f), content = color, modifier = modifier)
}

@Composable
private fun Pill(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(container, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = content)
    }
}
