package com.eva.departure.domain

/**
 * Liefert den aktuellen Standort. Als Interface in der Domain, damit
 * ViewModel und Tests nichts von Google Play Services wissen müssen.
 */
interface LocationProvider {

    /** Wirft nicht; alle Fehlerfälle sind Teil von [LocationResult]. */
    suspend fun currentLocation(): LocationResult
}

sealed interface LocationResult {

    data class Success(
        val latitude: Double,
        val longitude: Double,
    ) : LocationResult

    /** Berechtigung nicht erteilt – die UI muss danach fragen. */
    data object PermissionDenied : LocationResult

    /** Berechtigung da, aber kein Fix: GPS aus, Emulator ohne Standort, Tunnel. */
    data object Unavailable : LocationResult
}
