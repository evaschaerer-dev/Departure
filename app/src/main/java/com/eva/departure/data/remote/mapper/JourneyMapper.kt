package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.JourneyDto
import com.eva.departure.data.remote.dto.StopDto
import com.eva.departure.domain.Journey
import com.eva.departure.domain.JourneyStop
import java.time.Instant

/**
 * Builds the trip with all its stops from a board entry.
 *
 * Line, destination and mode of transport come from [toDeparture], so that
 * board and detail show the same line. `null` if the entry would already be
 * dropped there.
 */
fun JourneyDto.toJourney(): Journey? {
    val departure = toDeparture() ?: return null
    return Journey(
        line = departure.line,
        destination = departure.destination,
        mode = departure.mode,
        stops = passList.mapNotNull { it.toJourneyStop() },
    )
}

/**
 * Stops without a station or without any time are dropped: they could
 * neither be named nor placed.
 */
private fun StopDto.toJourneyStop(): JourneyStop? {
    val station = station?.toStation() ?: return null
    if (arrivalTimestamp == null && departureTimestamp == null) return null
    return JourneyStop(
        station = station,
        arrival = arrivalTimestamp?.let(Instant::ofEpochSecond),
        departure = departureTimestamp?.let(Instant::ofEpochSecond),
        delayMinutes = delay ?: 0,
        platform = platform?.takeIf { it.isNotBlank() },
    )
}
