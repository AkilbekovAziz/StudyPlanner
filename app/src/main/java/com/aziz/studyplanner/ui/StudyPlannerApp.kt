package com.aziz.studyplanner.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aziz.studyplanner.ui.screens.PlannerScreen
import com.aziz.studyplanner.ui.screens.StateLabScreen
import com.aziz.studyplanner.viewmodel.PlannerViewModel
import com.aziz.studyplanner.viewmodel.StateLabViewModel

enum class AppTab(val title: String, val icon: ImageVector) {
    PLANNER("Planner", Icons.AutoMirrored.Filled.List),
    STATE_LAB("State Lab", Icons.Default.Refresh),
}

@Composable
fun StudyPlannerApp(
    plannerViewModel: PlannerViewModel = viewModel(),
    stateLabViewModel: StateLabViewModel = viewModel(),
) {
    // `rememberSaveable`: the selected tab is kept when the device rotates.
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.PLANNER) }

    AppScaffold(selectedTab = selectedTab, onTabSelected = { selectedTab = it }) {
        when (selectedTab) {
            AppTab.PLANNER -> PlannerScreen(plannerViewModel)
            AppTab.STATE_LAB -> StateLabScreen(stateLabViewModel)
        }
    }
}

/** Top app bar + bottom navigation shared by both tabs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (selectedTab == AppTab.PLANNER) "Study Planner" else "State Lab") },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { onTabSelected(tab) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.title) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding)) {
            content()
        }
    }
}
