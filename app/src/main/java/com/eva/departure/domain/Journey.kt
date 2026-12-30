package com.eva.departure.domain

import java.time.Instant

/**
 * A trip with all its stops from the stop where it was selected.
 */
data class Journey(
    /** e.g. "IC 1" – like [Departure.line]. */
    val line: String,
    val destination: String,
    val mode: TransportMode,
    /** In direction of travel; the first stop is the departure stop. */
    val stops: List<JourneyStop>,
)

/**
 * A stop of the trip. The first stop only has a departure, the last one only
 * an arrival, the ones in between have both.
 */
data class JourneyStop(
    val station: Station,
    val arrival: Instant?,
    val departure: Instant?,
    /** Delay in minutes; 0 if on time or no real-time data. */
    val delayMinutes: Int = 0,
    /** The API usually only provides it for the first stop. */
    val platform: String? = null,
)

sealed interface JourneyResult {

    data class Success(val journey: Journey) : JourneyResult

    /**
     * [DataError.NotFound] if the trip is not (or no longer) on the board,
     * e.g. because it is cancelled.
     */
    data class Failure(val error: DataError) : JourneyResult
}
