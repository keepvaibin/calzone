package com.example.calzone.data.db

import androidx.room.Entity

/**
 * Daily weather forecast cache row from Open-Meteo API.
 * Keyed by (locationKey, dateIso) so the same date for different locations stays separate.
 */
@Entity(
    tableName = "weather_cache",
    primaryKeys = ["locationKey", "dateIso"]
)
data class WeatherCacheEntity(
    /** Encoded as "lat,lon", e.g. "37.0,-122.0" */
    val locationKey: String,
    /** ISO date string, e.g. "2026-04-21" */
    val dateIso: String,
    /** WMO weather interpretation code */
    val weatherCode: Int,
    val tempHiC: Float,
    val tempLoC: Float,
    val precipProbabilityPct: Int,
    /** Epoch-millis when this row was last fetched */
    val fetchedAtMillis: Long = System.currentTimeMillis()
)
