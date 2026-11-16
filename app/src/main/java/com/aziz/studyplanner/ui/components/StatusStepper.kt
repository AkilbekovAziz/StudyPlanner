package com.aziz.studyplanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aziz.studyplanner.data.AssignmentStatus

/** Horizontal To do → In progress → Submitted → Graded indicator. */
@Composable
fun StatusStepper(current: AssignmentStatus, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AssignmentStatus.entries.forEachIndexed { index, step ->
            val reached = step.ordinal <= current.ordinal
            val isCurrent = step == current
            val color = if (reached) statusColor(current) else MaterialTheme.colorScheme.outlineVariant
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Line(visible = index > 0, color = if (reached) color else MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 28.dp else 22.dp)
                            .background(color, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (reached && !isCurrent) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        } else {
                            Text("${index + 1}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    val nextReached = index + 1 <= current.ordinal
                    Line(
                        visible = index < AssignmentStatus.entries.lastIndex,
                        color = if (nextReached) color else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Line(visible: Boolean, color: Color, modifier: Modifier) {
    Box(
        modifier
            .height(3.dp)
            .background(if (visible) color else Color.Transparent),
    )
}

/** Spacing helper for rows of action buttons. */
val ActionSpacing = Arrangement.spacedBy(8.dp)
