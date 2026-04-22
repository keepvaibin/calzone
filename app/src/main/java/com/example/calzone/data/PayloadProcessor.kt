package com.example.calzone.data

import android.content.Context
import android.util.Log
import com.example.calzone.alarm.AlarmScheduler
import com.example.calzone.data.db.AlertEntity
import com.example.calzone.data.db.AlertStatus
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.EventEntity
import com.example.calzone.data.model.AlertPayload
import com.example.calzone.data.model.CalzonePayload
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PayloadProcessor — orchestrates the full ingestion pipeline for one JSON payload:
 *
 * 1. Deserialise JSON → [CalzonePayload].
 * 2. Push event to [CalendarRepository] (native Android Calendar).
 * 3. Convert every alert offset into exact UTC epoch-millis.
 * 4. Batch-insert [EventEntity] + [AlertEntity] rows via a single Room transaction.
 * 5. Kick [AlarmScheduler] to queue the closest PENDING alert.
 */
@Singleton
class PayloadProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: CalzoneDao,
    private val calendarRepository: CalendarRepository
) {
    private val tag = "PayloadProcessor"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    sealed class Result {
        data class Success(val payloadId: String, val eventTitle: String, val alertsScheduled: Int) : Result()
        data class Failure(val error: String, val cause: Throwable? = null) : Result()
    }

    suspend fun process(rawJson: String): Result = withContext(Dispatchers.IO) {
        try {
            // ── 1. Parse ──────────────────────────────────────────────────────
            val payload: CalzonePayload = json.decodeFromString(rawJson)

            // ── 2. Resolve start_time ─────────────────────────────────────────
            val startOffsetDateTime: OffsetDateTime =
                OffsetDateTime.parse(payload.schedule.startTime, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val startEpochMillis = startOffsetDateTime.toInstant().toEpochMilli()

            // ── 3. Push to native Calendar (best-effort; failure non-fatal) ───
            calendarRepository.insertEventToSystemCalendar(payload)

            // ── 4. Build EventEntity ──────────────────────────────────────────
            val exceptionDatesJson = Json.encodeToString(
                ListSerializer(String.serializer()),
                payload.recurrence.exceptionsDates
            )
            val eventEntity = EventEntity(
                payloadId             = payload.payloadId,
                title                 = payload.event.title,
                description           = payload.event.description,
                uiColorHex            = payload.event.visuals.uiColorHex,
                iconTag               = payload.event.visuals.iconTag,
                stickerResId          = payload.event.visuals.stickerId,
                canvasOverlaySvg      = payload.event.visuals.canvasOverlaySvg,
                locationName          = payload.event.location?.name ?: "",
                locationHidePlaceName = payload.event.location?.hidePlaceName ?: false,
                startTimeIso          = payload.schedule.startTime,
                endTimeIso            = payload.schedule.endTime,
                timezone              = payload.schedule.timezone,
                isAllDay              = payload.schedule.isAllDay,
                isRecurring           = payload.recurrence.isRecurring,
                recurrenceRule        = payload.recurrence.rruleString,
                exceptionDates        = exceptionDatesJson,
                lockTimeZone          = payload.metadata?.lockTimeZone ?: false,
                startEpochMillis      = startEpochMillis
            )

            // ── 5. Build AlertEntity list ─────────────────────────────────────
            val alertEntities = payload.alerts.mapNotNull { alertPayload ->
                buildAlertEntity(payload.payloadId, startEpochMillis, alertPayload)
            }

            if (alertEntities.isEmpty()) {
                Log.w(tag, "Payload '${payload.payloadId}' has no valid future alerts.")
            }

            // ── 6. Batch-insert via Room transaction ──────────────────────────
            dao.upsertEventWithAlerts(eventEntity, alertEntities)
            Log.i(tag, "Inserted '${payload.payloadId}' with ${alertEntities.size} alerts.")

            // ── 7. Schedule next alarm ────────────────────────────────────────
            AlarmScheduler.scheduleNextAlert(context)

            Result.Success(payload.payloadId, payload.event.title, alertEntities.size)

        } catch (e: SerializationException) {
            val msg = "JSON parse error: ${e.message?.lines()?.firstOrNull() ?: "malformed payload"}"
            Log.e(tag, msg, e)
            Result.Failure(msg, e)
        } catch (e: IllegalArgumentException) {
            val msg = "Invalid field value: ${e.message}"
            Log.e(tag, msg, e)
            Result.Failure(msg, e)
        } catch (e: Exception) {
            val msg = "Processing failed: ${e.message}"
            Log.e(tag, msg, e)
            Result.Failure(msg, e)
        }
    }

    private fun buildAlertEntity(
        payloadId: String,
        startEpochMillis: Long,
        alertPayload: AlertPayload
    ): AlertEntity? {
        val offsetMillis = when (alertPayload.offsetUnit.lowercase()) {
            "days"    -> ChronoUnit.DAYS.duration.toMillis() * alertPayload.offsetValue
            "hours"   -> ChronoUnit.HOURS.duration.toMillis() * alertPayload.offsetValue
            "minutes" -> ChronoUnit.MINUTES.duration.toMillis() * alertPayload.offsetValue
            "seconds" -> ChronoUnit.SECONDS.duration.toMillis() * alertPayload.offsetValue
            else      -> {
                Log.w(tag, "Unknown offset_unit '${alertPayload.offsetUnit}' — skipping.")
                return null
            }
        }

        val triggerEpochMillis = startEpochMillis + offsetMillis

        if (triggerEpochMillis < System.currentTimeMillis() - 5_000L) {
            Log.d(tag, "Skipping stale alert at epoch=$triggerEpochMillis")
            return null
        }

        return AlertEntity(
            payloadId          = payloadId,
            triggerEpochMillis = triggerEpochMillis,
            alertStyle         = alertPayload.alertStyle,
            message            = alertPayload.message,
            vibratePatternCsv  = alertPayload.vibratePattern?.joinToString(","),
            bypassDnd          = alertPayload.bypassDnd,
            backgroundOverride = alertPayload.backgroundOverride,
            status             = AlertStatus.PENDING
        )
    }
}

