package com.example.hardware

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val heading: Double,
    val accuracyMeters: Float,
    val timestampMs: Long = System.currentTimeMillis(),
)

class LocationTracker(context: Context) {
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    @SuppressLint("MissingPermission")
    fun trackLiveLocation(intervalMs: Long = 5000L): Flow<GpsReading> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(3000L)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(
                    GpsReading(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        speedKmh = (loc.speed * 3.6).toDouble().coerceAtLeast(0.0),
                        heading = loc.bearing.toDouble(),
                        accuracyMeters = loc.accuracy,
                        timestampMs = loc.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    ),
                )
            }
        }

        // Emit last known location quickly if available
        runCatching {
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    trySend(
                        GpsReading(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            speedKmh = (loc.speed * 3.6).toDouble().coerceAtLeast(0.0),
                            heading = loc.bearing.toDouble(),
                            accuracyMeters = loc.accuracy,
                        ),
                    )
                }
            }
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }

        awaitClose {
            runCatching { fusedClient.removeLocationUpdates(callback) }
        }
    }
}
