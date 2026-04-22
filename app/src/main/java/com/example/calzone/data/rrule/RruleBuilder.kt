package com.example.calzone.data.rrule

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Builds a valid iCalendar RRULE string from structured parameters.
 * Used by the granular RRULE UI (RecurrenceDialog) and the NodeRecurrenceBuilder.
 */
object RruleBuilder {

    private val DAY_ABBREV = mapOf(
        DayOfWeek.SUNDAY    to "SU",
        DayOfWeek.MONDAY    to "MO",
        DayOfWeek.TUESDAY   to "TU",
        DayOfWeek.WEDNESDAY to "WE",
        DayOfWeek.THURSDAY  to "TH",
        DayOfWeek.FRIDAY    to "FR",
        DayOfWeek.SATURDAY  to "SA"
    )

    fun build(
        freq       : RruleFreq,
        interval   : Int = 1,
        byDay      : List<DaySpec> = emptyList(),
        bySetPos   : List<Int> = emptyList(),
        byMonthDay : List<Int> = emptyList(),
        byMonth    : List<Int> = emptyList(),
        count      : Int? = null,
        until      : LocalDate? = null
    ): String {
        val sb = StringBuilder("FREQ=${freq.name}")
        if (interval > 1) sb.append(";INTERVAL=$interval")
        if (byDay.isNotEmpty()) {
            val days = byDay.joinToString(",") { spec ->
                val ord = spec.ordinal?.toString() ?: ""
                "$ord${DAY_ABBREV[spec.dayOfWeek] ?: "SU"}"
            }
            sb.append(";BYDAY=$days")
        }
        if (bySetPos.isNotEmpty()) sb.append(";BYSETPOS=${bySetPos.joinToString(",")}")
        if (byMonthDay.isNotEmpty()) sb.append(";BYMONTHDAY=${byMonthDay.joinToString(",")}")
        if (byMonth.isNotEmpty()) sb.append(";BYMONTH=${byMonth.joinToString(",")}")
        if (count != null) sb.append(";COUNT=$count")
        if (until != null) sb.append(";UNTIL=${DateTimeFormatter.BASIC_ISO_DATE.format(until)}")
        return sb.toString()
    }

    /** Convenience: "last Sunday of every month" */
    fun lastDayOfWeekMonthly(day: DayOfWeek): String =
        build(RruleFreq.MONTHLY, byDay = listOf(DaySpec(day)), bySetPos = listOf(-1))

    /** Convenience: "every weekday" */
    fun everyWeekday(): String =
        build(
            RruleFreq.WEEKLY,
            byDay = listOf(
                DaySpec(DayOfWeek.MONDAY),
                DaySpec(DayOfWeek.TUESDAY),
                DaySpec(DayOfWeek.WEDNESDAY),
                DaySpec(DayOfWeek.THURSDAY),
                DaySpec(DayOfWeek.FRIDAY)
            )
        )

    /** Parse a natural-language preset into an RRULE string */
    fun fromPreset(preset: RrulePreset): String = when (preset) {
        RrulePreset.DOES_NOT_REPEAT -> ""
        RrulePreset.DAILY           -> build(RruleFreq.DAILY)
        RrulePreset.WEEKLY          -> build(RruleFreq.WEEKLY)
        RrulePreset.MONTHLY         -> build(RruleFreq.MONTHLY)
        RrulePreset.YEARLY          -> build(RruleFreq.YEARLY)
        RrulePreset.EVERY_WEEKDAY   -> everyWeekday()
    }
}

enum class RrulePreset {
    DOES_NOT_REPEAT, DAILY, WEEKLY, MONTHLY, YEARLY, EVERY_WEEKDAY
}
