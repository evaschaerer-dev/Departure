package com.eva.departure.ui.departures

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.departure.R
import com.eva.departure.domain.Station
import com.eva.departure.ui.theme.DepartureTheme

/**
 * Name der angezeigten Haltestelle mit Herz zum Merken.
 *
 * [IconToggleButton] statt `IconButton`: Er meldet Screenreadern den Zustand
 * ("Favorit, ausgewählt" / "nicht ausgewählt"). Deshalb reicht eine einzige
 * Beschriftung, statt je eine für Hinzufügen und Entfernen.
 */
@Composable
fun CurrentStationRow(
    station: Station,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = station.name,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )

        IconToggleButton(
            checked = isFavorite,
            // Der neue Wert interessiert nicht: Das ViewModel kennt den
            // aktuellen Zustand selbst und dreht ihn um.
            onCheckedChange = { onToggleFavorite() },
        ) {
            Icon(
                painter = painterResource(
                    if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                ),
                contentDescription = stringResource(R.string.favorite_toggle),
            )
        }
    }
}

/** Gespeicherte Favoriten als waagrecht scrollbare Chips. Leer → nichts. */
@Composable
fun FavoritesRow(
    favorites: List<Station>,
    onFavoriteClick: (Station) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (favorites.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.favorites_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            // contentPadding statt padding: So scrollen die Chips bis an den
            // Rand, starten aber eingerückt.
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = favorites, key = { it.id }) { station ->
                AssistChip(
                    onClick = { onFavoriteClick(station) },
                    label = { Text(station.name) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CurrentStationRowPreview() {
    DepartureTheme {
        Column {
            CurrentStationRow(Station("8507000", "Bern"), isFavorite = true, onToggleFavorite = {})
            CurrentStationRow(Station("8503000", "Zürich HB"), isFavorite = false, onToggleFavorite = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FavoritesRowPreview() {
    DepartureTheme {
        FavoritesRow(
            favorites = listOf(
                Station("8507000", "Bern"),
                Station("8503000", "Zürich HB"),
                Station("8592050", "Lausanne, gare"),
            ),
            onFavoriteClick = {},
        )
    }
}
