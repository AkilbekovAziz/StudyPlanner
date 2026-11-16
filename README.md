# Study Planner

An Android app for keeping track of university assignments, built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM** (ViewModel + StateFlow), **Room** and **Navigation Compose**.

Students add assignments for each course, move them through a workflow (**To do → In progress → Submitted → Graded**), and see their progress and full activity history on a statistics screen. Everything is stored in a local Room database, so it is still there after the app is closed and opened again. The **State Lab** tab from the previous homework still shows how `remember`, `rememberSaveable` and a `ViewModel` behave when the Activity is recreated.

## Screenshots

| Assignment list | Detail: workflow and history | Create form with validation |
|---|---|---|
| ![Assignment list](docs/screenshots/01_planner.png) | ![Assignment detail](docs/screenshots/02_detail.png) | ![Form validation](docs/screenshots/03_form_validation.png) |

| Delete confirmation | Grading (status transition with a condition) | Progress statistics and history |
|---|---|---|
| ![Delete confirmation dialog](docs/screenshots/04_delete_confirm.png) | ![Grade dialog](docs/screenshots/05_grade_dialog.png) | ![Progress screen](docs/screenshots/06_progress.png) |

| Empty state (dark theme) | State Lab |
|---|---|
| ![Empty state](docs/screenshots/07_empty_dark.png) | ![State Lab](docs/screenshots/08_state_lab.png) |

## Features

**Assignments (full CRUD, stored in Room)**
- **List** of assignments in a `LazyColumn` with stable keys (the Room id), sorted by due date with finished work at the bottom.
- **Detail screen** (Navigation Compose, `assignment/{id}`) with all fields, the workflow and the assignment's history.
- **Create and edit** on one form screen (`form?id={id}`) with validation: title required, 3–60 characters, notes up to 300 characters, due date required and not in the past (an existing past date may be kept when editing). Errors are shown under each field, with character counters.
- **Delete** from the list or the detail screen, always behind a **confirmation dialog**. A snackbar then offers **Undo**, which restores the assignment with the same id and its history.
- **Search** by title, notes or course, **filter** by status (All / Active / Done) and course. *(kept from the previous homework)*
- **Progress header** with a progress bar and overdue count, and a checkbox on each card for quick submit / reopen. *(kept)*

**Additional feature: assignment workflow with progress statistics and activity history**
- Each assignment moves through **To do → In progress → Submitted → Graded**. Only valid moves are offered as buttons (for example you cannot jump from To do to Graded), and the detail screen shows the current step in a stepper.
- **Conditions:** grading requires a whole number from 0 to 100 (checked in a dialog); submitting after the due date is recorded as **late** with the number of days; reopening a submission clears its submission date; a graded assignment is final, only its grade can be corrected.
- **History:** every create, edit (with the changed fields), status change, grade, delete and restore is written to an `activity_log` table in the same database transaction as the change itself. The detail screen shows the history of one assignment, the Progress tab shows the most recent activity across all assignments. History can be cleared (with confirmation).
- **Progress tab:** completion rate, average grade, on-time vs late submissions, overdue count, a breakdown by status, progress per course, a 7-day submissions chart and an activity streak, all calculated live from Room.

**Feedback and empty states**
- Snackbars for added / saved / deleted (with Undo) / restored / graded / late submission / history cleared.
- Empty states for "no assignments yet" (with an Add button), "nothing matches the filters" (with Clear filters), no history, no statistics, and "assignment not found" (if it was deleted).
- Loading indicators while the first database query runs.

**Other**
- Light and dark Material 3 themes, a bottom navigation bar for Planner / Progress / State Lab, a back arrow on detail and form screens.
- Sample data is inserted once, when the database is first created, so the app is not empty on first launch. After that, only your own changes are stored.

## How the requirements are met

