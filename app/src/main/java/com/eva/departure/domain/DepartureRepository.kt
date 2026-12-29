package com.eva.departure.domain

interface DepartureRepository {

    /**
     * Lädt die nächsten Abfahrten einer Haltestelle.
     *
     * Wirft nicht: Netzwerk- und Serverfehler kommen als
     * [DepartureResult.Failure] zurück.
     */
    suspend fun getDepartures(station: String): DepartureResult
}
