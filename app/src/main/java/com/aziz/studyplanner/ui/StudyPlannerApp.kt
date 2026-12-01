package com.aziz.studyplanner.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aziz.studyplanner.ui.navigation.Routes
import com.aziz.studyplanner.ui.navigation.TopLevelDestination
import com.aziz.studyplanner.ui.screens.AssignmentDetailScreen
import com.aziz.studyplanner.ui.screens.AssignmentFormScreen
import com.aziz.studyplanner.ui.screens.LibraryScreen
import com.aziz.studyplanner.ui.screens.PlannerScreen
import com.aziz.studyplanner.ui.screens.ProgressScreen
import com.aziz.studyplanner.ui.screens.StateLabScreen
import com.aziz.studyplanner.viewmodel.AppViewModelProvider
import com.aziz.studyplanner.viewmodel.PlannerEvent
import com.aziz.studyplanner.viewmodel.PlannerViewModel
import kotlinx.coroutines.launch

/**
 * Root of the UI: one Scaffold (top bar, bottom bar, snackbar) around a NavHost.
 *
 * [PlannerViewModel] is created here, at activity level, because deleting (with
 * Undo) can start on the list or on the detail screen.
 */
@Composable
fun StudyPlannerApp(
    navController: NavHostController = rememberNavController(),
    plannerViewModel: PlannerViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { text -> scope.launch { snackbarHostState.showSnackbar(text) } }

    // Planner events: plain messages, and "Deleted" with an Undo action.
    LaunchedEffect(plannerViewModel) {
        plannerViewModel.eventFlow.collect { event ->
            when (event) {
                is PlannerEvent.Message -> launch { snackbarHostState.showSnackbar(event.text) }
                is PlannerEvent.Deleted -> launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "Deleted “${event.assignment.title}”",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) plannerViewModel.undoDelete(event.assignment)
                }
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val topLevel = TopLevelDestination.entries.firstOrNull { it.route == currentDestination?.route }
    val title = when (currentDestination?.route) {
        Routes.DETAIL -> "Assignment"
        Routes.FORM -> if ((backStackEntry?.arguments?.getLong(Routes.ARG_ID) ?: -1L) > 0) "Edit assignment" else "New assignment"
        else -> topLevel?.title ?: "Study Planner"
    }

    AppScaffold(
        title = title,
        snackbarHostState = snackbarHostState,
        showBack = topLevel == null && currentDestination != null,
        onBack = { navController.navigateUp() },
        bottomBar = {
            if (topLevel != null) {
                AppBottomBar(
                    selected = topLevel,
                    onSelect = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) {
        NavHost(navController = navController, startDestination = Routes.PLANNER) {
            composable(Routes.PLANNER) {
                PlannerScreen(
                    viewModel = plannerViewModel,
                    onOpenAssignment = { navController.navigate(Routes.detail(it)) },
                    onAddAssignment = { navController.navigate(Routes.newAssignment()) },
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onShowMessage = showMessage,
                )
            }
            composable(Routes.PROGRESS) {
                ProgressScreen(
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onShowMessage = showMessage,
                )
            }
            composable(Routes.STATE_LAB) {
                StateLabScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory))
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.LongType }),
            ) {
                AssignmentDetailScreen(
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onEdit = { id -> navController.navigate(Routes.editAssignment(id)) },
                    onDeleteConfirmed = { id ->
                        navController.popBackStack()
                        plannerViewModel.deleteAssignment(id)
                    },
                    onBack = { navController.popBackStack() },
                    onShowMessage = showMessage,
                )
            }
            composable(
                route = Routes.FORM,
                arguments = listOf(
                    navArgument(Routes.ARG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) {
                AssignmentFormScreen(
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onSaved = { message ->
                        navController.popBackStack()
                        showMessage(message)
                    },
                    onCancel = { navController.popBackStack() },
                )
            }
        }
    }
}

/** Bottom navigation between the top-level screens. */
@Composable
fun AppBottomBar(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(destination.label) },
            )
        }
    }
}

/** Top app bar + bottom bar + snackbar host shared by every screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    snackbarHostState: SnackbarHostState,
    showBack: Boolean,
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        bottomBar = bottomBar,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding)) {
            content()
        }
    }
}
