package com.aziz.studyplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aziz.studyplanner.ui.components.StateCounterCard
import com.aziz.studyplanner.viewmodel.StateLabViewModel

/**
 * Demonstrates what happens to state when the Activity is recreated.
 * Tap each +1 a few times, then rotate the device:
 *  - the `remember` counter goes back to 0,
 *  - the `rememberSaveable` counter keeps its value (saved in a Bundle),
 *  - the ViewModel counter keeps its value (the ViewModel outlives the Activity).
 */
@Composable
fun StateLabScreen(viewModel: StateLabViewModel) {
    var rememberCount by remember { mutableIntStateOf(0) }
    var saveableCount by rememberSaveable { mutableIntStateOf(0) }
    val viewModelCount by viewModel.count.collectAsStateWithLifecycle()

    StateLabContent(
        rememberCount = rememberCount,
        saveableCount = saveableCount,
        viewModelCount = viewModelCount,
        onRememberIncrement = { rememberCount++ },
        onSaveableIncrement = { saveableCount++ },
        onViewModelIncrement = viewModel::increment,
        onReset = {
            rememberCount = 0
            saveableCount = 0
            viewModel.reset()
        },
    )
}

@Composable
fun StateLabContent(
    rememberCount: Int,
    saveableCount: Int,
    viewModelCount: Int,
    onRememberIncrement: () -> Unit,
    onSaveableIncrement: () -> Unit,
    onViewModelIncrement: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Row(Modifier.padding(16.dp)) {
                Icon(Icons.Default.Info, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Tap each +1 a few times, then rotate the device. " +
                        "Rotation destroys and recreates the Activity, and each counter reacts differently.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        StateCounterCard(
            title = "remember",
            description = "Kept across recompositions only. Resets to 0 on rotation.",
            count = rememberCount,
            onIncrement = onRememberIncrement,
        )
        StateCounterCard(
            title = "rememberSaveable",
            description = "Saved into the Activity's Bundle. Survives rotation and process death.",
            count = saveableCount,
            onIncrement = onSaveableIncrement,
        )
        StateCounterCard(
            title = "ViewModel",
            description = "Lives outside the Activity. Survives rotation; cleared when the screen is finished.",
            count = viewModelCount,
            onIncrement = onViewModelIncrement,
        )
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
            Text("Reset all counters")
        }
    }
}
