package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.LocationDto
import com.eva.departure.data.remote.dto.LocationsResponseDto
import com.eva.departure.domain.StationSuggestion

/**
 * Filters out addresses and keeps the API's order.
 *
 * Unlike [toNearbyStations], nothing is sorted: the text search has no
 * distance, and the API already orders by relevance ("Bern" before
 * "Bern, Bahnhof" before "Bern Wankdorf").
 */
fun LocationsResponseDto.toStationSuggestions(): List<StationSuggestion> =
    stations
        .mapNotNull { it.toStationSuggestion() }
        // Stable keys for the LazyColumn: the same id must not appear twice.
        .distinctBy { it.id }

private fun LocationDto.toStationSuggestion(): StationSuggestion? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return StationSuggestion(id = id, name = name)
}
