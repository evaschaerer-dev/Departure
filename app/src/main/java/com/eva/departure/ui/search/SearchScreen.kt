package com.eva.departure.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eva.departure.R
import com.eva.departure.domain.StationSuggestion
import com.eva.departure.ui.theme.DepartureTheme
import org.koin.androidx.compose.koinViewModel

/**
 * Stateful wrapper. This is also where it is decided when the screen closes:
 * after a choice or via the back arrow. Where it goes from there only
 * AppNavigation knows ([onDone]).
 */
@Composable
fun SearchScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchContent(
        state = uiState,
        onQueryChange = viewModel::onQueryChange,
        onSuggestionClick = { suggestion ->
            viewModel.onSuggestionClick(suggestion)
            onDone()
        },
        onSubmit = {
            if (viewModel.onSubmit()) onDone()
        },
        onBack = onDone,
        modifier = modifier,
    )
}

/** Stateless and previewable. */
@Composable
fun SearchContent(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSuggestionClick: (StationSuggestion) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // remember: the same FocusRequester across all recompositions. Without
    // remember, every keystroke would create a new one that has nothing to
    // do with the field any more.
    val focusRequester = remember { FocusRequester() }

    // Runs once as soon as the screen appears: cursor into the field, the
    // keyboard opens. Unit as the key means "depends on nothing".
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.navigate_back),
                )
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.station_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                // Only shown when there is something to clear. The X just
                // reports an empty input – the ViewModel handles it like any
                // other change, and the suggestions disappear immediately
                // (no debounce below 2 characters).
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.clear_query),
                            )
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier
                    // Takes whatever is left next to the arrow.
                    .weight(1f)
                    // The FocusRequester must be attached to an element that
                    // can take focus – otherwise requestFocus() crashes.
                    .focusRequester(focusRequester),
            )
        }

        LazyColumn {
            items(items = state.suggestions, key = { it.id }) { suggestion ->
                ListItem(
                    headlineContent = { Text(suggestion.name) },
                    modifier = Modifier.clickable { onSuggestionClick(suggestion) },
                )
            }
        }
    }
}

// --- Previews -----------------------------------------------------------

@Preview(showBackground = true)
@Composable
private fun SearchContentPreview() {
    DepartureTheme {
        SearchContent(
            state = SearchUiState(
                query = "Bern",
                suggestions = listOf(
                    StationSuggestion(id = "8507000", name = "Bern"),
                    StationSuggestion(id = "8576646", name = "Bern, Bahnhof"),
                    StationSuggestion(id = "8507002", name = "Bern Wankdorf"),
                ),
            ),
            onQueryChange = {},
            onSuggestionClick = {},
            onSubmit = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchContentEmptyPreview() {
    DepartureTheme {
        SearchContent(
            state = SearchUiState(),
            onQueryChange = {},
            onSuggestionClick = {},
            onSubmit = {},
            onBack = {},
        )
    }
}
