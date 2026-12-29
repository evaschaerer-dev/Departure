package com.eva.departure.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.eva.departure.domain.LocationProvider
import com.eva.departure.domain.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class FusedLocationProvider(
    private val context: Context,
) : LocationProvider {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    // SuppressLint ist hier vertretbar: hasPermission() prüft genau die
    // Berechtigung, die getCurrentLocation verlangt, direkt davor.
    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): LocationResult {
        if (!hasPermission()) return LocationResult.PermissionDenied

        val tokenSource = CancellationTokenSource()

        // getCurrentLocation meldet sich über Callbacks. suspendCancellableCoroutine
        // baut daraus eine suspend-Funktion: `continuation.resume(...)` liefert
        // das Ergebnis an die wartende Coroutine zurück.
        return suspendCancellableCoroutine { continuation ->
            client.getCurrentLocation(PRIORITY, tokenSource.token)
                .addOnSuccessListener { location ->
                    // location ist null, wenn kein Fix zustande kam.
                    continuation.resume(
                        if (location == null) {
                            LocationResult.Unavailable
                        } else {
                            LocationResult.Success(location.latitude, location.longitude)
                        },
                    )
                }
                .addOnFailureListener {
                    continuation.resume(LocationResult.Unavailable)
                }

            // Bricht die Coroutine ab (Nutzer verlässt den Screen), wird auch
            // die Standortsuche gestoppt - sonst läuft das GPS weiter.
            continuation.invokeOnCancellation { tokenSource.cancel() }
        }
    }

    private fun hasPermission(): Boolean =
        PERMISSIONS.any { permission ->
            ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
        }

    private companion object {
        // BALANCED statt HIGH_ACCURACY: Haltestellen liegen rund 100 m
        // auseinander, dafür reicht Netz-/WLAN-Ortung und spart Akku.
        const val PRIORITY = Priority.PRIORITY_BALANCED_POWER_ACCURACY

        val PERMISSIONS = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
}
