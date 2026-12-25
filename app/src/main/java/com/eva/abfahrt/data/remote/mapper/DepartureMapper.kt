package com.eva.abfahrt.data.remote.mapper

import com.eva.abfahrt.data.remote.dto.JourneyDto
import com.eva.abfahrt.data.remote.dto.StationboardResponseDto
import com.eva.abfahrt.domain.Departure
import java.time.Instant

/**
 * Übersetzt die API-Antwort in Domain-Modelle.
 *
 * Unvollständige Einträge werden verworfen statt mit Platzhaltern aufgefüllt:
 * eine Abfahrt ohne Zeitpunkt oder Ziel kann die Tafel nicht sinnvoll anzeigen.
 */
fun StationboardResponseDto.toDepartures(): List<Departure> =
    stationboard.mapNotNull { it.toDeparture() }

/** Gibt `null` zurück, wenn ein Pflichtfeld fehlt. */
fun JourneyDto.toDeparture(): Departure? {
    val stop = stop ?: return null
    val timestamp = stop.departureTimestamp ?: return null
    val destination = to?.takeIf { it.isNotBlank() } ?: return null

    // "S" + "4" -> "S 4"; fehlt eines der beiden, bleibt das andere stehen.
    val line = listOfNotNull(category, number)
        .joinToString(separator = " ")
        .ifBlank { return null }

    return Departure(
        // Fällt die Fahrtnummer aus, bleibt Linie + Zeit als stabiler Key übrig.
        id = name?.takeIf { it.isNotBlank() } ?: "$line@$timestamp",
        line = line,
        destination = destination,
        scheduledDeparture = Instant.ofEpochSecond(timestamp),
        delayMinutes = stop.delay ?: 0,
        platform = stop.platform?.takeIf { it.isNotBlank() },
    )
}
