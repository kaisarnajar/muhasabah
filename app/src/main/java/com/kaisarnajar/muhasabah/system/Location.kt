package com.kaisarnajar.muhasabah.system

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

/** Where the phone is, roughly. Null when location is off or can't be found. Needs the permission. */
@SuppressLint("MissingPermission")
suspend fun findLocation(context: Context): Location? {
    val manager = context.getSystemService<LocationManager>() ?: return null
    if (!LocationManagerCompat.isLocationEnabled(manager)) return null
    val allowed = manager.getProviders(true)
    val provider = listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { it in allowed } ?: return null
    return runCatching {
        suspendCancellableCoroutine { waiting ->
            val cancel = CancellationSignal()
            waiting.invokeOnCancellation { cancel.cancel() }
            LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context)) { waiting.resume(it) }
        } ?: manager.getLastKnownLocation(provider)
    }.getOrNull()
}

/** The name of a place, from the phone's own geocoder. Null when it doesn't know. */
suspend fun placeName(context: Context, latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    runCatching {
        @Suppress("DEPRECATION") // The replacement needs Android 13.
        Geocoder(context, Locale.ENGLISH).getFromLocation(latitude, longitude, 1)?.firstOrNull()
            ?.let { place -> listOfNotNull(place.locality ?: place.subAdminArea, place.adminArea, place.countryName).distinct().joinToString(", ") }
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
