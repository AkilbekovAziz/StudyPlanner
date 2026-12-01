package com.aziz.studyplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aziz.studyplanner.data.Book
import com.aziz.studyplanner.data.CourseCatalog
import com.aziz.studyplanner.data.StudyTopic
import com.aziz.studyplanner.ui.components.BookCard
import com.aziz.studyplanner.ui.components.ChoiceChipRow
import com.aziz.studyplanner.ui.components.EmptyState
import com.aziz.studyplanner.ui.components.SearchField
import com.aziz.studyplanner.viewmodel.BooksUiState
import com.aziz.studyplanner.viewmodel.LibraryUiState
import com.aziz.studyplanner.viewmodel.LibraryViewModel

/**
 * Library tab (stateful): collects [LibraryViewModel.uiState] and forwards user
 * actions to the ViewModel. It has no idea that the data comes from Retrofit.
 */
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onShowMessage: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(viewModel) {
        viewModel.messageFlow.collect { onShowMessage(it) }
    }

    LibraryContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::search,
        onTopicSelected = viewModel::selectTopic,
        onRetry = viewModel::retry,
        onAddToPlanner = viewModel::addToPlanner,
        onOpenBook = { book -> runCatching { uriHandler.openUri(book.webUrl) } },
    )
}

/** Library tab (stateless): search box, topic chips, and the loading / error / empty / list states. */
@Composable
fun LibraryContent(
    state: LibraryUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onTopicSelected: (StudyTopic) -> Unit,
    onRetry: () -> Unit,
    onAddToPlanner: (Book) -> Unit,
    onOpenBook: (Book) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            SearchField(
                query = state.query,
                onQueryChange = onQueryChange,
                placeholder = "Search books, e.g. kotlin",
                onSearch = onSearch,
            )
            Spacer(Modifier.height(8.dp))
            ChoiceChipRow(
                options = state.topics,
                selected = state.selectedTopic,
                label = { it.label },
                onSelect = onTopicSelected,
            )
            Text(
                text = "New reading tasks go to: ${CourseCatalog.byCode(state.courseCode).name}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        when (val books = state.books) {
            BooksUiState.Loading -> LoadingState()

            is BooksUiState.Error -> EmptyState(
                title = "Couldn't load books",
                message = books.message,
                icon = Icons.Default.Warning,
                actionLabel = "Retry",
                onAction = onRetry,
            )

            is BooksUiState.Success -> if (books.books.isEmpty()) {
                EmptyState(
                    title = "No books found",
                    message = "Nothing matched “${books.query}”. Try another word or pick a topic above.",
                    icon = Icons.Default.Search,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "header") {
                        Text(
                            text = "Showing ${books.books.size} of ${books.totalFound} results for “${books.query}”",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(books.books, key = { it.id }) { book ->
                        BookCard(
                            book = book,
                            added = book.id in state.addedBookIds,
                            onAddToPlanner = { onAddToPlanner(book) },
                            onOpen = { onOpenBook(book) },
                        )
                    }
                    item(key = "credit") {
                        Text(
                            text = "Data from Open Library (openlibrary.org)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text("Loading books…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
