package com.aziz.studyplanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aziz.studyplanner.data.ActivityEntry
import com.aziz.studyplanner.data.ActivityType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormat = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.ENGLISH)

fun formatTimestamp(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(timeFormat)

/** One row of the history timeline. [showTitle] adds the assignment title (used on the Progress screen). */
@Composable
fun HistoryItem(entry: ActivityEntry, showTitle: Boolean, modifier: Modifier = Modifier) {
    val dotColor = when (entry.type) {
        ActivityType.DELETED -> MaterialTheme.colorScheme.error
        ActivityType.CREATED, ActivityType.RESTORED, ActivityType.EDITED -> MaterialTheme.colorScheme.outline
        ActivityType.STATUS_CHANGED, ActivityType.GRADED ->
            entry.toStatus?.let { statusColor(it) } ?: MaterialTheme.colorScheme.outline
    }
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(10.dp)
                .background(dotColor, CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (showTitle) {
                Text(entry.assignmentTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            }
            Text(entry.message, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            formatTimestamp(entry.timestamp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
