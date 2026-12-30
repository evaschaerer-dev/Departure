package com.eva.departure.domain

/**
 * A stop near a location.
 *
 * [name] is exactly the value `/v1/stationboard?station=` expects – so the
 * departure board can be loaded with it directly.
 */
data class NearbyStation(
    val id: String,
    val name: String,
    val distanceMeters: Int,
)
