package com.example.calzone.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.calzone.data.location.LocationProvider
import com.example.calzone.data.weather.WeatherRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Background WorkManager task that syncs 14-day weather forecasts for saved locations.
 * Runs once per 24 hours when network is available and battery is not critically low.
 * Caches all data in Room — UI reads only from local cache (zero-latency, offline-safe).
 */
@HiltWorker
class WeatherSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val weatherRepository: WeatherRepository,
    private val locationProvider: LocationProvider
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val (lat, lon) = locationProvider.latLon()
            weatherRepository.syncWeather(lat, lon)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
