package com.eva.departure.domain

/**
 * Provides the current location. An interface in the domain, so that
 * ViewModel and tests don't need to know anything about Google Play Services.
 */
interface LocationProvider {

    /** Never throws; all failure cases are part of [LocationResult]. */
    suspend fun currentLocation(): LocationResult
}

sealed interface LocationResult {

    data class Success(
        val latitude: Double,
        val longitude: Double,
    ) : LocationResult

    /** Permission not granted – the UI has to ask for it. */
    data object PermissionDenied : LocationResult

    /** Permission granted, but no fix: GPS off, emulator without location, tunnel. */
    data object Unavailable : LocationResult
}
