package com.eva.departure.domain

import java.time.Instant

/**
 * Eine Fahrt mit allen Halten ab der Haltestelle, an der sie gewählt wurde.
 */
data class Journey(
    /** z. B. "IC 1" – wie [Departure.line]. */
    val line: String,
    val destination: String,
    val mode: TransportMode,
    /** In Fahrtrichtung; der erste Halt ist die Abfahrtshaltestelle. */
    val stops: List<JourneyStop>,
)

/**
 * Ein Halt der Fahrt. Am ersten Halt gibt es nur eine Abfahrt, am letzten nur
 * eine Ankunft, dazwischen beides.
 */
data class JourneyStop(
    val station: Station,
    val arrival: Instant?,
    val departure: Instant?,
    /** Verspätung in Minuten; 0, wenn pünktlich oder keine Echtzeitdaten. */
    val delayMinutes: Int = 0,
    /** Die API liefert sie meist nur für den ersten Halt. */
    val platform: String? = null,
)

sealed interface JourneyResult {

    data class Success(val journey: Journey) : JourneyResult

    /**
     * [DataError.NotFound], wenn die Fahrt nicht (mehr) auf der Tafel steht,
     * z. B. weil sie ausfällt.
     */
    data class Failure(val error: DataError) : JourneyResult
}
