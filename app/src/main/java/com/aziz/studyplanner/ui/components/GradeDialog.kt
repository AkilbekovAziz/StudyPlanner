package com.aziz.studyplanner.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

/** Dialog for entering a grade from 0 to 100. Validation happens in the ViewModel. */
@Composable
fun GradeDialog(
    input: String,
    error: String?,
    onInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter grade") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text("Grade (0–100)") },
                suffix = { Text("/100") },
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Save grade") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
