package com.aziz.studyplanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aziz.studyplanner.data.Course
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.domain.AssignmentValidator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val longDate = DateTimeFormatter.ofPattern("EEE, MMM d yyyy", Locale.ENGLISH)

/**
 * The fields of the create / edit form. Fully stateless (state hoisting): every
 * value comes in as a parameter and every change goes out through a callback.
 */
@Composable
fun AssignmentFormFields(
    title: String,
    notes: String,
    courses: List<Course>,
    courseCode: String,
    priority: Priority,
    dueDate: LocalDate?,
    today: LocalDate,
    titleError: String?,
    notesError: String?,
    dueDateError: String?,
    onTitleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onCourseChange: (Course) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onDueDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    // `rememberSaveable`: the date picker stays open if the device rotates.
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text("Title") },
            isError = titleError != null,
            supportingText = {
                Row {
                    Text(titleError ?: "Required", modifier = Modifier.weight(1f))
                    Text("${title.trim().length}/${AssignmentValidator.MAX_TITLE}")
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text("Notes (optional)") },
            isError = notesError != null,
            supportingText = {
                Row {
                    Text(notesError ?: "", modifier = Modifier.weight(1f))
                    Text("${notes.trim().length}/${AssignmentValidator.MAX_NOTES}")
                }
            },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        FormLabel("Course")
        ChoiceChipRow(
            options = courses,
            selected = courses.firstOrNull { it.code == courseCode },
            label = { it.name },
            onSelect = onCourseChange,
        )
        FormLabel("Priority")
        ChoiceChipRow(
            options = Priority.entries,
            selected = priority,
            label = { it.label },
            onSelect = onPriorityChange,
        )
        FormLabel("Due date")
        val quick = listOf(1L to "Tomorrow", 3L to "In 3 days", 7L to "In a week", 14L to "In 2 weeks")
        ChoiceChipRow(
            options = quick,
            selected = quick.firstOrNull { today.plusDays(it.first) == dueDate },
            label = { it.second },
            onSelect = { onDueDateChange(today.plusDays(it.first)) },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { showDatePicker = true }) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(dueDate?.format(longDate) ?: "Pick a date")
            }
        }
        if (dueDateError != null) {
            Text(dueDateError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
        }
    }

    if (showDatePicker) {
        DueDatePickerDialog(
            initial = dueDate ?: today,
            onPick = {
                onDueDateChange(it)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueDatePickerDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // The Material date picker works with UTC midnight milliseconds.
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
