# Study Planner

An Android app for keeping track of university assignments, built with **Kotlin**, **Jetpack Compose**, **Material 3** and **ViewModel**.

Students add assignments for each course, mark them done, and search or filter the list to see what is due next. A second tab, **State Lab**, shows side by side how `remember`, `rememberSaveable` and a `ViewModel` behave when the Activity is recreated (for example on device rotation).

## Screenshots

| Planner | Adding an assignment |
|---|---|
| ![Planner list](docs/screenshots/01_planner.png) | ![Add assignment form](docs/screenshots/02_add_form.png) |

| Search (dark theme) | State Lab after rotation |
|---|---|
| ![Search results in dark theme](docs/screenshots/03_search_dark.png) | ![State Lab counters after rotation](docs/screenshots/04_state_lab.png) |

## Features

- **Assignment list** in a `LazyColumn` of Material 3 `Card`s, sorted by due date with finished items at the bottom.
- **Progress header** with an `Image`, a progress bar and done / overdue counters.
- **Mark as done** with a `Checkbox`; the title is struck through and the progress bar updates.
- **Search** by title, notes or course name with a `TextField`.
- **Filter** by status (All / Active / Done) and by course with Material 3 filter chips.
- **Add assignments** with a form (title, notes, course, priority, due date) and input validation.
- **Expand a card** to see the course name, notes and a **Delete** button.
- **Due-date labels** such as "Due tomorrow" or "2 days overdue", with overdue items highlighted in red.
- **Light and dark themes** with a consistent custom Material 3 colour scheme.
- **State Lab** tab to demonstrate state across Activity recreation.

## How the requirements are met

| Requirement | Where |
|---|---|
| Kotlin + Jetpack Compose | whole app, `MainActivity.setContent { … }` |
| Material 3 and consistent styling | `ui/theme/Theme.kt` (custom light/dark `ColorScheme` and `Typography`), M3 `Card`, `FilterChip`, `NavigationBar`, `CenterAlignedTopAppBar`, `ExtendedFloatingActionButton` |
| ≥ 3 reusable composables | `AssignmentCard`, `ProgressHeader`, `SearchField`, `ChoiceChipRow<T>` (generic, used 5 times), `PriorityBadge`, `CourseTag`, `AddAssignmentForm`, `EmptyState`, `StateCounterCard`, `AppScaffold` in `ui/components/` and `ui/StudyPlannerApp.kt` |
| `Row`, `Column`, `Box` | e.g. `AssignmentCard` (Row/Column), `ProgressHeader` (Box for the round icon), `PlannerContent` (Box to place the FAB over the list) |
| `LazyColumn`, `Card`, `Text`, `Image` | `PlannerContent`, `AssignmentCard`, `ProgressHeader`, `EmptyState` |
| ≥ 2 user interactions | add, search, filter by status, filter by course, mark done, expand, delete |
| Input components | `OutlinedTextField`, `Checkbox`, `Button`, `TextButton`, `FilterChip` |
| UI updates on user action | the screen observes `StateFlow<PlannerUiState>` and recomposes on every change |
| `remember` / `rememberSaveable` | see the table below |
| ViewModel | `viewmodel/PlannerViewModel.kt`, `viewmodel/StateLabViewModel.kt` |
| UI separated from state | `PlannerScreen` (stateful, talks to the ViewModel) → `PlannerContent` (stateless, only parameters and callbacks); the same split for `StateLabScreen` → `StateLabContent` |
| State during Activity recreation | **State Lab** tab, and the behaviour described below |

## Architecture

```
app/src/main/java/com/aziz/studyplanner/
├── MainActivity.kt              // sets the Compose content
├── data/
│   ├── Models.kt                // Assignment, Course, Priority
│   └── AssignmentRepository.kt  // in-memory courses and sample assignments
├── viewmodel/
│   ├── PlannerViewModel.kt      // list, search, filters, add/toggle/delete logic
│   └── StateLabViewModel.kt     // counter for the State Lab demo
└── ui/
    ├── StudyPlannerApp.kt       // Scaffold, top bar, bottom navigation
    ├── screens/                 // PlannerScreen/Content, StateLabScreen/Content
    ├── components/              // reusable composables
    └── theme/Theme.kt
```

Data flows in one direction. The ViewModel exposes one immutable `PlannerUiState` through a `StateFlow`. The UI collects it with `collectAsStateWithLifecycle()`, draws it, and sends user events back as function calls (`onQueryChange`, `toggleDone`, `addAssignment`, …). The composables never modify the list themselves.

## remember vs rememberSaveable vs ViewModel

| | Where the value lives | Recomposition | Rotation (Activity recreated) | Process death | Typical use |
|---|---|---|---|---|---|
| `remember` | the composition | kept | **lost** | lost | short-lived UI details |
| `rememberSaveable` | the composition + the Activity's saved-instance `Bundle` | kept | **kept** | kept | small UI state the user would expect to keep (typed text, open tab) |
| `ViewModel` | a `ViewModelStore` that outlives the Activity during configuration changes | kept | **kept** | lost (unless saved with `SavedStateHandle`) | screen data and business logic |

How this app uses each one:

- **`remember`**: whether an `AssignmentCard` is expanded. Losing it on rotation is harmless.
- **`rememberSaveable`**: the text typed into the add form, the chosen course/priority/due date, whether the form is open, and the selected bottom tab. A half-typed assignment survives rotation.
- **`PlannerViewModel`**: the assignment list, search query and filters. They survive rotation because the ViewModel is not recreated with the Activity.

### Try it

1. Open the **State Lab** tab and tap each **+1** three times.
2. Rotate the device or emulator.
3. The `remember` counter goes back to 0, while the `rememberSaveable` and `ViewModel` counters still show 3.

The same works on the Planner tab: type a search, open the add form and type a title, expand a card, then rotate. The search, filters, list changes and form text are all kept; only the expanded card collapses.

## Running the project

Requirements: Android Studio Ladybug (2024.2) or newer, JDK 17 (bundled with Android Studio), Android SDK 35.

1. Clone the repository:
   ```bash
   git clone https://github.com/AkilbekovAziz/StudyPlanner.git
   ```
2. In Android Studio choose **File → Open** and select the `StudyPlanner` folder. Wait for Gradle sync to finish.
3. Create or start an emulator (API 26 or newer) or connect a phone with USB debugging on.
4. Select the **app** run configuration and press **Run ▶**.

From the command line:

```bash
./gradlew installDebug        # build and install on a connected device/emulator
```

To see rotation in the emulator, turn on auto-rotate and use the rotate buttons in the emulator toolbar.

## Tech stack

Kotlin 2.0 · Jetpack Compose (BOM 2024.12) · Material 3 · AndroidX Lifecycle ViewModel 2.8 · Kotlin Coroutines `StateFlow` · minSdk 26, targetSdk 35
