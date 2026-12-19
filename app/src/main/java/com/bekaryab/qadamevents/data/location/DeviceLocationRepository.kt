package com.bekaryab.qadamevents.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.bekaryab.qadamevents.domain.repository.LocationRepository
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class DeviceLocationRepository(
    context: Context
) : LocationRepository {

    private val appContext = context.applicationContext

    private val fusedLocationClient =
        LocationServices.getFusedLocationProviderClient(appContext)

    override suspend fun getCurrentCity(): Result<String> {
        return try {
            val fineGranted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarseGranted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!fineGranted && !coarseGranted) {
                throw SecurityException("Location permission not granted")
            }

            val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (locationManager != null && !LocationManagerCompat.isLocationEnabled(locationManager)) {
                throw IllegalStateException("Turn on Location (GPS) in device settings")
            }

            val priority = if (fineGranted) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }

            val location = withTimeoutOrNull(6_000L) { awaitCurrentLocation(priority) }
                ?: withTimeoutOrNull(2_000L) { awaitLastLocation() }
                ?: lastKnownFromSystem(locationManager, fineGranted)
                ?: withTimeoutOrNull(5_000L) { awaitSingleLocationUpdate(priority) }
                ?: throw IllegalStateException("Unable to detect location. Try again outdoors or enable GPS.")

            val city = resolveCityName(location)
            Result.success(city)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitCurrentLocation(priority: Int): Location? =
        suspendCancellableCoroutine { continuation ->
            val cancellationTokenSource = CancellationTokenSource()
            continuation.invokeOnCancellation {
                cancellationTokenSource.cancel()
            }
            try {
                fusedLocationClient.getCurrentLocation(
                    priority,
                    cancellationTokenSource.token
                ).addOnSuccessListener { location ->
                    if (continuation.isActive) {
                        continuation.resume(location)
                    }
                }.addOnFailureListener {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }.addOnCanceledListener {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun awaitLastLocation(): Location? =
        suspendCancellableCoroutine { continuation ->
            try {
                fusedLocationClient.lastLocation
                    .addOnSuccessListener { location ->
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }
                    .addOnFailureListener {
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
            } catch (_: SecurityException) {
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }
        }

    @SuppressLint("MissingPermission")
    private fun lastKnownFromSystem(
        locationManager: LocationManager?,
        fineGranted: Boolean
    ): Location? {
        if (locationManager == null) return null
        val providers = buildList {
            if (fineGranted) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.PASSIVE_PROVIDER)
        }
        return providers.mapNotNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitSingleLocationUpdate(priority: Int): Location? =
        suspendCancellableCoroutine { continuation ->
            val request = LocationRequest.Builder(priority, 1_000L)
                .setMaxUpdates(1)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    fusedLocationClient.removeLocationUpdates(this)
                    if (continuation.isActive) {
                        continuation.resume(result.lastLocation)
                    }
                }
            }
            continuation.invokeOnCancellation {
                fusedLocationClient.removeLocationUpdates(callback)
            }
            try {
                fusedLocationClient.requestLocationUpdates(
                    request,
                    callback,
                    Looper.getMainLooper()
                ).addOnFailureListener {
                    fusedLocationClient.removeLocationUpdates(callback)
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }
        }

    private suspend fun resolveCityName(location: Location): String {
        if (Geocoder.isPresent()) {
            val locales = listOf(Locale.ENGLISH, Locale.getDefault()).distinct()
            for (locale in locales) {
                val addresses = runCatching { geocodeAddresses(location, locale) }.getOrNull()
                val address = addresses?.firstOrNull()
                val resolved = address?.locality?.takeIf { it.isNotBlank() }
                    ?: address?.subAdminArea?.takeIf { it.isNotBlank() }
                    ?: address?.adminArea?.takeIf { it.isNotBlank() }
                if (!resolved.isNullOrBlank()) {
                    return resolved
                }
            }
        }

        return inferKnownCity(location)
            ?: String.format(Locale.US, "%.2f, %.2f", location.latitude, location.longitude)
    }

    private suspend fun geocodeAddresses(
        location: Location,
        locale: Locale
    ): List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        suspendCancellableCoroutine { continuation ->
            Geocoder(appContext, locale).getFromLocation(
                location.latitude,
                location.longitude,
                1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(results: MutableList<Address>) {
                        if (continuation.isActive) {
                            continuation.resume(results)
                        }
                    }

                    override fun onError(errorMessage: String?) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                IllegalStateException(errorMessage ?: "Geocoding failed")
                            )
                        }
                    }
                }
            )
        }
    } else {
        withContext(Dispatchers.IO) {
            @Suppress("DEPRECATION")
            Geocoder(appContext, locale).getFromLocation(
                location.latitude,
                location.longitude,
                1
            )
        }
    }

    private fun inferKnownCity(location: Location): String? {
        val knownCities = listOf(
            Triple("Almaty", 43.2389, 76.8897),
            Triple("Astana", 51.1605, 71.4704),
            Triple("Shymkent", 42.3417, 69.5901),
            Triple("Karaganda", 49.8047, 73.1094),
            Triple("Aktobe", 50.2839, 57.1670)
        )
        return knownCities.firstOrNull { (_, lat, lon) ->
            abs(location.latitude - lat) < 0.6 && abs(location.longitude - lon) < 0.6
        }?.first
    }
}