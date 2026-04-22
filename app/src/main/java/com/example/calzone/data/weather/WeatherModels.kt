package com.example.calzone.data.weather

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenMeteoResponse(
    val daily: DailyData? = null
)

@Serializable
data class DailyData(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m_max") val tempMax: List<Float?> = emptyList(),
    @SerialName("temperature_2m_min") val tempMin: List<Float?> = emptyList(),
    @SerialName("weathercode") val weatherCode: List<Int?> = emptyList(),
    @SerialName("precipitation_probability_max") val precipProb: List<Int?> = emptyList()
)

/** WMO weather code → simple icon description */
fun wmoCodeToIcon(code: Int): String = when (code) {
    0           -> "☀️"
    1, 2        -> "🌤️"
    3           -> "☁️"
    in 45..48   -> "🌫️"
    in 51..67   -> "🌧️"
    in 71..77   -> "❄️"
    in 80..82   -> "🌦️"
    in 85..86   -> "🌨️"
    in 95..99   -> "⛈️"
    else        -> "🌡️"
}

fun wmoCodeToDesc(code: Int): String = when (code) {
    0           -> "Clear sky"
    1, 2        -> "Partly cloudy"
    3           -> "Overcast"
    in 45..48   -> "Foggy"
    in 51..67   -> "Rain"
    in 71..77   -> "Snow"
    in 80..82   -> "Showers"
    in 85..86   -> "Snow showers"
    in 95..99   -> "Thunderstorm"
    else        -> "Unknown"
}
