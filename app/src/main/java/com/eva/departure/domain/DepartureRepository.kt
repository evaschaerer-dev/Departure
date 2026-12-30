package com.eva.departure.domain

interface DepartureRepository {

    /**
     * Loads the next departures of a stop.
     *
     * Never throws: network and server errors come back as
     * [DepartureResult.Failure].
     */
    suspend fun getDepartures(station: String): DepartureResult
}
