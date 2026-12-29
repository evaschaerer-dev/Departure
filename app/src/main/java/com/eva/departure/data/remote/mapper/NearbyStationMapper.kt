package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.LocationDto
import com.eva.departure.data.remote.dto.LocationsResponseDto
import com.eva.departure.domain.NearbyStation
import kotlin.math.roundToInt

/**
 * Filtert die Adressen heraus und sortiert nach Entfernung.
 *
 * Die API liefert beides gemischt und nicht zuverlässig sortiert: Für den
 * Berner Bundesplatz steht die Adresse (34 m) vor der Haltestelle (8 m).
 */
fun LocationsResponseDto.toNearbyStations(): List<NearbyStation> =
    stations
        .mapNotNull { it.toNearbyStation() }
        .sortedBy { it.distanceMeters }

private fun LocationDto.toNearbyStation(): NearbyStation? {
    // Adressen haben keine id - nur mit id laesst sich eine Abfahrtstafel laden.
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null

    return NearbyStation(
        id = id,
        name = name,
        distanceMeters = distance?.roundToInt() ?: Int.MAX_VALUE,
    )
}
