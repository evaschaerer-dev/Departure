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

    // SuppressLint is justified here: hasPermission() checks exactly the
    // permission getCurrentLocation requires, right before the call.
    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): LocationResult {
        if (!hasPermission()) return LocationResult.PermissionDenied

        val tokenSource = CancellationTokenSource()

        // getCurrentLocation reports back via callbacks. suspendCancellableCoroutine
        // turns that into a suspend function: `continuation.resume(...)` hands
        // the result back to the waiting coroutine.
        return suspendCancellableCoroutine { continuation ->
            client.getCurrentLocation(PRIORITY, tokenSource.token)
                .addOnSuccessListener { location ->
                    // location is null if no fix could be obtained.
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

            // If the coroutine is cancelled (user leaves the screen), the
            // location request is stopped too – otherwise the GPS keeps running.
            continuation.invokeOnCancellation { tokenSource.cancel() }
        }
    }

    private fun hasPermission(): Boolean =
        PERMISSIONS.any { permission ->
            ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
        }

    private companion object {
        // BALANCED instead of HIGH_ACCURACY: stops are about 100 m apart, so
        // network/Wi-Fi positioning is enough and saves battery.
        const val PRIORITY = Priority.PRIORITY_BALANCED_POWER_ACCURACY

        val PERMISSIONS = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
}
