package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.JourneyDto
import com.eva.departure.data.remote.dto.StopDto
import com.eva.departure.domain.Journey
import com.eva.departure.domain.JourneyStop
import java.time.Instant

/**
 * Baut aus einem Tafel-Eintrag die Fahrt mit allen Halten.
 *
 * Linie, Ziel und Verkehrsmittel kommen aus [toDeparture], damit Tafel und
 * Detail dieselbe Linie zeigen. `null`, wenn der Eintrag schon dort verworfen
 * würde.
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
 * Halte ohne Haltestelle oder ganz ohne Zeit werden verworfen: Sie liessen
 * sich weder benennen noch einordnen.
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
