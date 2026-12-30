package com.eva.departure.domain

import java.time.Instant

interface JourneyRepository {

    /**
     * Loads a trip with all its stops.
     *
     * @param stationId Stop at which the trip was shown on the board.
     * @param departureId [Departure.id] of the trip.
     * @param scheduledDeparture Scheduled time there – this lets the API find
     *   the trip even if it has already left.
     *
     * Never throws: errors come back as [JourneyResult.Failure].
     */
    suspend fun getJourney(
        stationId: String,
        departureId: String,
        scheduledDeparture: Instant,
    ): JourneyResult
}
