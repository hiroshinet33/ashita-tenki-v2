package com.example.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.model.CityLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class LocationHelper(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCityLocation(): Result<CityLocation> = withContext(Dispatchers.IO) {
        runCatching {
            val location = getCurrentOrLastLocation()
                ?: error("現在地を取得できませんでした。位置情報サービスを確認してください。")

            val resolvedNames = reverseGeocode(location.latitude, location.longitude)
            CityLocation(
                id = "current_location",
                name = resolvedNames.first,
                admin1 = resolvedNames.second,
                country = resolvedNames.third,
                latitude = location.latitude,
                longitude = location.longitude,
                isCurrentLocation = true
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentOrLastLocation(): android.location.Location? {
        val current = suspendCancellableCoroutine<android.location.Location?> { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }
        if (current != null) return current

        return suspendCancellableCoroutine { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(lat: Double, lon: Double): Triple<String, String?, String?> {
        if (!Geocoder.isPresent()) {
            return Triple("現在地", null, null)
        }
        val geocoder = Geocoder(context, Locale.JAPAN)
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lon, 1) { list ->
                    cont.resume(list)
                }
            }
        } else {
            runCatching { geocoder.getFromLocation(lat, lon, 1) }.getOrNull().orEmpty()
        }
        val addr = addresses.firstOrNull() ?: return Triple("現在地", null, null)
        val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: "現在地"
        val admin = addr.adminArea?.takeIf { it != city }
        val country = addr.countryName
        return Triple(city, admin, country)
    }
}
