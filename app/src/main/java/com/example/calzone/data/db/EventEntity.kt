package com.example.calzone.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persists a parsed event (from a CalzonePayload) so it survives process death.
 * Schema v3: adds location, sticker, canvas overlay, exception dates, branch, calendar source.
 */
@Entity(tableName = "events")
data class EventEntity(
    /** Sourced directly from CalzonePayload.payloadId */
    @PrimaryKey val payloadId: String,
    val title: String,
    val description: String,
    val uiColorHex: String,
    val iconTag: String,
    /** ISO-8601 string, e.g. "2026-04-25T14:00:00-07:00" */
    val startTimeIso: String,
    val endTimeIso: String,
    val timezone: String,
    val isAllDay: Boolean,
    val isRecurring: Boolean,
    /** Epoch-millis of start_time for quick sorting */
    val startEpochMillis: Long,
    /** iCalendar RRULE string, e.g. "FREQ=WEEKLY;BYDAY=MO" — empty means no recurrence */
    @ColumnInfo(defaultValue = "") val recurrenceRule: String = "",
    /** Soft-delete flag — events in the recycle bin have isDeleted = true */
    @ColumnInfo(defaultValue = "0") val isDeleted: Boolean = false,
    /** Epoch-millis when soft-deleted, used for 30-day auto-purge */
    @ColumnInfo(defaultValue = "0") val deletedAtMillis: Long = 0L,

    // ── v3 additions ─────────────────────────────────────────────────────────

    /** Location display name, e.g. "Hardware Rack" */
    @ColumnInfo(defaultValue = "") val locationName: String = "",
    /** When true, UI hides the place name label on event cards */
    @ColumnInfo(defaultValue = "0") val locationHidePlaceName: Boolean = false,
    /** Sticker or emoji string stored as drawable resource ID name or Unicode, e.g. "ic_wrench" */
    @ColumnInfo(defaultValue = "") val stickerResId: String = "",
    /** Serialised SVG overlay drawn by S Pen directly on the calendar cell */
    @ColumnInfo(defaultValue = "") val canvasOverlaySvg: String = "",
    /** JSON array of ISO date strings to exclude from recurrence, e.g. ["2026-12-27"] */
    @ColumnInfo(defaultValue = "[]") val exceptionDates: String = "[]",
    /** null = main calendar; non-null = belongs to a schedule branch */
    @ColumnInfo(defaultValue = "") val branchId: String = "",
    /** FK to CalendarSourceEntity.calendarId — empty = default calendar */
    @ColumnInfo(defaultValue = "") val calendarId: String = "",
    /** Lock event to its stored timezone rather than device's local timezone */
    @ColumnInfo(defaultValue = "0") val lockTimeZone: Boolean = false
)

