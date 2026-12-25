package com.eva.abfahrt.ui.departures

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.abfahrt.R
import com.eva.abfahrt.ui.theme.AbfahrtTheme

/**
 * Eingabefeld für die Haltestelle plus Standort-Button. Zustandslos: Der Text
 * kommt von aussen, Änderungen gehen als Lambda zurück.
 */
@Composable
fun StationSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onUseLocation: () -> Unit,
    modifier: Modifier = Modifier,
    isLocating: Boolean = false,
) {
    val keyboard = LocalSoftwareKeyboardController.current

    // Beide Wege zum Absenden - Lupe auf der Tastatur und Button - sollen
    // dasselbe tun. Deshalb einmal definiert statt zweimal kopiert.
    val submit = {
        keyboard?.hide()
        onSearch()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.station_label)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
            )

            Button(onClick = submit, enabled = query.trim().length >= 2) {
                Text(stringResource(R.string.search))
            }
        }

        TextButton(
            onClick = {
                keyboard?.hide()
                onUseLocation()
            },
            // Doppelte Ortung verhindern, solange eine laeuft.
            enabled = !isLocating,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            if (isLocating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
                Text(
                    text = stringResource(R.string.locating),
                    modifier = Modifier.padding(start = 8.dp),
                )
            } else {
                Text(stringResource(R.string.use_location))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StationSearchFieldPreview() {
    AbfahrtTheme {
        StationSearchField(
            query = "Bern",
            onQueryChange = {},
            onSearch = {},
            onUseLocation = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StationSearchFieldLocatingPreview() {
    AbfahrtTheme {
        StationSearchField(
            query = "Bern",
            onQueryChange = {},
            onSearch = {},
            onUseLocation = {},
            isLocating = true,
        )
    }
}
