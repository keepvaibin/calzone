package com.example.calzone.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calzone.alarm.AlarmScheduler
import com.example.calzone.data.PayloadProcessor
import com.example.calzone.data.autotag.AutoTagEngine
import com.example.calzone.data.db.AlertEntity
import com.example.calzone.data.db.AlertStatus
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.EventEntity
import com.example.calzone.data.db.EventWithAlertCount
import com.example.calzone.data.preferences.CalzonePreferences
import com.example.calzone.data.rrule.RruleExpander
import com.example.calzone.data.rrule.RruleParser
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

enum class CalendarViewMode { YEAR, MONTH, WEEK, DAY, AGENDA, MULTI_DAY }

/** A single occurrence of an event — may be a real DB row or an RRULE expansion */
data class ExpandedEventItem(val event: EventEntity, val instanceDate: LocalDate)

sealed interface UiState {
    data object Idle    : UiState
    data object Parsing : UiState
    data class  Success(val eventTitle: String, val alertsScheduled: Int) : UiState
    data class  Error(val message: String) : UiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalzoneViewModel @Inject constructor(
    private val payloadProcessor: PayloadProcessor,
    private val dao: CalzoneDao,
    private val prefs: CalzonePreferences,
    private val autoTagEngine: AutoTagEngine,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val viewMode     = MutableStateFlow(CalendarViewMode.MONTH)
    val selectedDate = MutableStateFlow(LocalDate.now())

    /** Exposed for CanvasAnnotationLayer S Pen integration. */
    internal val calzoneDao get() = dao

    val jsonInputText = MutableStateFlow("")
    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val events: StateFlow<List<EventWithAlertCount>> = dao
        .observeEventsWithAlertCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deletedEvents: StateFlow<List<EventEntity>> = dao
        .observeDeletedEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchQuery = MutableStateFlow("")

    val searchResults: StateFlow<List<EventEntity>> = searchQuery
        .flatMapLatest { q -> dao.searchEvents(q.trim()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedEvent = MutableStateFlow<EventEntity?>(null)

    // ── DataStore-backed settings ──────────────────────────────────────────────
    val use24HourTime: StateFlow<Boolean> = prefs.use24HourTime
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val firstDayOfWeek: StateFlow<DayOfWeek> = prefs.firstDayOfWeek
        .map { name -> runCatching { DayOfWeek.valueOf(name) }.getOrDefault(DayOfWeek.SUNDAY) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DayOfWeek.SUNDAY)

    val showWeekNumbers: StateFlow<Boolean> = prefs.showWeekNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val defaultViewMode: StateFlow<CalendarViewMode> = prefs.defaultView
        .map { name -> runCatching { CalendarViewMode.valueOf(name) }.getOrDefault(CalendarViewMode.MONTH) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarViewMode.MONTH)

    val lockTimezone: StateFlow<Boolean> = prefs.lockTimezone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val multiDayCount: StateFlow<Int> = prefs.multiDayCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 3)

    val activeBranchId: StateFlow<String> = prefs.activeBranchId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val showWeather: StateFlow<Boolean> = prefs.showWeather
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val showChronotype: StateFlow<Boolean> = prefs.showChronotype
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    // ── RRULE-expanded events map: date → list of expanded items ───────────────
    /**
     * Rolling ±6-month window of all event instances including RRULE expansions.
     * Map key = LocalDate, value = all events on that date (base + recurring).
     */
    val expandedEventsByDate: StateFlow<Map<LocalDate, List<ExpandedEventItem>>> =
        combine(events, selectedDate) { allEvents, center ->
            val windowStart = center.minusMonths(6)
            val windowEnd   = center.plusMonths(6)
            val map = mutableMapOf<LocalDate, MutableList<ExpandedEventItem>>()

            for (ewac in allEvents) {
                val event = ewac.event
                if (event.isDeleted) continue

                val eventDate = runCatching {
                    Instant.ofEpochMilli(event.startEpochMillis)
                        .atZone(ZoneId.systemDefault()).toLocalDate()
                }.getOrNull() ?: continue

                if (event.isRecurring && event.recurrenceRule.isNotBlank()) {
                    val rule = RruleParser.parse(
                        event.recurrenceRule,
                        exDatesCsv = if (event.exceptionDates.isNotBlank() && event.exceptionDates != "[]")
                            event.exceptionDates.removeSurrounding("[", "]")
                                .split(",").map { it.trim().removeSurrounding("\"") }
                        else emptyList()
                    )
                    if (rule != null) {
                        val dates = RruleExpander.expand(rule, eventDate, windowStart, windowEnd)
                        for (d in dates) {
                            map.getOrPut(d) { mutableListOf() }.add(ExpandedEventItem(event, d))
                        }
                        continue
                    }
                }
                // Non-recurring: just add on its own date if in window
                if (!eventDate.isBefore(windowStart) && !eventDate.isAfter(windowEnd)) {
                    map.getOrPut(eventDate) { mutableListOf() }.add(ExpandedEventItem(event, eventDate))
                }
            }
            map
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun injectPayload() {
        if (_uiState.value is UiState.Parsing) return
        viewModelScope.launch {
            _uiState.value = UiState.Parsing
            when (val result = payloadProcessor.process(jsonInputText.value)) {
                is PayloadProcessor.Result.Success -> {
                    _uiState.value = UiState.Success(result.eventTitle, result.alertsScheduled)
                    delay(2_000)
                    _uiState.value = UiState.Idle
                }
                is PayloadProcessor.Result.Failure -> {
                    _uiState.value = UiState.Error(result.error)
                }
            }
        }
    }

    fun resetState() { _uiState.value = UiState.Idle }

    fun createLocalEvent(
        title                 : String,
        description           : String,
        colorHex              : String,
        startMillis           : Long,
        endMillis             : Long,
        isAllDay              : Boolean,
        reminderOffsetMinutes : Int?,
        recurrenceRule        : String = ""
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val payloadId = "local_${UUID.randomUUID()}"
            val zone      = ZoneId.systemDefault()
            val fmt       = DateTimeFormatter.ISO_OFFSET_DATE_TIME
            var event = EventEntity(
                payloadId        = payloadId,
                title            = title.trim(),
                description      = description.trim(),
                uiColorHex       = colorHex,
                iconTag          = "default",
                startTimeIso     = Instant.ofEpochMilli(startMillis).atZone(zone).format(fmt),
                endTimeIso       = Instant.ofEpochMilli(endMillis).atZone(zone).format(fmt),
                timezone         = zone.id,
                isAllDay         = isAllDay,
                isRecurring      = recurrenceRule.isNotBlank(),
                recurrenceRule   = recurrenceRule,
                startEpochMillis = startMillis
            )
            // Apply auto-tag rules
            event = autoTagEngine.applyRules(event)
            val alerts: List<AlertEntity> =
                if (reminderOffsetMinutes != null && reminderOffsetMinutes >= 0) {
                    val triggerMs = startMillis - reminderOffsetMinutes * 60_000L
                    if (triggerMs > System.currentTimeMillis()) {
                        listOf(AlertEntity(
                            payloadId          = payloadId,
                            triggerEpochMillis = triggerMs,
                            alertStyle         = "heads_up_notification",
                            message            = title.trim(),
                            vibratePatternCsv  = "0,300,100,300",
                            bypassDnd          = false,
                            status             = AlertStatus.PENDING
                        ))
                    } else emptyList()
                } else emptyList()
            dao.upsertEventWithAlerts(event, alerts)
            if (alerts.isNotEmpty()) AlarmScheduler.scheduleNextAlert(context)
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            dao.softDeleteEvent(event.payloadId)
            if (selectedEvent.value?.payloadId == event.payloadId) {
                selectedEvent.value = null
            }
        }
    }

    fun restoreEvent(event: EventEntity) {
        viewModelScope.launch { dao.restoreEvent(event.payloadId) }
    }

    fun purgeTrash() {
        viewModelScope.launch { dao.purgeDeletedEvents() }
    }

    // ── Settings toggle helpers (write to DataStore) ───────────────────────────
    fun toggleUse24HourTime() {
        viewModelScope.launch { prefs.setUse24HourTime(!use24HourTime.value) }
    }

    fun toggleLockTimezone() {
        viewModelScope.launch { prefs.setLockTimezone(!lockTimezone.value) }
    }

    fun setMultiDayCount(count: Int) {
        viewModelScope.launch { prefs.setMultiDayCount(count.coerceIn(1, 14)) }
    }

    fun setShowWeather(show: Boolean) {
        viewModelScope.launch { prefs.setShowWeather(show) }
    }

    fun setShowChronotype(show: Boolean) {
        viewModelScope.launch { prefs.setShowChronotype(show) }
    }
}
