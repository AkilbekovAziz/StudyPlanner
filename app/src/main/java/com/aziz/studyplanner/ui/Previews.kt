package com.aziz.studyplanner.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.aziz.studyplanner.data.ActivityEntry
import com.aziz.studyplanner.data.ActivityType
import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.Book
import com.aziz.studyplanner.data.CourseCatalog
import com.aziz.studyplanner.data.Priority
import com.aziz.studyplanner.domain.StatsCalculator
import com.aziz.studyplanner.domain.StatusWorkflow
import com.aziz.studyplanner.ui.navigation.TopLevelDestination
import com.aziz.studyplanner.ui.screens.AssignmentDetailContent
import com.aziz.studyplanner.ui.screens.LibraryContent
import com.aziz.studyplanner.ui.screens.PlannerContent
import com.aziz.studyplanner.ui.screens.ProgressContent
import com.aziz.studyplanner.ui.screens.StateLabContent
import com.aziz.studyplanner.ui.theme.StudyPlannerTheme
import com.aziz.studyplanner.viewmodel.BooksUiState
import com.aziz.studyplanner.viewmodel.LibraryUiState
import com.aziz.studyplanner.viewmodel.PlannerUiState
import com.aziz.studyplanner.viewmodel.StatsUiState
import java.time.LocalDate
import java.time.ZoneId

/** Sample data for Android Studio previews only. The running app reads everything from Room. */
internal object PreviewData {
    val today: LocalDate = LocalDate.of(2026, 11, 16)
    private val c = CourseCatalog.courses
    private fun at(daysAgo: Long, hour: Int) =
        today.minusDays(daysAgo).atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val assignments = listOf(
        Assignment(1, "Task 3: Room and MVVM app", c[0], today.plusDays(7), Priority.HIGH,
            "Room, Navigation Compose, list/detail/form screens.", AssignmentStatus.IN_PROGRESS),
        Assignment(2, "Read paper on Raft consensus", c[2], today.plusDays(3), Priority.MEDIUM,
            "Summarise leader election in one page."),
        Assignment(3, "Linear regression lab", c[1], today.plusDays(1), Priority.HIGH),
        Assignment(4, "Quiz 1 preparation", c[1], today.minusDays(2), Priority.MEDIUM),
        Assignment(5, "Task 2: Jetpack Compose app", c[0], today.minusDays(5), Priority.HIGH,
            status = AssignmentStatus.SUBMITTED, submittedOn = today.minusDays(6)),
        Assignment(6, "HW1: Kotlin console app", c[0], today.minusDays(30), Priority.MEDIUM,
            status = AssignmentStatus.GRADED, grade = 92, submittedOn = today.minusDays(31)),
    )

    val history = listOf(
        ActivityEntry(5, 1, "Task 3: Room and MVVM app", ActivityType.EDITED, null, null, "Edited due date", at(0, 11)),
        ActivityEntry(4, 5, "Task 2: Jetpack Compose app", ActivityType.STATUS_CHANGED,
            AssignmentStatus.IN_PROGRESS, AssignmentStatus.SUBMITTED, "In progress → Submitted", at(1, 18)),
        ActivityEntry(3, 1, "Task 3: Room and MVVM app", ActivityType.STATUS_CHANGED,
            AssignmentStatus.TODO, AssignmentStatus.IN_PROGRESS, "To do → In progress", at(2, 9)),
        ActivityEntry(2, 6, "HW1: Kotlin console app", ActivityType.GRADED,
            AssignmentStatus.SUBMITTED, AssignmentStatus.GRADED, "Graded 92/100", at(3, 12)),
        ActivityEntry(1, 1, "Task 3: Room and MVVM app", ActivityType.CREATED, null, AssignmentStatus.TODO, "Created", at(4, 10)),
    )

    val books = listOf(
        Book("/works/OL1W", "Android Programming: The Big Nerd Ranch Guide", listOf("Bill Phillips", "Chris Stewart"),
            2013, 9, 580, null, listOf("Android (Electronic resource)", "Application software")),
        Book("/works/OL2W", "Kotlin in Action", listOf("Dmitry Jemerov", "Svetlana Isakova"), 2017, 4, 360, null,
            listOf("Kotlin (Computer program language)")),
        Book("/works/OL3W", "Head First Android Development", listOf("Dawn Griffiths", "David Griffiths"), 2015, 3, 734, null,
            emptyList()),
    )
}

@Composable
private fun PreviewScaffold(destination: TopLevelDestination?, title: String, content: @Composable () -> Unit) {
    StudyPlannerTheme {
        AppScaffold(
            title = title,
            snackbarHostState = remember { SnackbarHostState() },
            showBack = destination == null,
            onBack = {},
            bottomBar = { destination?.let { AppBottomBar(selected = it, onSelect = {}) } },
            content = content,
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PlannerPreview() {
    PreviewScaffold(TopLevelDestination.PLANNER, "Study Planner") {
        PlannerContent(
            state = PlannerUiState(PreviewData.today, CourseCatalog.courses, PreviewData.assignments),
            onQueryChange = {}, onStatusFilterChange = {}, onCourseSelected = {}, onClearFilters = {},
            onToggleDone = {}, onOpen = {}, onDelete = {}, onAdd = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PlannerEmptyPreview() {
    PreviewScaffold(TopLevelDestination.PLANNER, "Study Planner") {
        PlannerContent(
            state = PlannerUiState(PreviewData.today, CourseCatalog.courses, emptyList()),
            onQueryChange = {}, onStatusFilterChange = {}, onCourseSelected = {}, onClearFilters = {},
            onToggleDone = {}, onOpen = {}, onDelete = {}, onAdd = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun DetailPreview() {
    val assignment = PreviewData.assignments.first()
    PreviewScaffold(null, "Assignment") {
        AssignmentDetailContent(
            assignment = assignment,
            history = PreviewData.history.filter { it.assignmentId == assignment.id },
            actions = StatusWorkflow.actionsFor(assignment.status),
            today = PreviewData.today,
            onAction = {}, onEdit = {}, onDelete = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LibraryPreview() {
    PreviewScaffold(TopLevelDestination.LIBRARY, "Study Library") {
        LibraryContent(
            state = LibraryUiState(
                books = BooksUiState.Success("android programming", 523, PreviewData.books),
                addedBookIds = setOf("/works/OL2W"),
            ),
            onQueryChange = {}, onSearch = {}, onTopicSelected = {}, onRetry = {}, onAddToPlanner = {}, onOpenBook = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LibraryErrorPreview() {
    PreviewScaffold(TopLevelDestination.LIBRARY, "Study Library") {
        LibraryContent(
            state = LibraryUiState(books = BooksUiState.Error("No internet connection. Check your network and try again.")),
            onQueryChange = {}, onSearch = {}, onTopicSelected = {}, onRetry = {}, onAddToPlanner = {}, onOpenBook = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ProgressPreview() {
    PreviewScaffold(TopLevelDestination.PROGRESS, "Progress") {
        ProgressContent(
            state = StatsUiState(
                stats = StatsCalculator.compute(PreviewData.assignments, PreviewData.history, CourseCatalog.courses, PreviewData.today),
                recentActivity = PreviewData.history,
            ),
            onClearHistory = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun StateLabPreview() {
    PreviewScaffold(TopLevelDestination.STATE_LAB, "State Lab") {
        StateLabContent(0, 3, 3, {}, {}, {}, {})
    }
}
