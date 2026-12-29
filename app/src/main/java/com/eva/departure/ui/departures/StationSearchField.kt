package com.eva.departure.ui.departures

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.departure.R
import com.eva.departure.ui.theme.DepartureTheme

/**
 * Sieht aus wie ein Suchfeld, ist aber ein Knopf: Antippen öffnet den
 * Suchscreen. Getippt wird erst dort – so hat die Tafel keine Tastatur und
 * keine Vorschlagsliste mehr, die sich über die Abfahrten legt.
 */
@Composable
fun StationSearchBar(
    station: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Die Surface rundet die Ecken ab und schneidet den Inhalt zu – auch die
    // Welle beim Antippen bleibt so innerhalb der Form.
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
    ) {
        Row(
            modifier = Modifier
                // onClickLabel: TalkBack sagt "Doppeltippen, um Haltestelle
                // suchen" statt nur "Doppeltippen zum Aktivieren".
                .clickable(
                    onClickLabel = stringResource(R.string.open_search),
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                // Rein dekorativ: Was der Knopf tut, sagt das onClickLabel.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    text = stringResource(R.string.station_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = station,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** "Haltestelle in meiner Nähe", während der Ortung mit Spinner. */
@Composable
fun UseLocationButton(
    isLocating: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        // Doppelte Ortung verhindern, solange eine läuft.
        enabled = !isLocating,
        modifier = modifier.padding(horizontal = 8.dp),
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

@Preview(showBackground = true)
@Composable
private fun StationSearchBarPreview() {
    DepartureTheme {
        Column {
            StationSearchBar(station = "Bern", onClick = {})
            UseLocationButton(isLocating = false, onClick = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UseLocationButtonLocatingPreview() {
    DepartureTheme {
        UseLocationButton(isLocating = true, onClick = {})
    }
}
