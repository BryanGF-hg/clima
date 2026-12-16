package com.example.clima.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class LocationResult(
    val latitude: Double,
    val longitude: Double,
    val cityName: String
)

class LocationClient(private val context: Context) {

    private val fusedLocationClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): LocationResult {
        return suspendCancellableCoroutine { continuation ->

            val cancellationToken = CancellationTokenSource()

            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cancellationToken.token
            ).addOnSuccessListener { location ->

                if (location != null) {
                    val cityName = getCityName(
                        location.latitude,
                        location.longitude
                    )

                    continuation.resume(
                        LocationResult(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            cityName = cityName
                        )
                    )
                } else {
                    continuation.resumeWithException(
                        Exception("No se pudo obtener la ubicacion")
                    )
                }

            }.addOnFailureListener { exception ->
                continuation.resumeWithException(exception)
            }

            continuation.invokeOnCancellation {
                cancellationToken.cancel()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getCityName(
        latitude: Double,
        longitude: Double
    ): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var result = "Ubicacion actual"
                geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                    if (addresses.isNotEmpty()) {
                        result = addresses[0].locality
                            ?: addresses[0].subAdminArea
                            ?: addresses[0].adminArea
                            ?: "Ubicacion actual"
                    }
                }
                result
            } else {
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                if (!addresses.isNullOrEmpty()) {
                    addresses[0].locality
                        ?: addresses[0].subAdminArea
                        ?: addresses[0].adminArea
                        ?: "Ubicacion actual"
                } else {
                    "Ubicacion actual"
                }
            }
        } catch (_: Exception) {
            "Ubicacion actual"
        }
    }
}
