package com.eva.abfahrt.ui.departures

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
import com.eva.abfahrt.R
import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.Departure
import com.eva.abfahrt.domain.TransportMode
import com.eva.abfahrt.ui.theme.AbfahrtTheme
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Zustandsbehaftete Hülle. Hält selbst keinen Zustand mehr – alles kommt aus
 * dem ViewModel. Einzige Ausnahme ist der Berechtigungs-Launcher, denn
 * Berechtigungen sind an die Activity gebunden und gehören nicht ins ViewModel.
 */
@Composable
fun DeparturesScreen(
    /**
     * Abfahrt angetippt. Meldet die Haltestellen-id mit, denn das Detail lädt
     * die Fahrt über die Tafel dieser Haltestelle neu. Der Screen kennt keine
     * Navigation – was daraufhin passiert, entscheidet AppNavigation.
     */
    onDepartureClick: (stationId: String, departure: Departure) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeparturesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Der Block läuft bei ON_START, onStopOrDispose bei ON_STOP oder wenn das
    // Composable verschwindet. Anders als LaunchedEffect hört das auf den
    // Lifecycle: App im Hintergrund oder Bildschirm aus = keine Anfragen.
    LifecycleStartEffect(viewModel) {
        viewModel.startAutoRefresh()
        onStopOrDispose { viewModel.stopAutoRefresh() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        // Seit Android 12 kann der Nutzer nur "ungefähr" erlauben. Für die
        // nächste Haltestelle reicht uns auch das, also genügt eine der beiden.
        if (granted.values.any { it }) {
            viewModel.useCurrentLocation()
        }
    }

    Column(modifier = modifier) {
        DeparturesHeader()

        StationSearchField(
            query = uiState.query,
            onQueryChange = viewModel::onQueryChange,
            onSearch = viewModel::onSearch,
            onUseLocation = {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
            suggestions = uiState.suggestions,
            onSuggestionClick = viewModel::onSuggestionClick,
            onDismissSuggestions = viewModel::dismissSuggestions,
            isLocating = uiState.isLocating,
        )

        uiState.locationProblem?.let { problem ->
            LocationProblemBanner(problem = problem)
        }

        FavoritesRow(
            favorites = uiState.favorites,
            onFavoriteClick = viewModel::onFavoriteClick,
        )

        // Nur mit aufgelöster Haltestelle: während des Ladens oder bei einem
        // Fehler gäbe es nichts, was man als Favorit speichern könnte.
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
                // Eine Tafel gibt es nur mit aufgelöster Haltestelle; ohne
                // sie liesse sich die Fahrt nicht nachladen.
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
    // Das when liefert die Resource-ID, nicht den fertigen Text. Als Zuweisung
    // geschrieben prüft der Compiler auf Vollständigkeit.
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
 * Hinweis "Offline – Stand 08:15", wenn die Tafel aus dem Cache stammt.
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
        // Nicht `error` wie beim Standort-Hinweis: Offline ist kein Fehler,
        // die Tafel ist ja da – nur nicht ganz frisch.
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/**
 * Zustandslos: bekommt alles als Parameter, meldet Ereignisse als Lambda zurück.
 * Dadurch in Previews und Tests ohne ViewModel verwendbar.
 *
 * Pull-to-Refresh nur bei einer Tafel: Bei Loading läuft der Spinner schon,
 * und der Fehler hat seinen eigenen Wiederholen-Button.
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

        // Hinweis auch bei leerer Liste: Dann erklärt er, warum nichts da ist
        // (alles im Cache ist inzwischen abgefahren).
        is DeparturesUiState.Content.Success -> PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize(),
        ) {
            // Innen `Modifier`, nicht `modifier`: Der Parameter von aussen gilt
            // schon für die PullToRefreshBox, sonst wirkte z. B. ein Padding doppelt.
            Column(modifier = Modifier.fillMaxSize()) {
                content.cachedAt?.let { OfflineBanner(it) }

                // Auch die leere Tafel ist eine LazyColumn: Die Ziehgeste kommt
                // nur bei scrollbarem Inhalt an, und gerade bei einer leeren
                // Offline-Tafel will man neu laden. verticalScroll an einer Box
                // ginge auch, gibt ihr aber unendliche Höhe – der Text stünde
                // dann oben statt in der Mitte.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // contentPadding statt padding am Modifier: Der Abstand liegt
                    // innen, beim Scrollen laufen die Karten bis an den Rand,
                    // und die letzte Karte endet nicht an der Bildschirmkante.
                    // Bei leerer Tafel ohne Abstand, sonst wäre das Element mit
                    // fillParentMaxSize höher als der Platz und liesse sich ein
                    // Stück scrollen.
                    contentPadding = if (content.departures.isEmpty()) {
                        PaddingValues()
                    } else {
                        PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    },
                    // Abstand zwischen den Karten; kein Spacer pro Element nötig.
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (content.departures.isEmpty()) {
                        item(key = "empty") {
                            Box(Modifier.fillParentMaxSize(), Alignment.Center) {
                                Text(stringResource(R.string.departures_empty))
                            }
                        }
                    } else {
                        // key sorgt dafür, dass Compose Zeilen wiedererkennt,
                        // wenn oben eine Abfahrt wegfällt.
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

    // Bei NotFound wäre ein Wiederholen-Button sinnlos: Derselbe Name liefert
    // wieder dasselbe Ergebnis. Hier hilft nur eine andere Eingabe.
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
 * Eine Abfahrt als Karte. Die Karte hebt sich farblich vom Hintergrund ab
 * (`surfaceContainerHighest`), so sind die Einträge ohne Trennlinien
 * unterscheidbar.
 */
@Composable
fun DepartureRow(
    departure: Departure,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // modifier an die Karte, das Padding an die Row darin: Sonst läge der
    // Abstand ausserhalb der Karte, und der Inhalt klebte am Kartenrand.
    // Card mit onClick statt Modifier.clickable: Dann stimmen Ripple, Form
    // und die Rolle "Button" für TalkBack von selbst.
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
                // Nur anzeigen, wenn die API eine Abfahrtsstelle liefert.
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

/** Zug am Gleis, Bus und Tram an der Kante, Schiff am Steg. */
@StringRes
internal fun platformLabelRes(mode: TransportMode): Int = when (mode) {
    TransportMode.Train -> R.string.platform_train
    TransportMode.Bus, TransportMode.Tram -> R.string.platform_bus_tram
    TransportMode.Ship -> R.string.platform_ship
}

/**
 * Einmal gebaut und wiederverwendet - ein Formatter ist teuer zu erzeugen.
 * `withZone` ist nötig, weil ein Instant keine Zeitzone hat: ohne das wirft
 * `format` eine UnsupportedTemporalTypeException.
 *
 * Bewusst fest auf HH:mm und nicht ofLocalizedTime: Schweizer Fahrpläne sind
 * in allen drei Sprachregionen 24-Stunden-Zeiten.
 */
internal val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

// --- Previews -----------------------------------------------------------
// Previews laufen ohne App und ohne Koin, deshalb immer die zustandslosen
// Composables mit erfundenen Daten aufrufen, nie DeparturesScreen.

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
    AbfahrtTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Success(sampleDepartures),
            onRetry = {},
            isRefreshing = false,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}

/** Tafel bleibt stehen, darüber dreht der Indikator. */
@Preview(showBackground = true)
@Composable
private fun DeparturesContentRefreshingPreview() {
    AbfahrtTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Success(sampleDepartures),
            onRetry = {},
            isRefreshing = true,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}

/** Offline-Hinweis über der Tafel aus dem Cache. */
@Preview(showBackground = true)
@Composable
private fun DeparturesContentOfflinePreview() {
    AbfahrtTheme {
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

/** Offline und alles im Cache schon abgefahren. */
@Preview(showBackground = true)
@Composable
private fun DeparturesContentOfflineEmptyPreview() {
    AbfahrtTheme {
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
    AbfahrtTheme {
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
    AbfahrtTheme {
        DeparturesContent(
            content = DeparturesUiState.Content.Error(DataError.NotFound),
            onRetry = {},
            isRefreshing = false,
            onRefresh = {},
            onDepartureClick = {},
        )
    }
}
