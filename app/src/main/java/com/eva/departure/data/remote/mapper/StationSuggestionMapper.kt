package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.LocationDto
import com.eva.departure.data.remote.dto.LocationsResponseDto
import com.eva.departure.domain.StationSuggestion

/**
 * Filtert Adressen heraus und behält die Reihenfolge der API bei.
 *
 * Anders als bei [toNearbyStations] wird nicht sortiert: Die Textsuche hat
 * keine Distanz, und die API ordnet schon nach Relevanz ("Bern" vor
 * "Bern, Bahnhof" vor "Bern Wankdorf").
 */
fun LocationsResponseDto.toStationSuggestions(): List<StationSuggestion> =
    stations
        .mapNotNull { it.toStationSuggestion() }
        // Stabile Keys für die LazyColumn: dieselbe id darf nicht zweimal kommen.
        .distinctBy { it.id }

private fun LocationDto.toStationSuggestion(): StationSuggestion? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return StationSuggestion(id = id, name = name)
}
