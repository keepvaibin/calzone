package com.example.calzone.data

import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import android.util.Log
import com.example.calzone.data.model.CalzonePayload
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * CalendarRepository — inserts (or updates) a Calzone event into the device's
 * native Android Calendar via [CalendarContract].
 *
 * Requires READ_CALENDAR + WRITE_CALENDAR permissions (declared in manifest).
 */
@Singleton
class CalendarRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val tag = "CalendarRepository"

    /**
     * Inserts the event from [payload] into the primary system calendar.
     *
     * @return The newly created Calendar event row ID, or null on failure.
     */
    suspend fun insertEventToSystemCalendar(payload: CalzonePayload): Long? {
        val calendarId = resolvePrimaryCalendarId() ?: run {
            Log.w(tag, "No writable calendar found — skipping Calendar insertion.")
            return null
        }

        return try {
            val startMillis = parseIsoToMillis(payload.schedule.startTime)
            val endMillis   = parseIsoToMillis(payload.schedule.endTime)

            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID,     calendarId)
                put(CalendarContract.Events.TITLE,           payload.event.title)
                put(CalendarContract.Events.DESCRIPTION,     payload.event.description)
                put(CalendarContract.Events.DTSTART,         startMillis)
                put(CalendarContract.Events.DTEND,           endMillis)
                put(CalendarContract.Events.EVENT_TIMEZONE,  payload.schedule.timezone)
                put(CalendarContract.Events.ALL_DAY,         if (payload.schedule.isAllDay) 1 else 0)
                put(CalendarContract.Events.HAS_ALARM,       1)
                put(CalendarContract.Events.STATUS,          CalendarContract.Events.STATUS_CONFIRMED)
                // Store the Calzone payload ID in the custom app description for idempotency
                put(CalendarContract.Events.SYNC_DATA1,      payload.payloadId)
            }

            val uri = context.contentResolver.insert(
                CalendarContract.Events.CONTENT_URI,
                values
            )

            val eventId = uri?.lastPathSegment?.toLongOrNull()
            Log.i(tag, "Calendar event inserted: id=$eventId for payloadId=${payload.payloadId}")
            eventId

        } catch (e: SecurityException) {
            Log.e(tag, "Calendar permission denied", e)
            null
        } catch (e: Exception) {
            Log.e(tag, "Failed to insert calendar event", e)
            null
        }
    }

    /**
     * Resolves the best calendar to write to:
     * 1. Prefers the calendar with IS_PRIMARY = 1.
     * 2. Falls back to the first visible, writable calendar.
     */
    private fun resolvePrimaryCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
                "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"

        return try {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                null,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC"  // primary first
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getLong(cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID))
                } else null
            }
        } catch (e: SecurityException) {
            Log.e(tag, "READ_CALENDAR permission denied", e)
            null
        }
    }

    private fun parseIsoToMillis(isoString: String): Long =
        OffsetDateTime.parse(isoString, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            .toInstant()
            .toEpochMilli()
}

