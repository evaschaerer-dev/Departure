package com.eva.departure.ui.journey

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eva.departure.R
import com.eva.departure.domain.DataError
import com.eva.departure.domain.Journey
import com.eva.departure.domain.JourneyStop
import com.eva.departure.domain.Station
import com.eva.departure.domain.TransportMode
import com.eva.departure.ui.departures.platformLabelRes
import com.eva.departure.ui.departures.timeFormatter
import com.eva.departure.ui.theme.DepartureTheme
import com.eva.departure.ui.theme.BusLine
import com.eva.departure.ui.theme.ShipLine
import com.eva.departure.ui.theme.TrainLine
import com.eva.departure.ui.theme.TramLine
import java.time.Instant

/** Zustandsbehaftete Hülle: holt den Zustand, reicht Ereignisse weiter. */
@Composable
fun JourneyScreen(
    viewModel: JourneyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    JourneyContent(
        state = uiState,
        onBack = onBack,
        onRetry = viewModel::onRetry,
        modifier = modifier,
    )
}

/** Zustandslos und previewbar. */
@Composable
fun JourneyContent(
    state: JourneyUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        JourneyHeader(
            // Smart Cast: Nach dem `is` weiss Kotlin, dass state ein Success
            // ist. Während Laden und Fehler gibt es noch keine Fahrt → null.
            journey = (state as? JourneyUiState.Success)?.journey,
            onBack = onBack,
        )

        when (state) {
            JourneyUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator()
            }

            is JourneyUiState.Success -> LazyColumn {
                val stops = state.journey.stops
                // itemsIndexed statt items: Die Linie braucht die Position,
                // weil sie am ersten Halt erst beginnt und am letzten endet.
                itemsIndexed(
                    items = stops,
                    // Nur die id reicht nicht: Eine Ringlinie hält zweimal an
                    // derselben Haltestelle, doppelte Keys lassen die App abstürzen.
                    key = { _, stop -> "${stop.station.id}@${stop.departure ?: stop.arrival}" },
                ) { index, stop ->
                    JourneyStopRow(
                        stop = stop,
                        // Das Verkehrsmittel kennt die Fahrt, nicht der einzelne Halt.
                        mode = state.journey.mode,
                        isFirst = index == 0,
                        isLast = index == stops.lastIndex,
                    )
                }
            }

            is JourneyUiState.Error -> JourneyError(error = state.error, onRetry = onRetry)
        }
    }
}

/**
 * Kopf mit Zurück-Pfeil, Linie und Ziel. Hebt sich durch eine eigene Fläche
 * und das farbige Linien-Badge vom Rest ab. Ohne [journey] (Laden, Fehler)
 * steht nur der Pfeil da – zurück muss man immer können.
 */
