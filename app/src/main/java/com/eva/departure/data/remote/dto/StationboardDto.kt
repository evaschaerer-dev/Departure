package com.eva.departure.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Antwort von GET /v1/stationboard.
 *
 * Alle Felder sind nullable mit Default, weil die API bei vielen Verbindungen
 * `null` liefert (z. B. kein Gleis bei Zwischenhalten). Nicht aufgeführte
 * Felder der API – capacity1st/2nd, score, distance – werden bewusst
 * weggelassen; das `Json`-Setup ignoriert unbekannte Keys.
 */
@Serializable
data class StationboardResponseDto(
    val station: StationDto? = null,
    val stationboard: List<JourneyDto> = emptyList(),
)

@Serializable
data class StationDto(
    val id: String? = null,
    val name: String? = null,
    val coordinate: CoordinateDto? = null,
)

@Serializable
data class CoordinateDto(
    val type: String? = null,
    val x: Double? = null,
    val y: Double? = null,
)

/** Eine Abfahrt: Linie, Ziel und der zugehörige Halt an dieser Station. */
@Serializable
data class JourneyDto(
    val stop: StopDto? = null,
    val name: String? = null,
    val category: String? = null,
    val number: String? = null,
    val operator: String? = null,
    val to: String? = null,
    /**
     * Alle Halte der Fahrt ab dieser Haltestelle, gehört zur Antwort des
     * Stationboards (geprüft). Erster Eintrag = diese Haltestelle (nur
     * Abfahrt), letzter = Ziel (nur Ankunft).
     */
    val passList: List<StopDto> = emptyList(),
)

/** Ein Halt – als `stop` der Abfahrt oder als Eintrag der `passList`. */
@Serializable
data class StopDto(
    val station: StationDto? = null,
    val arrivalTimestamp: Long? = null,
    val departure: String? = null,
    val departureTimestamp: Long? = null,
    val delay: Int? = null,
    val platform: String? = null,
    val prognosis: PrognosisDto? = null,
)

/** Echtzeit-Prognose; Felder sind null, solange keine Live-Daten vorliegen. */
@Serializable
data class PrognosisDto(
    val platform: String? = null,
    val departure: String? = null,
)