| Requirement | Where |
|---|---|
| `LazyColumn` with stable item keys | `PlannerContent` (`items(visible, key = { it.id })`), history lists in `AssignmentDetailContent` and `ProgressContent` (`key = { it.id }`) |
| List and detail screens with Navigation Compose | `ui/StudyPlannerApp.kt` (`NavHost`), routes in `ui/navigation/Routes.kt`: `planner`, `assignment/{id}`, `form?id={id}`, `progress`, `state_lab` |
| Create and edit forms with validation | `AssignmentFormScreen` + `AssignmentFormFields`, `AssignmentFormViewModel.save()`, rules in `domain/AssignmentValidator.kt` |
| Delete with confirmation dialog | `ConfirmDeleteDialog` used by `PlannerScreen` and `AssignmentDetailScreen`; Undo via `PlannerViewModel.undoDelete` |
| Additional feature (multiple interactions, state changes, persistent data) | Workflow: `domain/StatusWorkflow.kt`, `OfflineAssignmentRepository.changeStatus`, `AssignmentDetailViewModel`, `StatusStepper`, `GradeDialog`. History: `ActivityEntity` / `ActivityDao`. Statistics: `domain/StatsCalculator.kt`, `StatsViewModel`, `ProgressScreen` |
| Empty states and feedback | `EmptyState` composable (4 places), snackbars in `StudyPlannerApp` |
| `ViewModel` + `StateFlow` | `PlannerViewModel`, `AssignmentDetailViewModel`, `AssignmentFormViewModel`, `StatsViewModel`, `StateLabViewModel`; each exposes a `StateFlow` of UI state |
| `collectAsStateWithLifecycle()` | every stateful screen: `PlannerScreen`, `AssignmentDetailScreen`, `AssignmentFormScreen`, `ProgressScreen`, `StateLabScreen` |
| Separate UI, ViewModels, repositories, data sources | packages `ui/`, `viewmodel/`, `data/` (repository), `data/local/` (Room), `domain/` (pure rules) |
| State hoisting, reusable composables | stateful `XxxScreen` → stateless `XxxContent`; reusable `AssignmentCard`, `AssignmentFormFields`, `ChoiceChipRow<T>`, `ConfirmDeleteDialog`, `GradeDialog`, `StatusBadge`, `StatusStepper`, `HistoryItem`, `StatTile`, `WeeklyBarChart`, `EmptyState`, `SearchField`, `ProgressHeader`, `AppScaffold`, `AppBottomBar` |
| User actions go through ViewModel methods | composables only call callbacks such as `viewModel::toggleDone`, `viewModel::save`, `viewModel::onAction`; no composable touches the repository or the database |
| Room: `Entity` and `DAO` | `AssignmentEntity`, `ActivityEntity`, `AssignmentDao`, `ActivityDao`, `StudyDatabase` in `data/local/` |
| Complete CRUD | Create `AssignmentDao.insert`, Read `observeAll` / `observeById`, Update `update`, Delete `delete`, all called from the UI through `OfflineAssignmentRepository` |
| Repository | `data/AssignmentRepository.kt` (interface) and `data/OfflineAssignmentRepository.kt` (Room implementation); created once in `data/AppContainer.kt` |
| Room `Flow` updates the UI automatically | DAO queries return `Flow`; ViewModels turn them into `StateFlow` with `combine(...).stateIn(...)` |
| Data persists after restart | Room database file `study_planner.db` |
| Changes on one screen show on the others | all screens observe the same Room tables, e.g. grading on the detail screen immediately updates the list card, the progress header and the Progress tab |
| Consistent across navigation and configuration changes | state lives in ViewModels (survive rotation) and Room; dialog flags use `rememberSaveable`; the form's fields live in `AssignmentFormViewModel` |
| No unused database code | every DAO method is used by a screen; see the unit tests for the full CRUD + workflow cycle |

## Architecture

```
app/src/main/java/com/aziz/studyplanner/
├── MainActivity.kt                 // sets the Compose content
├── StudyPlannerApplication.kt      // creates the AppContainer once per process
├── data/
│   ├── Models.kt                   // Assignment, Course, Priority, AssignmentStatus, ActivityEntry
│   ├── AssignmentRepository.kt     // repository interface used by the ViewModels
│   ├── OfflineAssignmentRepository.kt  // Room implementation, writes history in the same transaction
│   ├── AppContainer.kt             // manual dependency injection (database + repository)
│   └── local/                      // Room: entities, DAOs, StudyDatabase, SampleData
├── domain/
│   ├── StatusWorkflow.kt           // allowed transitions and their conditions
│   ├── AssignmentValidator.kt      // form validation rules
│   └── StatsCalculator.kt          // statistics for the Progress tab
├── viewmodel/                      // one ViewModel per screen + AppViewModelProvider factory
└── ui/
    ├── StudyPlannerApp.kt          // Scaffold, NavHost, bottom bar, snackbars
    ├── navigation/                 // routes and top-level destinations
    ├── screens/                    // Planner, AssignmentDetail, AssignmentForm, Progress, StateLab
    ├── components/                 // reusable composables
    └── theme/Theme.kt
```

