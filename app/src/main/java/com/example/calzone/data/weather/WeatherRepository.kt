package com.example.calzone.data.weather

import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.WeatherCacheEntity
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val dao: CalzoneDao,
    private val httpClient: HttpClient
) {
    private val baseUrl = "https://api.open-meteo.com/v1/forecast"

    /** Fetch 14-day forecast for a lat/lon, cache in Room. locationKey = "lat,lon". */
    suspend fun syncWeather(lat: Double, lon: Double) {
        val locationKey = "$lat,$lon"
        try {
            val response: OpenMeteoResponse = httpClient.get(baseUrl) {
                parameter("latitude", lat)
                parameter("longitude", lon)
                parameter("daily", "temperature_2m_max,temperature_2m_min,weathercode,precipitation_probability_max")
                parameter("timezone", "auto")
                parameter("forecast_days", 14)
            }.body()

            val daily = response.daily ?: return
            val rows = daily.time.mapIndexedNotNull { i, dateStr ->
                WeatherCacheEntity(
                    locationKey          = locationKey,
                    dateIso              = dateStr,
                    weatherCode          = daily.weatherCode.getOrNull(i) ?: 0,
                    tempHiC              = daily.tempMax.getOrNull(i) ?: 20f,
                    tempLoC              = daily.tempMin.getOrNull(i) ?: 10f,
                    precipProbabilityPct = daily.precipProb.getOrNull(i) ?: 0
                )
            }
            dao.upsertWeather(rows)

            // Purge rows older than 30 days
            val cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            dao.purgeOldWeather(cutoff)
        } catch (_: Exception) {
            // Network failure is non-fatal — stale cache shown instead
        }
    }

    fun getWeatherForRange(locationKey: String, startIso: String, endIso: String): Flow<List<WeatherCacheEntity>> =
        dao.getWeatherRange(locationKey, startIso, endIso)
}