@Composable
private fun JourneyHeader(
    journey: Journey?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Surface statt Row mit background: Sie setzt auch die passende
    // Inhaltsfarbe (onSurface …) für Icon und Text darin.
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    // Ohne Beschreibung liest TalkBack nur "Schaltfläche".
                    contentDescription = stringResource(R.string.navigate_back),
                )
            }
            if (journey != null) {
                LineBadge(line = journey.line, color = lineColor(journey.mode))
                Text(
                    text = journey.destination,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

/** Liniennummer wie auf dem Perronanzeiger: farbiges Kästchen, fette Schrift. */
@Composable
private fun LineBadge(
    line: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = line,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        // Helle Farben (Bus-Gelb) brauchen dunkle Schrift, dunkle helle.
        // luminance() ist die wahrgenommene Helligkeit von 0 (schwarz) bis 1.
        color = if (color.luminance() > 0.4f) Color.Black else Color.White,
        modifier = modifier
            .background(color = color, shape = RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * Ein Halt: Zeit und Verspätung links, dann Linie mit Punkt, Haltestelle,
 * Gleis rechts.
 */
@Composable
private fun JourneyStopRow(
    stop: JourneyStop,
    mode: TransportMode,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Ohne das wüsste fillMaxHeight() im StopMarker nicht, wie hoch
            // "voll" ist: Die Zeile nimmt die Höhe ihres höchsten Kindes an.
            .height(IntrinsicSize.Min)
            // Kein vertikales Padding hier, sonst hätte die Linie zwischen
            // zwei Zeilen eine Lücke. Es sitzt unten an der Zeit-Spalte.
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Feste Breite, damit die Haltestellennamen untereinander bündig sind.
        Column(
            modifier = Modifier
                .width(56.dp)
                .padding(vertical = 8.dp),
        ) {
            // Am ersten Halt gibt es nur departure, am letzten nur arrival.
            // Der Mapper verwirft Halte ganz ohne Zeit, darum kann ?.let hier
            // höchstens nichts anzeigen, aber nie abstürzen.
            (stop.departure ?: stop.arrival)?.let { time ->
                Text(
                    text = timeFormatter.format(time),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (stop.delayMinutes > 0) {
                Text(
                    text = "+${stop.delayMinutes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        StopMarker(isFirst = isFirst, isLast = isLast, color = lineColor(mode))

        Text(
            text = stop.station.name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        )

        // Die API liefert das Gleis meist nur für den ersten Halt.
        stop.platform?.let { platform ->
            Text(
                text = stringResource(platformLabelRes(mode), platform),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Senkrechte Linie mit einem Punkt in der Mitte. Untereinander gesetzt ergeben
 * die Marker eine durchgehende Linie durch alle Halte.
 *
 * Am ersten Halt beginnt die Linie erst beim Punkt, am letzten endet sie dort –
 * sonst ragte sie oben und unten ins Leere. Start und Ziel sind volle Punkte,
 * Zwischenhalte Ringe, wie auf einem Liniennetzplan.
 */
@Composable
private fun StopMarker(
    isFirst: Boolean,
    isLast: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    // Farbe hier lesen: MaterialTheme ist nur in Composables verfügbar, der
    // drawBehind-Block läuft später beim Zeichnen.
    val background = MaterialTheme.colorScheme.background
    val isEndpoint = isFirst || isLast

    Box(
        modifier = modifier
            .width(24.dp)
            .fillMaxHeight()
            // drawBehind zeichnet direkt auf die Fläche der Box. `size` und
            // `center` sind ihre Masse in Pixeln, `dp.toPx()` rechnet um.
            .drawBehind {
                val x = center.x
                val top = if (isFirst) center.y else 0f
                val bottom = if (isLast) center.y else size.height
                drawLine(
                    color = color,
                    start = Offset(x, top),
                    end = Offset(x, bottom),
                    strokeWidth = 2.dp.toPx(),
                )
                // Die Linie zuerst: Was später gezeichnet wird, liegt oben.
                if (isEndpoint) {
                    drawCircle(color = color, radius = 6.dp.toPx(), center = center)
                } else {
                    // Ring: erst mit der Hintergrundfarbe füllen, damit die
                    // Linie nicht durch den Ring hindurch zu sehen ist, dann
                    // nur den Rand zeichnen (Stroke statt der Standard-Füllung).
                    val radius = 5.dp.toPx()
                    drawCircle(color = background, radius = radius, center = center)
                    drawCircle(
                        color = color,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            },
    )
}

/** Linienfarbe je Verkehrsmittel, Werte in ui/theme/Color.kt. */
private fun lineColor(mode: TransportMode): Color = when (mode) {
    TransportMode.Train -> TrainLine
    TransportMode.Bus -> BusLine
    TransportMode.Tram -> TramLine
    TransportMode.Ship -> ShipLine
}

@Composable
private fun JourneyError(
    error: DataError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    @StringRes val messageRes = when (error) {
        DataError.Network -> R.string.error_network
        DataError.NotFound -> R.string.journey_not_found
        DataError.Unknown -> R.string.error_unknown
    }

    // Bei NotFound steht die Fahrt nicht mehr auf der Tafel (vorbei oder
    // ausgefallen) – erneut fragen liefert dasselbe. Zurück geht es über den Pfeil.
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

// --- Previews -----------------------------------------------------------

/** Echte Fahrt, gekürzt: IC 1 Bern → St. Gallen am 26.12.2026. */
private val sampleJourney = Journey(
    line = "IC 1",
    destination = "St. Gallen",
    mode = TransportMode.Train,
    stops = listOf(
        JourneyStop(
            station = Station("8507000", "Bern"),
            arrival = null,
            departure = Instant.ofEpochSecond(1798317060),
            delayMinutes = 1,
            platform = "8",
        ),
        JourneyStop(
            station = Station("8503000", "Zürich HB"),
            arrival = Instant.ofEpochSecond(1798320480),
            departure = Instant.ofEpochSecond(1798321020),
        ),
        JourneyStop(
            station = Station("8506302", "St. Gallen"),
            arrival = Instant.ofEpochSecond(1798325520),
            departure = null,
        ),
    ),
)

@Preview(showBackground = true)
@Composable
private fun JourneyContentSuccessPreview() {
    DepartureTheme {
        JourneyContent(
            state = JourneyUiState.Success(sampleJourney),
            onBack = {},
            onRetry = {},
        )
    }
}

/** Dieselbe Fahrt als Bus, um die Linienfarbe zu vergleichen. */
@Preview(showBackground = true)
@Composable
private fun JourneyContentBusPreview() {
    DepartureTheme {
        JourneyContent(
            state = JourneyUiState.Success(
                sampleJourney.copy(line = "B 10", mode = TransportMode.Bus),
            ),
            onBack = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun JourneyContentNotFoundPreview() {
    DepartureTheme {
        JourneyContent(
            state = JourneyUiState.Error(DataError.NotFound),
            onBack = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun JourneyContentNetworkErrorPreview() {
    DepartureTheme {
        JourneyContent(
            state = JourneyUiState.Error(DataError.Network),
            onBack = {},
            onRetry = {},
        )
    }
}
