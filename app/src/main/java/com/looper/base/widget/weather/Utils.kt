package com.looper.base.widget.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.looper.base.R
import com.looper.base.api.data.WeatherLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

fun Context.hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

/** Null when the location is unavailable (location off, no fix yet...). */
@SuppressLint("MissingPermission") // Checked by hasPermission().
suspend fun Context.currentLocation(): WeatherLocation? {
    if (!hasLocationPermission()) return null
    val client = LocationServices.getFusedLocationProviderClient(this)
    // City-level accuracy is plenty for weather and is cheaper on battery.
    val location: Location = runCatching {
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token).await()
    }.getOrNull() ?: runCatching { client.lastLocation.await() }.getOrNull() ?: return null

    val address = address(this, location.latitude, location.longitude)
    return WeatherLocation(
        id = 0L,
        name = address?.locality ?: address?.subAdminArea ?: address?.adminArea
        ?: this.getString(R.string.weather_my_location),
        country = address?.countryName.orEmpty(),
        admin1 = address?.adminArea,
        latitude = location.latitude,
        longitude = location.longitude,
        timezone = TimeZone.getDefault().id,
    )
}

/** Reverse geocoding for a readable place name; null if the device has no geocoder. */
private suspend fun address(context: Context, latitude: Double, longitude: Double): Address? {
    if (!Geocoder.isPresent()) return null
    val geocoder = Geocoder(context, Locale.getDefault())
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        suspendCancellableCoroutine { continuation ->
            geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    continuation.resume(addresses.firstOrNull())
                }

                override fun onError(errorMessage: String?) {
                    continuation.resume(null)
                }
            })
        }
    } else {
        withContext(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            } catch (_: IOException) {
                null
            }
        }
    }
}