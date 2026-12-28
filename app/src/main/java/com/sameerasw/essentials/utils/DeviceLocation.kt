package com.sameerasw.essentials.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * One current fix from an enabled Android provider. No Play services or stale cached
 * position is required. Requests are bounded and cancelled with their owning coroutine.
 */
object DeviceLocation {
    private const val FUSED = "fused"
    private const val LOW_POWER_TIMEOUT_MS = 5_000L
    private const val GPS_TIMEOUT_MS = 15_000L

    @SuppressLint("MissingPermission")
    suspend fun current(context: Context): Location? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return null
        val enabled = try {
            if (!LocationManagerCompat.isLocationEnabled(manager)) return null
            manager.getProviders(true).toSet()
        } catch (_: RuntimeException) {
            return null
        }
        for (provider in providerOrder(enabled, fine, coarse)) {
            val timeout = if (provider == LocationManager.GPS_PROVIDER) {
                GPS_TIMEOUT_MS
            } else {
                LOW_POWER_TIMEOUT_MS
            }
            val location = withTimeoutOrNull(timeout) {
                requestCurrentLocation(context, manager, provider)
            }
            if (location != null) return location
        }
        return null
    }

    internal fun providerOrder(enabled: Set<String>, fine: Boolean, coarse: Boolean): List<String> {
        if (!fine && !coarse) return emptyList()
        return listOfNotNull(
            FUSED.takeIf { it in enabled },
            LocationManager.NETWORK_PROVIDER.takeIf { it in enabled },
            LocationManager.GPS_PROVIDER.takeIf { fine && it in enabled },
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocation(
        context: Context,
        manager: LocationManager,
        provider: String,
    ): Location? = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { runCatching { signal.cancel() } }
        if (!continuation.isActive) return@suspendCancellableCoroutine
        try {
            LocationManagerCompat.getCurrentLocation(
                manager, provider, signal, ContextCompat.getMainExecutor(context),
            ) { location ->
                if (continuation.isActive) continuation.resume(location)
            }
        } catch (_: RuntimeException) {
            if (continuation.isActive) continuation.resume(null)
        }
    }
}
