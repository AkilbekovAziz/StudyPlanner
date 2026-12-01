package com.aziz.studyplanner.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.ui.graphics.vector.ImageVector

/** The four top-level destinations shown in the bottom bar. */
enum class TopLevelDestination(val route: String, val label: String, val title: String, val icon: ImageVector) {
    PLANNER(Routes.PLANNER, "Planner", "Study Planner", Icons.AutoMirrored.Filled.List),
    LIBRARY(Routes.LIBRARY, "Library", "Study Library", Icons.Default.Search),
    PROGRESS(Routes.PROGRESS, "Progress", "Progress", Icons.Default.ThumbUp),
    STATE_LAB(Routes.STATE_LAB, "State Lab", "State Lab", Icons.Default.Refresh),
}
