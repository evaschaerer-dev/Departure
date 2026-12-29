package com.eva.departure.domain

interface StationRepository {

    /**
     * Sucht die nächstgelegene Haltestelle zu den Koordinaten.
     *
     * Wirft nicht: Fehler kommen als [StationResult.Failure] zurück.
     * Gibt [DataError.NotFound] zurück, wenn in der Nähe keine Haltestelle liegt.
     */
    suspend fun findNearestStation(latitude: Double, longitude: Double): StationResult

    /**
     * Sucht Haltestellen, deren Name zu [query] passt – für Vorschläge während
     * der Eingabe. Reihenfolge wie von der API (nach Relevanz, nicht alphabetisch).
     *
     * Wirft nicht. Kein Treffer ist kein Fehler, sondern eine leere Liste.
     * Für eine leere Eingabe wird gar nicht erst angefragt.
     */
    suspend fun searchStations(query: String): SuggestionsResult
}

/** Ergebnis der Umkreissuche – entweder eine Haltestelle oder ein [DataError]. */
sealed interface StationResult {

    data class Success(val station: NearbyStation) : StationResult

    data class Failure(val error: DataError) : StationResult
}

/** Ergebnis der Textsuche – Vorschläge (evtl. leer) oder ein [DataError]. */
sealed interface SuggestionsResult {

    data class Success(val suggestions: List<StationSuggestion>) : SuggestionsResult

    data class Failure(val error: DataError) : SuggestionsResult
}
