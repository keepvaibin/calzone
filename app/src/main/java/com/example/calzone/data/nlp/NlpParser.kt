package com.example.calzone.data.nlp

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * Pure Kotlin, fully-offline NLP parser.
 * Parses natural language event descriptions into structured event fields.
 *
 * Supported patterns:
 *  - "Meeting Friday 3pm"
 *  - "Call tomorrow at 9am for 1 hour"
 *  - "Lunch on April 25 at 12:30pm"
 *  - "Every Monday at 10am"
 *  - "Doctor appointment next Tuesday 2pm-4pm"
 *  - "Server maintenance Apr 21 2am-4am"
 */
object NlpParser {

    data class NlpResult(
        val title: String,
        val date: LocalDate?,
        val startTime: LocalTime?,
        val endTime: LocalTime?,
        val recurrenceHint: String?    // RRULE string if recurrence detected
    )

    private val TIME_12H   = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)""", RegexOption.IGNORE_CASE)
    private val TIME_RANGE = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)\s*[-–to]+\s*(\d{1,2})(?::(\d{2}))?\s*(am|pm)""", RegexOption.IGNORE_CASE)
    private val DURATION   = Regex("""for\s+(\d+(?:\.\d+)?)\s*(hour|hr|minute|min)s?""", RegexOption.IGNORE_CASE)
    private val MONTH_DAY  = Regex("""(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)\w*\s+(\d{1,2})(?:\s+(\d{4}))?""", RegexOption.IGNORE_CASE)
    private val TOMORROW   = Regex("""\btomorrow\b""", RegexOption.IGNORE_CASE)
    private val TODAY_KW   = Regex("""\btoday\b""", RegexOption.IGNORE_CASE)
    private val NEXT_DAY   = Regex("""\bnext\s+(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\b""", RegexOption.IGNORE_CASE)
    private val THIS_DAY   = Regex("""(?:this\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)""", RegexOption.IGNORE_CASE)
    private val EVERY_DAY  = Regex("""\bevery\s+(monday|tuesday|wednesday|thursday|friday|saturday|sunday|day|weekday|week|month)\b""", RegexOption.IGNORE_CASE)

    private val MONTH_MAP = mapOf(
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12
    )

    private val DOW_MAP = mapOf(
        "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "thursday" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY
    )

    fun parse(input: String): NlpResult {
        val today = LocalDate.now()
        var text = input.trim()

        // ── Extract recurrence hint ────────────────────────────────────────────
        val recurrenceHint: String? = EVERY_DAY.find(text)?.let { match ->
            text = text.replace(match.value, "")
            when (match.groupValues[1].lowercase()) {
                "monday"    -> "FREQ=WEEKLY;BYDAY=MO"
                "tuesday"   -> "FREQ=WEEKLY;BYDAY=TU"
                "wednesday" -> "FREQ=WEEKLY;BYDAY=WE"
                "thursday"  -> "FREQ=WEEKLY;BYDAY=TH"
                "friday"    -> "FREQ=WEEKLY;BYDAY=FR"
                "saturday"  -> "FREQ=WEEKLY;BYDAY=SA"
                "sunday"    -> "FREQ=WEEKLY;BYDAY=SU"
                "day"       -> "FREQ=DAILY"
                "weekday"   -> "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
                "week"      -> "FREQ=WEEKLY"
                "month"     -> "FREQ=MONTHLY"
                else        -> null
            }
        }

        // ── Extract date ───────────────────────────────────────────────────────
        val date: LocalDate? = when {
            TODAY_KW.containsMatchIn(text) -> {
                text = text.replace(TODAY_KW, "")
                today
            }
            TOMORROW.containsMatchIn(text) -> {
                text = text.replace(TOMORROW, "")
                today.plusDays(1)
            }
            NEXT_DAY.containsMatchIn(text) -> NEXT_DAY.find(text)?.let { match ->
                text = text.replace(match.value, "")
                val dow = DOW_MAP[match.groupValues[1].lowercase()] ?: return@let null
                today.with(TemporalAdjusters.next(dow))
            }
            THIS_DAY.containsMatchIn(text) -> THIS_DAY.find(text)?.let { match ->
                if (EVERY_DAY.containsMatchIn(match.value)) return@let null
                text = text.replace(match.value, "")
                val dow = DOW_MAP[match.groupValues[1].lowercase()] ?: return@let null
                val candidate = today.with(TemporalAdjusters.nextOrSame(dow))
                candidate
            }
            MONTH_DAY.containsMatchIn(text) -> MONTH_DAY.find(text)?.let { match ->
                text = text.replace(match.value, "")
                val month = MONTH_MAP[match.groupValues[1].lowercase().take(3)] ?: return@let null
                val day = match.groupValues[2].toIntOrNull() ?: return@let null
                val year = match.groupValues[3].toIntOrNull() ?: today.year
                runCatching { LocalDate.of(year, month, day) }.getOrNull()
            }
            else -> null
        }

        // ── Extract times ──────────────────────────────────────────────────────
        var startTime: LocalTime? = null
        var endTime: LocalTime? = null

        // Try range first: "3pm-5pm"
        TIME_RANGE.find(text)?.let { match ->
            text = text.replace(match.value, "")
            startTime = parseTime12(match.groupValues[1], match.groupValues[2], match.groupValues[3])
            endTime   = parseTime12(match.groupValues[4], match.groupValues[5], match.groupValues[6])
        }

        // If no range, try single time + optional duration
        if (startTime == null) {
            TIME_12H.find(text)?.let { match ->
                text = text.replace(match.value, "")
                startTime = parseTime12(match.groupValues[1], match.groupValues[2], match.groupValues[3])
            }
            if (startTime != null && endTime == null) {
                DURATION.find(text)?.let { match ->
                    text = text.replace(match.value, "")
                    val qty = match.groupValues[1].toDoubleOrNull() ?: 1.0
                    val unit = match.groupValues[2].lowercase()
                    val mins = if (unit.startsWith("hour") || unit.startsWith("hr")) (qty * 60).toLong()
                               else qty.toLong()
                    endTime = startTime!!.plusMinutes(mins)
                }
                if (endTime == null) endTime = startTime!!.plusHours(1)
            }
        }

        // ── Clean up title ─────────────────────────────────────────────────────
        // Remove common preposition fragments, extra whitespace
        val title = text
            .replace(Regex("""\bat\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\bon\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .ifBlank { input.trim() }

        return NlpResult(title, date, startTime, endTime, recurrenceHint)
    }

    private fun parseTime12(hour: String, minute: String, ampm: String): LocalTime? {
        val h = hour.toIntOrNull() ?: return null
        val m = minute.toIntOrNull() ?: 0
        val hour24 = when {
            ampm.equals("am", ignoreCase = true) && h == 12 -> 0
            ampm.equals("pm", ignoreCase = true) && h < 12  -> h + 12
            else -> h
        }
        return runCatching { LocalTime.of(hour24, m) }.getOrNull()
    }
}