Data flows in one direction:

```
Room (Flow) → Repository (Flow<domain model>) → ViewModel (StateFlow<UiState>) → Screen (collectAsStateWithLifecycle) → stateless Content
                                    ↑                                                       │
                                    └──────────── ViewModel methods ◄──── user events ◄─────┘
```

The ViewModels get the repository through `AppViewModelProvider.Factory`, and the detail and form ViewModels read the `id` route argument from `SavedStateHandle`.

### Database

| Table | Columns |
|---|---|
| `assignments` | `id` (auto), `title`, `course_code`, `due_date` (epoch day), `priority`, `notes`, `status`, `grade`, `submitted_on`, `created_at`, `updated_at` |
| `activity_log` | `id` (auto), `assignment_id` (indexed), `assignment_title`, `type`, `from_status`, `to_status`, `message`, `timestamp` |

`activity_log` has no foreign key on purpose, so "Deleted" entries stay in the history, and an undone delete finds its old history again.

## remember vs rememberSaveable vs ViewModel

| | Where the value lives | Recomposition | Rotation (Activity recreated) | Process death | Typical use |
|---|---|---|---|---|---|
| `remember` | the composition | kept | **lost** | lost | short-lived UI details |
| `rememberSaveable` | the composition + the Activity's saved-instance `Bundle` | kept | **kept** | kept | small UI state the user would expect to keep |
| `ViewModel` | a `ViewModelStore` that outlives the Activity during configuration changes | kept | **kept** | lost (unless saved with `SavedStateHandle`) | screen data and business logic |
| Room | a database file | kept | kept | **kept** | the user's data |

How this app uses each one:

- **`remember`**: whether an `AssignmentCard` is expanded. Losing it on rotation is harmless.
- **`rememberSaveable`**: whether a delete / clear-history dialog or the date picker is open, the State Lab counter.
- **ViewModels**: search and filters, form fields and their errors, the grade dialog, loaded screen state.
- **Room**: the assignments and the history, which survive closing the app.

### Try it

1. Open **State Lab**, tap each **+1** three times, rotate: the `remember` counter goes back to 0, the other two keep 3.
2. Open **New**, type half a title, rotate: the text is still there (it lives in `AssignmentFormViewModel`).
3. Add or grade an assignment, then fully close the app (swipe it away from recent apps) and open it again: the change is still there (Room).

## Running the project

Requirements: Android Studio Ladybug (2024.2) or newer, JDK 17 (bundled with Android Studio), Android SDK 35.

1. Clone the repository:
   ```bash
   git clone https://github.com/AkilbekovAziz/StudyPlanner.git
   ```
2. In Android Studio choose **File → Open** and select the `StudyPlanner` folder. Wait for Gradle sync to finish (it downloads Room, KSP and Navigation the first time).
3. Create or start an emulator (API 26 or newer) or connect a phone with USB debugging on.
4. Select the **app** run configuration and press **Run ▶**.

From the command line:

```bash
./gradlew installDebug        # build and install on a connected device/emulator
./gradlew testDebugUnitTest   # run the unit tests
```

The sample assignments are created only on the very first launch. To start again from the sample data, uninstall the app or clear its storage.

## Tests

`app/src/test` has JVM unit tests (JUnit + `kotlinx-coroutines-test`) with in-memory fake DAOs:

- `StatusWorkflowTest`: allowed and forbidden transitions, late submissions, reopening, grade parsing.
- `AssignmentValidatorTest`: form validation rules.
- `OfflineAssignmentRepositoryTest`: create → read → update → workflow → delete → undo, with the history written at each step; statistics; seeding.
- `ViewModelTest`: form validation and saving updates the list, editing loads values, checkbox / delete / undo through `PlannerViewModel`, grade dialog validation.

## Tech stack

Kotlin 2.0 · Jetpack Compose (BOM 2024.12) · Material 3 · Navigation Compose 2.8 · Room 2.6 (KSP) · AndroidX Lifecycle 2.8 (ViewModel, `collectAsStateWithLifecycle`) · Kotlin Coroutines `Flow` / `StateFlow` · minSdk 26, targetSdk 35
