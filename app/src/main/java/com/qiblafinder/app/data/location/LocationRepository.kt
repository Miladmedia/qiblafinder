package com.qiblafinder.app.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.qiblafinder.app.domain.model.AppLanguage
import com.qiblafinder.app.domain.model.GeoPoint
import com.qiblafinder.app.domain.model.LocationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class LocationRepository(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(): Flow<LocationInfo> = callbackFlow {
        // Emit last known location immediately if available for instant startup
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                trySend(
                    LocationInfo(
                        point = GeoPoint(loc.latitude, loc.longitude),
                        altitudeMeters = loc.altitude,
                        accuracyMeters = loc.accuracy,
                        timestampMillis = loc.time
                    )
                )
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 8_000L)
            .setMinUpdateIntervalMillis(3_000L)
            .setMinUpdateDistanceMeters(15f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(
                    LocationInfo(
                        point = GeoPoint(loc.latitude, loc.longitude),
                        altitudeMeters = loc.altitude,
                        accuracyMeters = loc.accuracy,
                        timestampMillis = loc.time
                    )
                )
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    suspend fun resolveCityName(point: GeoPoint, language: AppLanguage): String? {
        if (!Geocoder.isPresent()) return null
        val locale = Locale(language.code)
        return withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, locale)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(
                            point.latitude,
                            point.longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    cont.resume(extractCity(addresses.firstOrNull()))
                                }

                                override fun onError(errorMessage: String?) {
                                    cont.resume(null)
                                }
                            }
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(point.latitude, point.longitude, 1)
                    extractCity(addresses?.firstOrNull())
                }
            }.getOrNull()
        }
    }

    private fun extractCity(address: Address?): String? {
        if (address == null) return null
        return listOfNotNull(
            address.locality ?: address.subAdminArea ?: address.adminArea,
            address.countryName
        ).distinct().joinToString(", ").ifBlank { null }
    }

    fun observeNetworkAvailability(): Flow<Boolean> = callbackFlow {
        val current = isCurrentlyOnline()
        trySend(current)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(isCurrentlyOnline())
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching {
            connectivityManager.registerNetworkCallback(request, callback)
        }

        awaitClose {
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }

    private fun isCurrentlyOnline(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
