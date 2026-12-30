package com.eva.departure.ui.departures

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eva.departure.R
import com.eva.departure.domain.DataError
import com.eva.departure.domain.Departure
import com.eva.departure.domain.TransportMode
import com.eva.departure.ui.theme.DepartureTheme
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Stateful wrapper. It holds no state of its own any more – everything comes
 * from the ViewModel. The only exception is the permission launcher, because
 * permissions are bound to the Activity and don't belong in the ViewModel.
 */
@Composable
fun DeparturesScreen(
    /**
     * Departure tapped. Also reports the stop id, because the detail reloads
     * the trip via this stop's board. The screen knows nothing about
     * navigation – what happens next is decided by AppNavigation.
     */
    onDepartureClick: (stationId: String, departure: Departure) -> Unit,
    /** Search bar tapped. The choice comes back via StationSelection. */
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeparturesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // The block runs on ON_START, onStopOrDispose on ON_STOP or when the
    // composable leaves. Unlike LaunchedEffect this follows the lifecycle:
    // app in the background or screen off = no requests.
    LifecycleStartEffect(viewModel) {
        viewModel.startAutoRefresh()
        onStopOrDispose { viewModel.stopAutoRefresh() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        // Since Android 12 the user can allow "approximate" only. That is
        // good enough for the nearest stop, so either of the two will do.
        if (granted.values.any { it }) {
            viewModel.useCurrentLocation()
        }
    }

    Column(modifier = modifier) {
        DeparturesHeader()

        StationSearchBar(
            station = uiState.station,
            onClick = onSearchClick,
        )

        UseLocationButton(
            isLocating = uiState.isLocating,
            onClick = {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
        )

        uiState.locationProblem?.let { problem ->
            LocationProblemBanner(problem = problem)
        }

        FavoritesRow(
            favorites = uiState.favorites,
            onFavoriteClick = viewModel::onFavoriteClick,
        )

        // Only with a resolved stop: while loading or after an error there
        // would be nothing to save as a favorite.
        uiState.currentStation?.let { station ->
            CurrentStationRow(
                station = station,
                isFavorite = uiState.isFavorite,
                onToggleFavorite = viewModel::onToggleFavorite,
            )
        }

        DeparturesContent(
            content = uiState.content,
            onRetry = viewModel::onRetry,
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::onRefresh,
            onDepartureClick = { departure ->
                // A board only exists with a resolved stop; without it the
                // trip could not be reloaded.
                uiState.currentStation?.let { station ->
                    onDepartureClick(station.id, departure)
                }
            },
        )
    }
}

@Composable
private fun LocationProblemBanner(
    problem: LocationProblem,
    modifier: Modifier = Modifier,
) {
    // The when returns the resource ID, not the finished text. Written as an
    // assignment, the compiler checks it for exhaustiveness.
    @StringRes val messageRes = when (problem) {
        LocationProblem.PermissionDenied -> R.string.location_permission_denied
        LocationProblem.NoLocation -> R.string.location_unavailable
        is LocationProblem.NoStationFound -> R.string.location_no_station_nearby
    }

    Text(
        text = stringResource(messageRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/**
 * Hint "Offline – as of 08:15" when the board comes from the cache.
 */
@Composable
private fun OfflineBanner(
    cachedAt: Instant,
    modifier: Modifier = Modifier,
) {
    val time = timeFormatter.format(cachedAt)
    Text(
        text = stringResource(R.string.offline_since, time),
        style = MaterialTheme.typography.bodyMedium,
        // Not `error` like the location hint: offline is not an error, the
        // board is there – just not quite fresh.
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/**
 * Stateless: gets everything as parameters, reports events back as lambdas.
 * That makes it usable in previews and tests without a ViewModel.
 *
 * Pull-to-refresh only with a board: during Loading the spinner is already
 * running, and the error has its own retry button.
 */
@Composable
fun DeparturesContent(
    content: DeparturesUiState.Content,
    onRetry: () -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onDepartureClick: (Departure) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (content) {
        DeparturesUiState.Content.Loading -> Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        // The hint also shows with an empty list: then it explains why
        // nothing is there (everything in the cache has departed by now).
        is DeparturesUiState.Content.Success -> PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize(),
        ) {
            // `Modifier` inside, not `modifier`: the parameter from outside
            // already applies to the PullToRefreshBox, otherwise e.g. a padding
            // would take effect twice.
            Column(modifier = Modifier.fillMaxSize()) {
                content.cachedAt?.let { OfflineBanner(it) }

                // The empty board is a LazyColumn too: the pull gesture only
                // arrives with scrollable content, and an empty offline board
                // is exactly when you want to reload. verticalScroll on a Box
                // would work as well, but gives it infinite height – the text
                // would then sit at the top instead of the middle.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // contentPadding instead of padding on the modifier: the
                    // spacing is inside, cards scroll up to the edge, and the
                    // last card doesn't end at the screen edge.
                    // No padding for an empty board, otherwise the item with
                    // fillParentMaxSize would be taller than the available
                    // space and could be scrolled a little.
                    contentPadding = if (content.departures.isEmpty()) {
                        PaddingValues()
                    } else {
                        PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    },
                    // Spacing between the cards; no Spacer per item needed.
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (content.departures.isEmpty()) {
                        item(key = "empty") {
                            Box(Modifier.fillParentMaxSize(), Alignment.Center) {
                                Text(stringResource(R.string.departures_empty))
                            }
                        }
                    } else {
                        // key lets Compose recognize rows when a departure
                        // drops off at the top.
                        items(items = content.departures, key = { it.id }) { departure ->
                            DepartureRow(
                                departure = departure,
                                onClick = { onDepartureClick(departure) },
                            )
                        }
                    }
                }
            }
        }

        is DeparturesUiState.Content.Error -> DeparturesError(
            error = content.error,
            onRetry = onRetry,
            modifier = modifier,
        )
    }
}

@Composable
private fun DeparturesError(
    error: DataError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    @StringRes val messageRes = when (error) {
        DataError.Network -> R.string.error_network
        DataError.NotFound -> R.string.error_not_found
        DataError.Unknown -> R.string.error_unknown
    }

    // For NotFound a retry button would be pointless: the same name yields
    // the same result again. Only a different input helps here.
    val canRetry = error != DataError.NotFound

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        if (canRetry) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

/**
 * One departure as a card. The card stands out from the background in color
 * (`surfaceContainerHighest`), so the entries are distinguishable without
 * dividers.
 */
@Composable
fun DepartureRow(
    departure: Departure,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // modifier on the card, padding on the Row inside: otherwise the spacing
    // would be outside the card and the content would stick to its edge.
    // Card with onClick instead of Modifier.clickable: then ripple, shape and
    // the "Button" role for TalkBack are right automatically.
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = departure.line,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.width(64.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = departure.destination,
                    style = MaterialTheme.typography.bodyLarge,
                )
                // Only shown when the API provides a departure point.
                departure.platform?.let { platform ->
                    Text(
                        text = stringResource(platformLabelRes(departure.mode), platform),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = timeFormatter.format(departure.scheduledDeparture),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (departure.isDelayed) {
                    Text(
                        text = "+${departure.delayMinutes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/** Train at a platform, bus and tram at a bay, ship at a pier. */
@StringRes
internal fun platformLabelRes(mode: TransportMode): Int = when (mode) {
    TransportMode.Train -> R.string.platform_train
    TransportMode.Bus, TransportMode.Tram -> R.string.platform_bus_tram
    TransportMode.Ship -> R.string.platform_ship
}

/**
 * Built once and reused - a formatter is expensive to create.
 * `withZone` is required because an Instant has no time zone: without it,
 * `format` throws an UnsupportedTemporalTypeException.
 *
 * Deliberately fixed to HH:mm and not ofLocalizedTime: Swiss timetables use
 * 24-hour times in all three language regions.
 */
internal val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

// --- Previews -----------------------------------------------------------
// Previews run without the app and without Koin, so always call the
// stateless composables with made-up data, never DeparturesScreen.

private val sampleDepartures = listOf(
    Departure(
        id = "1",
        line = "S 4",
        destination = "Thun",
        scheduledDeparture = Instant.ofEpochSecond(1797694920),
        delayMinutes = 3,
        platform = "5E-H",
    ),
    Departure(
        id = "2",
        line = "IC 8",
        destination = "Brig",
        scheduledDeparture = Instant.ofEpochSecond(1797695400),
        platform = "7",
    ),
    Departure(
        id = "3",
        line = "B 20",
        destination = "Bern, Länggasse",
        scheduledDeparture = Instant.ofEpochSecond(1797695700),
        platform = "F",
        mode = TransportMode.Bus,
    ),
)

@Preview(showBackground = true)
@Composable
private fun DeparturesContentSuccessPreview() {
    DepartureTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Success(sampleDepartures),
            onRetry = {},
            isRefreshing = false,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}

/** Board stays in place, the indicator spins on top. */
@Preview(showBackground = true)
@Composable
private fun DeparturesContentRefreshingPreview() {
    DepartureTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Success(sampleDepartures),
            onRetry = {},
            isRefreshing = true,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}

/** Offline hint above the board from the cache. */
@Preview(showBackground = true)
@Composable
private fun DeparturesContentOfflinePreview() {
    DepartureTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Success(
                departures = sampleDepartures,
                cachedAt = Instant.ofEpochSecond(1797693300),
            ),
            onRetry = {},
            isRefreshing = false,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}

/** Offline and everything in the cache has already departed. */
@Preview(showBackground = true)
@Composable
private fun DeparturesContentOfflineEmptyPreview() {
    DepartureTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Success(
                departures = emptyList(),
                cachedAt = Instant.ofEpochSecond(1797693300),
            ),
            onRetry = {},
            isRefreshing = false,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeparturesContentNetworkErrorPreview() {
    DepartureTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Error(DataError.Network),
            onRetry = {},
            isRefreshing = false,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeparturesContentNotFoundPreview() {
    DepartureTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Error(DataError.NotFound),
            onRetry = {},
            isRefreshing = false,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}
