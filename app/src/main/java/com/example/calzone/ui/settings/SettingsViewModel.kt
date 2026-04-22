package com.example.calzone.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calzone.data.location.LocationProvider
import com.example.calzone.data.preferences.CalzonePreferences
import com.example.calzone.data.preferences.ChronotypePreferences
import com.example.calzone.data.weather.WeatherRepository
import com.example.calzone.ui.viewmodel.CalendarViewMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: CalzonePreferences,
    private val weatherRepository: WeatherRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {

    val defaultView       = prefs.defaultView
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "MONTH")
    val firstDayOfWeek    = prefs.firstDayOfWeek
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "SUNDAY")
    val showWeekNumbers   = prefs.showWeekNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val defaultDurationMins = prefs.defaultDurationMins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 60)
    val defaultColorHex   = prefs.defaultColorHex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "#1A73E8")
    val defaultReminderMins = prefs.defaultReminderMins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 10)
    val lockTimezone      = prefs.lockTimezone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val homeTimezone      = prefs.homeTimezone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "America/Los_Angeles")
    val defaultAlertStyle = prefs.defaultAlertStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "notification")
    val bypassDnd         = prefs.bypassDnd
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val oledBlack         = prefs.oledBlack
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val accentColorHex    = prefs.accentColorHex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "#1A73E8")
    val showPastEvents    = prefs.showPastEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val hideDeclined      = prefs.hideDeclined
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val use24HourTime     = prefs.use24HourTime
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val multiDayCount     = prefs.multiDayCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 3)
    val showWeather       = prefs.showWeather
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val chronotypeJson    = prefs.chronotypeJson
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val showChronotype    = prefs.showChronotype
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val themeMode         = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDefaultView(v: String)        = viewModelScope.launch { prefs.setDefaultView(v) }
    fun setFirstDayOfWeek(v: String)     = viewModelScope.launch { prefs.setFirstDayOfWeek(v) }
    fun setShowWeekNumbers(v: Boolean)   = viewModelScope.launch { prefs.setShowWeekNumbers(v) }
    fun setDefaultDurationMins(v: Int)   = viewModelScope.launch { prefs.setDefaultDurationMins(v) }
    fun setDefaultColorHex(v: String)    = viewModelScope.launch { prefs.setDefaultColorHex(v) }
    fun setDefaultReminderMins(v: Int)   = viewModelScope.launch { prefs.setDefaultReminderMins(v) }
    fun setLockTimezone(v: Boolean)      = viewModelScope.launch { prefs.setLockTimezone(v) }
    fun setHomeTimezone(v: String)       = viewModelScope.launch { prefs.setHomeTimezone(v) }
    fun setDefaultAlertStyle(v: String)  = viewModelScope.launch { prefs.setDefaultAlertStyle(v) }
    fun setBypassDnd(v: Boolean)         = viewModelScope.launch { prefs.setBypassDnd(v) }
    fun setOledBlack(v: Boolean)         = viewModelScope.launch { prefs.setOledBlack(v) }
    fun setAccentColorHex(v: String)     = viewModelScope.launch { prefs.setAccentColorHex(v) }
    fun setShowPastEvents(v: Boolean)    = viewModelScope.launch { prefs.setShowPastEvents(v) }
    fun setHideDeclined(v: Boolean)      = viewModelScope.launch { prefs.setHideDeclined(v) }
    fun setUse24HourTime(v: Boolean)     = viewModelScope.launch { prefs.setUse24HourTime(v) }
    fun setMultiDayCount(v: Int)         = viewModelScope.launch { prefs.setMultiDayCount(v) }
    fun setShowWeather(v: Boolean)       = viewModelScope.launch { prefs.setShowWeather(v) }
    fun setChronotypePreset(preset: String) = viewModelScope.launch {
        val values = when (preset) {
            "morning" -> ChronotypePreferences.defaultMorningPerson()
            "owl"     -> ChronotypePreferences.defaultNightOwl()
            "bimodal" -> ChronotypePreferences.defaultBimodal()
            else      -> ChronotypePreferences.defaultMorningPerson()
        }
        prefs.setChronotypeJson(ChronotypePreferences.toJson(values))
    }
    fun setShowChronotype(v: Boolean)    = viewModelScope.launch { prefs.setShowChronotype(v) }
    fun setThemeMode(v: String)          = viewModelScope.launch { prefs.setThemeMode(v) }
    // ── Weather force-sync ─────────────────────────────────────────────────────
    private val _weatherSyncStatus = MutableStateFlow<String?>(null)
    val weatherSyncStatus = _weatherSyncStatus.asStateFlow()

    fun forceSyncWeather() = viewModelScope.launch {
        _weatherSyncStatus.value = "Syncing…"
        try {
            val (lat, lon) = locationProvider.latLon()
            weatherRepository.syncWeather(lat, lon)
            _weatherSyncStatus.value = "Synced ✓"
        } catch (_: Exception) {
            _weatherSyncStatus.value = "Sync failed"
        }
    }
}
