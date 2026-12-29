package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.JourneyDto
import com.eva.departure.data.remote.dto.StationDto
import com.eva.departure.data.remote.dto.StationboardResponseDto
import com.eva.departure.domain.Departure
import com.eva.departure.domain.Station
import com.eva.departure.domain.TransportMode
import java.time.Instant

/**
 * Übersetzt die API-Antwort in Domain-Modelle.
 *
 * Unvollständige Einträge werden verworfen statt mit Platzhaltern aufgefüllt:
 * eine Abfahrt ohne Zeitpunkt oder Ziel kann die Tafel nicht sinnvoll anzeigen.
 */
fun StationboardResponseDto.toDepartures(): List<Departure> =
    stationboard.mapNotNull { it.toDeparture() }

/**
 * Die Haltestelle, zu der die API die Eingabe aufgelöst hat. Geprüft gegen
 * die echte API: "bern" → 8507000 "Bern", "zurich" → 8503000 "Zürich HB".
 * Ohne id oder Name `null` – dann gilt die Haltestelle als nicht gefunden.
 */
fun StationDto.toStation(): Station? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return Station(id = id, name = name)
}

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
        mode = transportModeOf(category),
    )
}

/** Kategorien aus echten Antworten, siehe [TransportMode]. */
internal fun transportModeOf(category: String?): TransportMode = when (category) {
    "B" -> TransportMode.Bus
    "T" -> TransportMode.Tram
    "BAT" -> TransportMode.Ship
    else -> TransportMode.Train
}
