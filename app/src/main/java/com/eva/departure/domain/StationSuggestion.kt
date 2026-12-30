package com.eva.departure.domain

/**
 * A suggestion from the stop search while typing.
 *
 * Unlike [NearbyStation], without a distance: for the text search the API
 * returns none (`distance: null`). [name] is passed unchanged to
 * `/v1/stationboard`.
 */
data class StationSuggestion(
    val id: String,
    val name: String,
)
