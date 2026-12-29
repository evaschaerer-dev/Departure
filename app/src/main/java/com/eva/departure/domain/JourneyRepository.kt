package com.eva.departure.domain

import java.time.Instant

interface JourneyRepository {

    /**
     * Lädt eine Fahrt mit allen Halten.
     *
     * @param stationId Haltestelle, an der die Fahrt auf der Tafel stand.
     * @param departureId [Departure.id] der Fahrt.
     * @param scheduledDeparture Fahrplanzeit dort – damit findet die API die
     *   Fahrt auch, wenn sie schon abgefahren ist.
     *
     * Wirft nicht: Fehler kommen als [JourneyResult.Failure] zurück.
     */
    suspend fun getJourney(
        stationId: String,
        departureId: String,
        scheduledDeparture: Instant,
    ): JourneyResult
}
