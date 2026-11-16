package com.aziz.studyplanner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.aziz.studyplanner.ui.screens.PlannerContent
import com.aziz.studyplanner.ui.screens.StateLabContent
import com.aziz.studyplanner.ui.theme.StudyPlannerTheme
import com.aziz.studyplanner.viewmodel.PlannerViewModel

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PlannerPreview() {
    val state = PlannerViewModel().uiState.value
    StudyPlannerTheme {
        AppScaffold(selectedTab = AppTab.PLANNER, onTabSelected = {}) {
            PlannerContent(
                state = state,
                showAddForm = false,
                onShowAddFormChange = {},
                onQueryChange = {},
                onStatusFilterChange = {},
                onCourseSelected = {},
                onToggleDone = {},
                onDelete = {},
                onAdd = { _, _, _, _, _ -> },
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun StateLabPreview() {
    StudyPlannerTheme {
        AppScaffold(selectedTab = AppTab.STATE_LAB, onTabSelected = {}) {
            StateLabContent(0, 3, 3, {}, {}, {}, {})
        }
    }
}
