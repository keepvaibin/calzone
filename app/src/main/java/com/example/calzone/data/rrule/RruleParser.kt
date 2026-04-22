package com.example.calzone.data.rrule

import java.time.DayOfWeek

/**
 * Parsed representation of an iCalendar RRULE string.
 * e.g. "FREQ=MONTHLY;BYDAY=SU;BYSETPOS=-1" →
 *   ParsedRrule(freq=MONTHLY, byDay=[DaySpec(SU, null)], bySetPos=[-1])
 */
data class ParsedRrule(
    val freq: RruleFreq,
    val interval: Int = 1,
    /** BYDAY values: list of (dayOfWeek, ordinal) where ordinal null = every occurrence */
    val byDay: List<DaySpec> = emptyList(),
    /** BYSETPOS: e.g. [-1] = last, [1] = first, [2] = second */
    val bySetPos: List<Int> = emptyList(),
    val byMonthDay: List<Int> = emptyList(),
    val byMonth: List<Int> = emptyList(),
    val count: Int? = null,
    val until: String? = null,         // ISO date "YYYYMMDD" or datetime
    val exDates: List<String> = emptyList()  // ISO date strings "yyyy-MM-dd"
)

data class DaySpec(val dayOfWeek: DayOfWeek, val ordinal: Int? = null)

enum class RruleFreq { DAILY, WEEKLY, MONTHLY, YEARLY }

object RruleParser {

    private val DAY_MAP = mapOf(
        "SU" to DayOfWeek.SUNDAY,
        "MO" to DayOfWeek.MONDAY,
        "TU" to DayOfWeek.TUESDAY,
        "WE" to DayOfWeek.WEDNESDAY,
        "TH" to DayOfWeek.THURSDAY,
        "FR" to DayOfWeek.FRIDAY,
        "SA" to DayOfWeek.SATURDAY
    )

    /** Parse "FREQ=MONTHLY;BYDAY=SU;BYSETPOS=-1" → [ParsedRrule]. Returns null on failure. */
    fun parse(rrule: String, exDatesCsv: List<String> = emptyList()): ParsedRrule? {
        if (rrule.isBlank()) return null
        val parts = rrule.uppercase().split(";").associate { part ->
            val eq = part.indexOf('=')
            if (eq < 0) return@associate (part to "")
            part.substring(0, eq) to part.substring(eq + 1)
        }

        val freq = when (parts["FREQ"]) {
            "DAILY"   -> RruleFreq.DAILY
            "WEEKLY"  -> RruleFreq.WEEKLY
            "MONTHLY" -> RruleFreq.MONTHLY
            "YEARLY"  -> RruleFreq.YEARLY
            else      -> return null
        }

        val interval = parts["INTERVAL"]?.toIntOrNull() ?: 1

        val byDay = parts["BYDAY"]?.split(",")?.mapNotNull { token ->
            parseDaySpec(token.trim())
        } ?: emptyList()

        val bySetPos = parts["BYSETPOS"]?.split(",")?.mapNotNull { it.toIntOrNull() } ?: emptyList()
        val byMonthDay = parts["BYMONTHDAY"]?.split(",")?.mapNotNull { it.toIntOrNull() } ?: emptyList()
        val byMonth = parts["BYMONTH"]?.split(",")?.mapNotNull { it.toIntOrNull() } ?: emptyList()
        val count = parts["COUNT"]?.toIntOrNull()
        val until = parts["UNTIL"]

        return ParsedRrule(
            freq       = freq,
            interval   = interval,
            byDay      = byDay,
            bySetPos   = bySetPos,
            byMonthDay = byMonthDay,
            byMonth    = byMonth,
            count      = count,
            until      = until,
            exDates    = exDatesCsv
        )
    }

    private fun parseDaySpec(token: String): DaySpec? {
        // Token can be "SU", "1FR", "-1SU", "3MO"
        val dayAbbrev = token.takeLast(2)
        val day = DAY_MAP[dayAbbrev] ?: return null
        val ordinalStr = token.dropLast(2)
        val ordinal = if (ordinalStr.isEmpty()) null else ordinalStr.toIntOrNull()
        return DaySpec(day, ordinal)
    }
}
