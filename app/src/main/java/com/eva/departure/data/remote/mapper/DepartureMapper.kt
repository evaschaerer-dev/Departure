package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.JourneyDto
import com.eva.departure.data.remote.dto.StationDto
import com.eva.departure.data.remote.dto.StationboardResponseDto
import com.eva.departure.domain.Departure
import com.eva.departure.domain.Station
import com.eva.departure.domain.TransportMode
import java.time.Instant

/**
 * Translates the API response into domain models.
 *
 * Incomplete entries are dropped instead of being filled with placeholders:
 * the board cannot sensibly show a departure without a time or destination.
 */
fun StationboardResponseDto.toDepartures(): List<Departure> =
    stationboard.mapNotNull { it.toDeparture() }

/**
 * The stop the API resolved the input to. Checked against the real API:
 * "bern" → 8507000 "Bern", "zurich" → 8503000 "Zürich HB".
 * `null` without id or name – then the stop counts as not found.
 */
fun StationDto.toStation(): Station? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return Station(id = id, name = name)
}

/** Returns `null` if a required field is missing. */
fun JourneyDto.toDeparture(): Departure? {
    val stop = stop ?: return null
    val timestamp = stop.departureTimestamp ?: return null
    val destination = to?.takeIf { it.isNotBlank() } ?: return null

    // Trains without a line number (EC, ICE, some IC) carry their trip number
    // in `number` instead, identical to `name`: "EC" + "000066". That isn't a
    // line, so only the category is shown. Checked against the real API.
    val lineNumber = number?.takeIf { it != name }

    // "S" + "4" -> "S 4"; if one of the two is missing, the other one remains.
    val line = listOfNotNull(category, lineNumber)
        .joinToString(separator = " ")
        .ifBlank { return null }

    return Departure(
        // If the trip number is missing, line + time remain as a stable key.
        id = name?.takeIf { it.isNotBlank() } ?: "$line@$timestamp",
        line = line,
        destination = destination,
        scheduledDeparture = Instant.ofEpochSecond(timestamp),
        delayMinutes = stop.delay ?: 0,
        platform = stop.platform?.takeIf { it.isNotBlank() },
        mode = transportModeOf(category),
    )
}

/** Categories from real responses, see [TransportMode]. */
internal fun transportModeOf(category: String?): TransportMode = when (category) {
    "B" -> TransportMode.Bus
    "T" -> TransportMode.Tram
    "BAT" -> TransportMode.Ship
    else -> TransportMode.Train
}
