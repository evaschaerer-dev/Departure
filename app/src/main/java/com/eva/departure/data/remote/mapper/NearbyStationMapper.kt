package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.LocationDto
import com.eva.departure.data.remote.dto.LocationsResponseDto
import com.eva.departure.domain.NearbyStation
import kotlin.math.roundToInt

/**
 * Filters out the addresses and sorts by distance.
 *
 * The API returns both mixed and not reliably sorted: for Bern's Bundesplatz
 * the address (34 m) comes before the stop (8 m).
 */
fun LocationsResponseDto.toNearbyStations(): List<NearbyStation> =
    stations
        .mapNotNull { it.toNearbyStation() }
        .sortedBy { it.distanceMeters }

private fun LocationDto.toNearbyStation(): NearbyStation? {
    // Addresses have no id – a departure board can only be loaded with an id.
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null

    return NearbyStation(
        id = id,
        name = name,
        distanceMeters = distance?.roundToInt() ?: Int.MAX_VALUE,
    )
}
