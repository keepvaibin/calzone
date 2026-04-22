package com.example.calzone.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calzone_prefs")

@Singleton
class CalzonePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // ── Keys ─────────────────────────────────────────────────────────────────
    companion object {
        val KEY_DEFAULT_VIEW        = stringPreferencesKey("default_view")          // "MONTH","WEEK","DAY","AGENDA","MULTI_DAY","YEAR"
        val KEY_FIRST_DOW           = stringPreferencesKey("first_day_of_week")     // "SUNDAY","MONDAY"
        val KEY_SHOW_WEEK_NUMBERS   = booleanPreferencesKey("show_week_numbers")
        val KEY_DEFAULT_DURATION    = intPreferencesKey("default_duration_mins")    // 60
        val KEY_DEFAULT_COLOR       = stringPreferencesKey("default_color_hex")     // "#1A73E8"
        val KEY_DEFAULT_REMINDER    = intPreferencesKey("default_reminder_mins")    // 10
        val KEY_LOCK_TIMEZONE       = booleanPreferencesKey("lock_timezone")
        val KEY_HOME_TIMEZONE       = stringPreferencesKey("home_timezone")         // "America/Los_Angeles"
        val KEY_DEFAULT_ALERT_STYLE = stringPreferencesKey("default_alert_style")   // "notification","fullscreen"
        val KEY_BYPASS_DND          = booleanPreferencesKey("bypass_dnd")
        val KEY_OLED_BLACK          = booleanPreferencesKey("oled_black")
        val KEY_ACCENT_COLOR        = stringPreferencesKey("accent_color_hex")      // "#1A73E8"
        val KEY_SHOW_PAST_EVENTS    = booleanPreferencesKey("show_past_events")
        val KEY_HIDE_DECLINED       = booleanPreferencesKey("hide_declined")
        val KEY_USE_24H             = booleanPreferencesKey("use_24h_time")
        val KEY_MULTI_DAY_COUNT     = intPreferencesKey("multi_day_count")          // 3..14
        val KEY_ACTIVE_BRANCH_ID    = stringPreferencesKey("active_branch_id")      // "" = main
        val KEY_WEATHER_LAT         = floatPreferencesKey("weather_lat")
        val KEY_WEATHER_LON         = floatPreferencesKey("weather_lon")
        val KEY_SHOW_WEATHER        = booleanPreferencesKey("show_weather")
        val KEY_CHRONOTYPE_HOURS    = stringPreferencesKey("chronotype_json")       // JSON float[24]
        val KEY_SHOW_CHRONOTYPE     = booleanPreferencesKey("show_chronotype")
        val KEY_THEME_MODE          = stringPreferencesKey("theme_mode")             // "OLED", "DARK", "LIGHT"
    }

    // ── Reads ─────────────────────────────────────────────────────────────────
    val defaultView       : Flow<String>  = context.dataStore.data.map { it[KEY_DEFAULT_VIEW]     ?: "MONTH" }
    val firstDayOfWeek    : Flow<String>  = context.dataStore.data.map { it[KEY_FIRST_DOW]        ?: "SUNDAY" }
    val showWeekNumbers   : Flow<Boolean> = context.dataStore.data.map { it[KEY_SHOW_WEEK_NUMBERS] ?: false }
    val defaultDurationMins: Flow<Int>    = context.dataStore.data.map { it[KEY_DEFAULT_DURATION]  ?: 60 }
    val defaultColorHex   : Flow<String>  = context.dataStore.data.map { it[KEY_DEFAULT_COLOR]    ?: "#1A73E8" }
    val defaultReminderMins: Flow<Int>    = context.dataStore.data.map { it[KEY_DEFAULT_REMINDER]  ?: 10 }
    val lockTimezone      : Flow<Boolean> = context.dataStore.data.map { it[KEY_LOCK_TIMEZONE]    ?: false }
    val homeTimezone      : Flow<String>  = context.dataStore.data.map { it[KEY_HOME_TIMEZONE]    ?: "America/Los_Angeles" }
    val defaultAlertStyle : Flow<String>  = context.dataStore.data.map { it[KEY_DEFAULT_ALERT_STYLE] ?: "notification" }
    val bypassDnd         : Flow<Boolean> = context.dataStore.data.map { it[KEY_BYPASS_DND]       ?: false }
    val oledBlack         : Flow<Boolean> = context.dataStore.data.map { it[KEY_OLED_BLACK]       ?: false }
    val accentColorHex    : Flow<String>  = context.dataStore.data.map { it[KEY_ACCENT_COLOR]     ?: "#1A73E8" }
    val showPastEvents    : Flow<Boolean> = context.dataStore.data.map { it[KEY_SHOW_PAST_EVENTS]  ?: true }
    val hideDeclined      : Flow<Boolean> = context.dataStore.data.map { it[KEY_HIDE_DECLINED]    ?: false }
    val use24HourTime     : Flow<Boolean> = context.dataStore.data.map { it[KEY_USE_24H]          ?: false }
    val multiDayCount     : Flow<Int>     = context.dataStore.data.map { it[KEY_MULTI_DAY_COUNT]  ?: 3 }
    val activeBranchId    : Flow<String>  = context.dataStore.data.map { it[KEY_ACTIVE_BRANCH_ID] ?: "" }
    val weatherLat        : Flow<Float>   = context.dataStore.data.map { it[KEY_WEATHER_LAT]      ?: 37.3382f }
    val weatherLon        : Flow<Float>   = context.dataStore.data.map { it[KEY_WEATHER_LON]      ?: -121.8863f }
    val showWeather       : Flow<Boolean> = context.dataStore.data.map { it[KEY_SHOW_WEATHER]     ?: true }
    val chronotypeJson    : Flow<String>  = context.dataStore.data.map { it[KEY_CHRONOTYPE_HOURS] ?: defaultChronotypeJson() }
    val showChronotype    : Flow<Boolean> = context.dataStore.data.map { it[KEY_SHOW_CHRONOTYPE]  ?: false }
    val themeMode         : Flow<String>  = context.dataStore.data.map { it[KEY_THEME_MODE]       ?: "OLED" }

    // ── Writes ────────────────────────────────────────────────────────────────
    suspend fun setDefaultView(v: String)           = context.dataStore.edit { it[KEY_DEFAULT_VIEW]        = v }
    suspend fun setFirstDayOfWeek(v: String)        = context.dataStore.edit { it[KEY_FIRST_DOW]           = v }
    suspend fun setShowWeekNumbers(v: Boolean)      = context.dataStore.edit { it[KEY_SHOW_WEEK_NUMBERS]   = v }
    suspend fun setDefaultDurationMins(v: Int)      = context.dataStore.edit { it[KEY_DEFAULT_DURATION]    = v }
    suspend fun setDefaultColorHex(v: String)       = context.dataStore.edit { it[KEY_DEFAULT_COLOR]       = v }
    suspend fun setDefaultReminderMins(v: Int)      = context.dataStore.edit { it[KEY_DEFAULT_REMINDER]    = v }
    suspend fun setLockTimezone(v: Boolean)         = context.dataStore.edit { it[KEY_LOCK_TIMEZONE]       = v }
    suspend fun setHomeTimezone(v: String)          = context.dataStore.edit { it[KEY_HOME_TIMEZONE]       = v }
    suspend fun setDefaultAlertStyle(v: String)     = context.dataStore.edit { it[KEY_DEFAULT_ALERT_STYLE] = v }
    suspend fun setBypassDnd(v: Boolean)            = context.dataStore.edit { it[KEY_BYPASS_DND]          = v }
    suspend fun setOledBlack(v: Boolean)            = context.dataStore.edit { it[KEY_OLED_BLACK]          = v }
    suspend fun setAccentColorHex(v: String)        = context.dataStore.edit { it[KEY_ACCENT_COLOR]        = v }
    suspend fun setShowPastEvents(v: Boolean)       = context.dataStore.edit { it[KEY_SHOW_PAST_EVENTS]    = v }
    suspend fun setHideDeclined(v: Boolean)         = context.dataStore.edit { it[KEY_HIDE_DECLINED]       = v }
    suspend fun setUse24HourTime(v: Boolean)        = context.dataStore.edit { it[KEY_USE_24H]             = v }
    suspend fun setMultiDayCount(v: Int)            = context.dataStore.edit { it[KEY_MULTI_DAY_COUNT]     = v }
    suspend fun setActiveBranchId(v: String)        = context.dataStore.edit { it[KEY_ACTIVE_BRANCH_ID]   = v }
    suspend fun setWeatherLocation(lat: Float, lon: Float) = context.dataStore.edit {
        it[KEY_WEATHER_LAT] = lat; it[KEY_WEATHER_LON] = lon
    }
    suspend fun setShowWeather(v: Boolean)          = context.dataStore.edit { it[KEY_SHOW_WEATHER]        = v }
    suspend fun setChronotypeJson(v: String)        = context.dataStore.edit { it[KEY_CHRONOTYPE_HOURS]   = v }
    suspend fun setShowChronotype(v: Boolean)       = context.dataStore.edit { it[KEY_SHOW_CHRONOTYPE]    = v }
    suspend fun setThemeMode(v: String)             = context.dataStore.edit { it[KEY_THEME_MODE]         = v }
    // ── Helpers ────────────────────────────────────────────────────────────────
    private fun defaultChronotypeJson(): String {
        // Default "morning person" preset: high energy 6-11am, dip 1-3pm, moderate evening
        val values = listOf(
            10f, 5f, 5f, 5f, 10f, 30f,   // 0-5am
            60f, 80f, 95f, 95f, 90f, 85f, // 6-11am
            70f, 60f, 45f, 55f, 65f, 70f, // 12-5pm
            65f, 60f, 55f, 45f, 30f, 20f  // 6-11pm
        )
        return "[${values.joinToString(",")}]"
    }
}
