package com.aziz.studyplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aziz.studyplanner.data.Course
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.ui.components.AssignmentFormFields
import com.aziz.studyplanner.ui.components.EmptyState
import com.aziz.studyplanner.viewmodel.AssignmentFormViewModel
import com.aziz.studyplanner.viewmodel.FormEvent
import com.aziz.studyplanner.viewmodel.FormUiState
import java.time.LocalDate

@Composable
fun AssignmentFormScreen(
    viewModel: AssignmentFormViewModel,
    onSaved: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is FormEvent.Saved -> onSaved(event.message)
            }
        }
    }

    AssignmentFormContent(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onNotesChange = viewModel::onNotesChange,
        onCourseChange = viewModel::onCourseChange,
        onPriorityChange = viewModel::onPriorityChange,
        onDueDateChange = viewModel::onDueDateChange,
        onSave = viewModel::save,
        onCancel = onCancel,
    )
}

@Composable
fun AssignmentFormContent(
    state: FormUiState,
    onTitleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onCourseChange: (Course) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onDueDateChange: (LocalDate) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.notFound -> EmptyState(
            title = "Assignment not found",
            message = "It may have been deleted.",
            icon = Icons.Default.Warning,
            actionLabel = "Go back",
            onAction = onCancel,
        )
        else -> Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssignmentFormFields(
                title = state.title,
                notes = state.notes,
                courses = state.courses,
                courseCode = state.courseCode,
                priority = state.priority,
                dueDate = state.dueDate,
                today = state.today,
                titleError = state.titleError,
                notesError = state.notesError,
                dueDateError = state.dueDateError,
                onTitleChange = onTitleChange,
                onNotesChange = onNotesChange,
                onCourseChange = onCourseChange,
                onPriorityChange = onPriorityChange,
                onDueDateChange = onDueDateChange,
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCancel) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onSave, enabled = !state.isSaving) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isEdit) "Save changes" else "Add assignment")
                }
            }
        }
    }
}
