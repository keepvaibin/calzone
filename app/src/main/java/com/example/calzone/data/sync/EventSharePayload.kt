package com.example.calzone.data.sync

import com.example.calzone.data.db.EventEntity
import com.example.calzone.data.rrule.RruleExpander
import com.example.calzone.data.rrule.RruleParser
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

private const val EVENT_SHARE_PREFIX = "CALZONE_EVENT_SHARE:"

data class EventSharePayload(
    val title: String,
    val description: String,
    val uiColorHex: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val recurrenceRule: String
) {
    fun toShareText(): String {
        val json = JSONObject()
            .put("title", title)
            .put("description", description)
            .put("uiColorHex", uiColorHex)
            .put("startMillis", startMillis)
            .put("endMillis", endMillis)
            .put("isAllDay", isAllDay)
            .put("recurrenceRule", recurrenceRule)
        return EVENT_SHARE_PREFIX + json.toString()
    }

    companion object {
        fun fromEvent(event: EventEntity, shareStartDate: LocalDate = LocalDate.now()): EventSharePayload {
            val (shareStartMillis, shareEndMillis) = adjustedWindow(event, shareStartDate)
            return EventSharePayload(
                title = event.title,
                description = event.description,
                uiColorHex = event.uiColorHex,
                startMillis = shareStartMillis,
                endMillis = shareEndMillis,
                isAllDay = event.isAllDay,
                recurrenceRule = event.recurrenceRule
            )
        }

        fun fromShareText(text: String?): EventSharePayload? {
            if (text.isNullOrBlank() || !text.startsWith(EVENT_SHARE_PREFIX)) return null
            return runCatching {
                val json = JSONObject(text.removePrefix(EVENT_SHARE_PREFIX))
                EventSharePayload(
                    title = json.optString("title"),
                    description = json.optString("description"),
                    uiColorHex = json.optString("uiColorHex", "#6CB4F5"),
                    startMillis = json.getLong("startMillis"),
                    endMillis = json.getLong("endMillis"),
                    isAllDay = json.optBoolean("isAllDay", false),
                    recurrenceRule = json.optString("recurrenceRule")
                )
            }.getOrNull()
        }

        private fun adjustedWindow(event: EventEntity, shareStartDate: LocalDate): Pair<Long, Long> {
            val zone = ZoneId.systemDefault()
            val originalStart = Instant.ofEpochMilli(event.startEpochMillis).atZone(zone)
            val originalEndMillis = runCatching {
                OffsetDateTime.parse(event.endTimeIso).toInstant().toEpochMilli()
            }.getOrElse { event.startEpochMillis }
            val durationMillis = (originalEndMillis - event.startEpochMillis).coerceAtLeast(0L)

            if (!event.isRecurring || event.recurrenceRule.isBlank() || !shareStartDate.isAfter(originalStart.toLocalDate())) {
                return event.startEpochMillis to (event.startEpochMillis + durationMillis)
            }

            val exDates = if (event.exceptionDates.isNotBlank() && event.exceptionDates != "[]") {
                event.exceptionDates.removeSurrounding("[", "]")
                    .split(',')
                    .map { it.trim().removeSurrounding("\"") }
                    .filter { it.isNotBlank() }
            } else emptyList()

            val rule = RruleParser.parse(event.recurrenceRule, exDatesCsv = exDates) ?: return event.startEpochMillis to (event.startEpochMillis + durationMillis)
            val nextDate = RruleExpander.expand(rule, originalStart.toLocalDate(), shareStartDate, shareStartDate.plusYears(3))
                .firstOrNull()
                ?: return event.startEpochMillis to (event.startEpochMillis + durationMillis)

            val shiftedStartMillis = if (event.isAllDay) {
                nextDate.atStartOfDay(zone).toInstant().toEpochMilli()
            } else {
                nextDate.atTime(originalStart.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
            }
            return shiftedStartMillis to (shiftedStartMillis + durationMillis)
        }
    }
}
