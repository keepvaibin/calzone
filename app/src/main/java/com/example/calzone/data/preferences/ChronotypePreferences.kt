package com.example.calzone.data.preferences

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Chronotype presets and JSON conversion helpers.
 * Actual persistence is in [CalzonePreferences.chronotypeJson].
 */
object ChronotypePreferences {

    /** 24 hourly energy values [0f..100f], index = hour of day (0=midnight). */
    fun defaultMorningPerson(): List<Float> = listOf(
        10f, 5f, 5f, 5f, 10f, 30f,   // 0–5
        60f, 80f, 95f, 95f, 90f, 85f, // 6–11
        70f, 60f, 45f, 55f, 65f, 70f, // 12–17
        65f, 60f, 55f, 45f, 30f, 20f  // 18–23
    )

    fun defaultNightOwl(): List<Float> = listOf(
        60f, 75f, 80f, 70f, 50f, 30f, // 0–5
        20f, 15f, 20f, 40f, 55f, 65f, // 6–11
        70f, 65f, 60f, 65f, 70f, 80f, // 12–17
        90f, 95f, 95f, 85f, 80f, 75f  // 18–23
    )

    fun defaultBimodal(): List<Float> = listOf(
        20f, 10f, 10f, 10f, 15f, 40f, // 0–5
        70f, 85f, 90f, 85f, 75f, 60f, // 6–11
        45f, 40f, 45f, 55f, 70f, 85f, // 12–17
        95f, 90f, 80f, 65f, 45f, 30f  // 18–23
    )

    fun toJson(values: List<Float>): String = Json.encodeToString(values)

    fun fromJson(json: String): List<Float> = runCatching {
        Json.decodeFromString<List<Float>>(json)
    }.getOrDefault(defaultMorningPerson())
}
