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
 * Zustandsbehaftete Hülle. Hier entscheidet sich auch, wann der Screen zugeht:
 * nach einer Wahl oder mit dem Zurück-Pfeil. Wohin es dann geht, weiss nur
 * AppNavigation ([onDone]).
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

/** Zustandslos und previewbar. */
@Composable
fun SearchContent(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSuggestionClick: (StationSuggestion) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // remember: Derselbe FocusRequester über alle Recompositions hinweg.
    // Ohne remember gäbe es bei jedem Tastendruck einen neuen, der mit dem
    // Feld nichts mehr zu tun hat.
    val focusRequester = remember { FocusRequester() }

    // Läuft einmal, sobald der Screen erscheint: Cursor ins Feld, Tastatur
    // geht auf. Unit als Schlüssel heisst "hängt von nichts ab".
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
                modifier = Modifier
                    // Nimmt, was neben dem Pfeil übrig ist.
                    .weight(1f)
                    // Der FocusRequester muss an einem Element hängen, das
                    // Fokus annehmen kann – sonst stürzt requestFocus() ab.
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
