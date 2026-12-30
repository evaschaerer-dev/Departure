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

/** Stateful wrapper: collects the state, passes events on. */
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

/** Stateless and previewable. */
@Composable
fun JourneyContent(
    state: JourneyUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        JourneyHeader(
            // Safe cast: `as?` yields the Success or null. While loading and
            // on errors there is no trip yet → null.
            journey = (state as? JourneyUiState.Success)?.journey,
            onBack = onBack,
        )

        when (state) {
            JourneyUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator()
            }

            is JourneyUiState.Success -> LazyColumn {
                val stops = state.journey.stops
                // itemsIndexed instead of items: the line needs the position,
                // because it only starts at the first stop and ends at the last.
                itemsIndexed(
                    items = stops,
                    // The id alone isn't enough: a circular line stops twice at
                    // the same stop, and duplicate keys crash the app.
                    key = { _, stop -> "${stop.station.id}@${stop.departure ?: stop.arrival}" },
                ) { index, stop ->
                    JourneyStopRow(
                        stop = stop,
                        // The trip knows the mode of transport, not the single stop.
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
 * Header with back arrow, line and destination. Stands out from the rest
 * through its own surface and the colored line badge. Without [journey]
 * (loading, error) only the arrow is shown – going back must always work.
 */
@Composable
private fun JourneyHeader(
    journey: Journey?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Surface instead of a Row with background: it also sets the matching
    // content color (onSurface …) for the icon and text inside.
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
                    // Without a description TalkBack only reads "Button".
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

/** Line number like on the platform display: colored box, bold text. */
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
        // Light colors (bus yellow) need dark text, dark ones light text.
        // luminance() is the perceived brightness from 0 (black) to 1.
        color = if (color.luminance() > 0.4f) Color.Black else Color.White,
        modifier = modifier
            .background(color = color, shape = RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * One stop: time and delay on the left, then line with dot, stop name,
 * platform on the right.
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
            // Without this, fillMaxHeight() in StopMarker wouldn't know how
            // tall "full" is: the row takes the height of its tallest child.
            .height(IntrinsicSize.Min)
            // No vertical padding here, otherwise the line would have a gap
            // between two rows. It sits on the time column below.
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Fixed width so the stop names line up below each other.
        Column(
            modifier = Modifier
                .width(56.dp)
                .padding(vertical = 8.dp),
        ) {
            // The first stop only has departure, the last only arrival.
            // The mapper drops stops without any time, so ?.let here can at
            // worst show nothing, but never crash.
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

        // The API usually provides the platform only for the first stop.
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
 * Vertical line with a dot in the middle. Stacked on top of each other, the
 * markers form a continuous line through all stops.
 *
 * At the first stop the line only starts at the dot, at the last it ends
 * there – otherwise it would stick out into nothing at the top and bottom.
 * Start and destination are filled dots, intermediate stops rings, like on
 * a network map.
 */
@Composable
private fun StopMarker(
    isFirst: Boolean,
    isLast: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    // Read the color here: MaterialTheme is only available in composables,
    // the drawBehind block runs later during drawing.
    val background = MaterialTheme.colorScheme.background
    val isEndpoint = isFirst || isLast

    Box(
        modifier = modifier
            .width(24.dp)
            .fillMaxHeight()
            // drawBehind draws directly onto the Box's area. `size` and
            // `center` are its dimensions in pixels, `dp.toPx()` converts.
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
                // The line first: whatever is drawn later lies on top.
                if (isEndpoint) {
                    drawCircle(color = color, radius = 6.dp.toPx(), center = center)
                } else {
                    // Ring: first fill with the background color so the line
                    // doesn't show through the ring, then draw only the
                    // outline (Stroke instead of the default fill).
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

/** Line color per mode of transport, values in ui/theme/Color.kt. */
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

    // With NotFound the trip is no longer on the board (past or cancelled) –
    // asking again yields the same. Going back works via the arrow.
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

/** Real trip, shortened: IC 1 Bern → St. Gallen on 26 Dec 2026. */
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

/** The same trip as a bus, to compare the line color. */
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
