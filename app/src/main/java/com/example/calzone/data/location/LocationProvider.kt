package com.example.calzone.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides the device's best cached location without triggering a new GPS fix.
 * Uses [LocationManager.getLastKnownLocation] — instant, no battery drain.
 *
 * Provider priority: FUSED (Android 12+) → GPS → NETWORK
 * Falls back to hardcoded San Jose, CA if no permission or no cached fix.
 */
@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        // Fallback used when permission denied or no cached fix available
        private const val FALLBACK_LAT = 37.3382
        private const val FALLBACK_LON = -121.8863
    }

    /**
     * Returns (latitude, longitude) from the best available cached location,
     * or [FALLBACK_LAT] / [FALLBACK_LON] if unavailable.
     */
    fun latLon(): Pair<Double, Double> = lastKnownLatLon() ?: (FALLBACK_LAT to FALLBACK_LON)

    /**
     * Returns (latitude, longitude) or null if permission is not granted
     * or no cached location exists yet.
     */
    fun lastKnownLatLon(): Pair<Double, Double>? {
        val hasFine   = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val hasCoarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return null

        val mgr = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        return listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).firstNotNullOfOrNull { provider ->
            runCatching {
                if (mgr.isProviderEnabled(provider))
                    mgr.getLastKnownLocation(provider)?.let { it.latitude to it.longitude }
                else null
            }.getOrNull()
        }
    }
}
