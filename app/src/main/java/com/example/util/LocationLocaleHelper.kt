package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.data.model.NigeriaLocale
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.pow

data class DetectedLocation(
  val city: String,
  val countryName: String,
  val countryCode: String,
  val latitude: Double,
  val longitude: Double,
)

object LocationLocaleHelper {
  @SuppressLint("MissingPermission")
  suspend fun detectNigerianCity(context: Context): DetectedLocation? =
    withContext(Dispatchers.IO) {
      val client = LocationServices.getFusedLocationProviderClient(context)
      val tokenSource = CancellationTokenSource()
      val location = runCatching {
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token).await()
      }.getOrNull() ?: runCatching {
        client.lastLocation.await()
      }.getOrNull() ?: return@withContext null

      val address = resolveAddress(context, location.latitude, location.longitude)
      val rawCity = address?.locality ?: address?.subAdminArea ?: address?.adminArea

      val matchedCity = if (!rawCity.isNullOrBlank() &&
        NigeriaLocale.CITY_NAMES.any { rawCity.contains(it, ignoreCase = true) }
      ) {
        NigeriaLocale.nearestCityFor(rawCity)
      } else {
        NigeriaLocale.HUB_CITIES.minByOrNull { hub ->
          (hub.latitude - location.latitude).pow(2) + (hub.longitude - location.longitude).pow(2)
        } ?: NigeriaLocale.HUB_CITIES.first()
      }

      DetectedLocation(
        city = matchedCity.name,
        countryName = NigeriaLocale.COUNTRY_NAME,
        countryCode = NigeriaLocale.COUNTRY_CODE,
        latitude = matchedCity.latitude,
        longitude = matchedCity.longitude,
      )
    }

  private suspend fun resolveAddress(
    context: Context,
    lat: Double,
    lng: Double,
  ): android.location.Address? {
    if (!Geocoder.isPresent()) return null
    val geocoder = Geocoder(context, Locale.getDefault())
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      suspendCancellableCoroutine { cont ->
        runCatching {
          geocoder.getFromLocation(lat, lng, 1) { addresses ->
            if (cont.isActive) cont.resume(addresses.firstOrNull())
          }
        }.onFailure {
          if (cont.isActive) cont.resume(null)
        }
      }
    } else {
      @Suppress("DEPRECATION")
      runCatching { geocoder.getFromLocation(lat, lng, 1)?.firstOrNull() }.getOrNull()
    }
  }
}
