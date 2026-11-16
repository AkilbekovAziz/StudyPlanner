package com.aziz.studyplanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aziz.studyplanner.data.Course
import com.aziz.studyplanner.data.Priority

private val dueOptions = listOf(1 to "Tomorrow", 3 to "In 3 days", 7 to "In a week", 14 to "In 2 weeks")

/**
 * Form for a new assignment. The text the user is typing lives in
 * `rememberSaveable`, so a half-filled form survives rotation. The finished
 * assignment is handed to the ViewModel through [onAdd].
 */
@Composable
fun AddAssignmentForm(
    courses: List<Course>,
    onAdd: (title: String, course: Course, daysUntilDue: Int, priority: Priority, notes: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialTitle: String = "",
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var notes by rememberSaveable { mutableStateOf("") }
    var courseIndex by rememberSaveable { mutableIntStateOf(0) }
    var priority by rememberSaveable { mutableStateOf(Priority.MEDIUM) }
    var daysUntilDue by rememberSaveable { mutableIntStateOf(7) }
    var showError by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("New assignment", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    showError = false
                },
                label = { Text("Title") },
                isError = showError,
                supportingText = if (showError) {
                    { Text("Title cannot be empty") }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            FormLabel("Course")
            ChoiceChipRow(
                options = courses,
                selected = courses.getOrNull(courseIndex),
                label = { it.code },
                onSelect = { courseIndex = courses.indexOf(it) },
            )
            FormLabel("Priority")
            ChoiceChipRow(
                options = Priority.entries,
                selected = priority,
                label = { it.label },
                onSelect = { priority = it },
            )
            FormLabel("Due")
            ChoiceChipRow(
                options = dueOptions,
                selected = dueOptions.first { it.first == daysUntilDue },
                label = { it.second },
                onSelect = { daysUntilDue = it.first },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onCancel) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            showError = true
                        } else {
                            onAdd(title, courses[courseIndex], daysUntilDue, priority, notes)
                            title = ""
                            notes = ""
                        }
                    },
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add")
                }
            }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
