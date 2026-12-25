package com.eva.abfahrt.domain

interface StationRepository {

    /**
     * Sucht die nächstgelegene Haltestelle zu den Koordinaten.
     *
     * Wirft nicht: Fehler kommen als [StationResult.Failure] zurück.
     * Gibt [DataError.NotFound] zurück, wenn in der Nähe keine Haltestelle liegt.
     */
    suspend fun findNearestStation(latitude: Double, longitude: Double): StationResult
}

/** Ergebnis der Umkreissuche – entweder eine Haltestelle oder ein [DataError]. */
sealed interface StationResult {

    data class Success(val station: NearbyStation) : StationResult

    data class Failure(val error: DataError) : StationResult
}
