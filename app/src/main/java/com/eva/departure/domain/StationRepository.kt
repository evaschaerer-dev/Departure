package com.eva.departure.domain

interface StationRepository {

    /**
     * Finds the stop closest to the coordinates.
     *
     * Never throws: errors come back as [StationResult.Failure].
     * Returns [DataError.NotFound] if there is no stop nearby.
     */
    suspend fun findNearestStation(latitude: Double, longitude: Double): StationResult

    /**
     * Finds stops whose name matches [query] – for suggestions while typing.
     * Order as returned by the API (by relevance, not alphabetical).
     *
     * Never throws. No match is not an error but an empty list.
     * For empty input no request is made at all.
     */
    suspend fun searchStations(query: String): SuggestionsResult
}

/** Result of the nearby search – either a stop or a [DataError]. */
sealed interface StationResult {

    data class Success(val station: NearbyStation) : StationResult

    data class Failure(val error: DataError) : StationResult
}

/** Result of the text search – suggestions (possibly empty) or a [DataError]. */
sealed interface SuggestionsResult {

    data class Success(val suggestions: List<StationSuggestion>) : SuggestionsResult

    data class Failure(val error: DataError) : SuggestionsResult
}
