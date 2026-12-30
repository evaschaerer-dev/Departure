package com.eva.departure.ui.departures

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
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
 * Name of the shown stop with a heart to save it.
 *
 * [IconToggleButton] instead of `IconButton`: it reports the state to screen
 * readers ("Favorite, selected" / "not selected"). So a single label is
 * enough instead of one each for adding and removing.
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
            // The new value doesn't matter: the ViewModel knows the current
            // state itself and flips it.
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

/**
 * Saved favorites as chips that wrap onto the next line when they don't fit.
 * Empty → nothing.
 */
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
        // FlowRow instead of LazyRow: a LazyRow scrolls sideways and never
        // wraps, so chips disappear off the screen. FlowRow starts a new line
        // as soon as the next chip doesn't fit. It isn't lazy, which is fine
        // for a handful of favorites.
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            favorites.forEach { station ->
                // key() takes over the role of the LazyRow key: Compose
                // recognizes a chip by its id when one before it is removed.
                key(station.id) {
                    AssistChip(
                        onClick = { onFavoriteClick(station) },
                        label = { Text(station.name) },
                    )
                }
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
                Station("8500010", "Basel SBB"),
                Station("8505000", "Luzern"),
                Station("8501008", "Genève"),
            ),
            onFavoriteClick = {},
        )
    }
}
