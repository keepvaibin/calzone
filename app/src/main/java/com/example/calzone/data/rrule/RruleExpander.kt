package com.example.calzone.data.rrule

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * Expands a [ParsedRrule] starting from [dtStart] within a [windowStart]..[windowEnd] range.
 * Returns a list of [LocalDate] instances where the event occurs.
 *
 * Supports: DAILY, WEEKLY, MONTHLY (BYMONTHDAY + BYDAY+BYSETPOS), YEARLY,
 * INTERVAL, COUNT, UNTIL, EXDATE.
 */
object RruleExpander {

    private val ISO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val ISO_FULL = DateTimeFormatter.ISO_DATE_TIME

    fun expand(
        rule: ParsedRrule,
        dtStart: LocalDate,
        windowStart: LocalDate,
        windowEnd: LocalDate
    ): List<LocalDate> {
        val results = mutableListOf<LocalDate>()
        val excluded = rule.exDates.toSet()
        val untilDate = rule.until?.let { parseUntil(it) }

        var count = 0
        val maxCount = rule.count ?: Int.MAX_VALUE

        // Starting candidate: begin generating from dtStart, skip to windowStart
        var candidate = dtStart

        // We walk by intervals and collect candidates in window
        val hardLimit = 10_000   // safety cap to avoid infinite loops
        var iterations = 0

        while (iterations++ < hardLimit) {
            if (untilDate != null && candidate.isAfter(untilDate)) break
            if (count >= maxCount) break

            // Expand one period from this candidate
            val periodDates: List<LocalDate> = when (rule.freq) {
                RruleFreq.DAILY   -> listOf(candidate)
                RruleFreq.WEEKLY  -> expandWeek(candidate, rule)
                RruleFreq.MONTHLY -> expandMonth(candidate, rule)
                RruleFreq.YEARLY  -> expandYear(candidate, rule)
            }

            for (date in periodDates) {
                if (date.isBefore(dtStart)) continue
                if (untilDate != null && date.isAfter(untilDate)) break
                if (count >= maxCount) break
                if (date.isBefore(windowStart)) { count++; continue }
                if (date.isAfter(windowEnd)) return results
                if (excluded.contains(date.toString())) { count++; continue }
                results.add(date)
                count++
            }

            // Advance to next period
            candidate = nextPeriodStart(candidate, rule)
            if (candidate.isAfter(windowEnd) && (untilDate == null || candidate.isBefore(untilDate))) {
                // Check if any more results could exist
                if (candidate.isAfter(windowEnd)) break
            }
        }
        return results
    }

    private fun expandWeek(weekStart: LocalDate, rule: ParsedRrule): List<LocalDate> {
        // Find the actual week start for this candidate (Sunday-anchored)
        val sun = weekStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        return if (rule.byDay.isNotEmpty()) {
            rule.byDay.mapNotNull { spec ->
                val d = sun.with(TemporalAdjusters.nextOrSame(spec.dayOfWeek))
                if (d.isBefore(sun) || d.isAfter(sun.plusDays(6))) null else d
            }.sorted()
        } else {
            listOf(weekStart)
        }
    }

    private fun expandMonth(monthStart: LocalDate, rule: ParsedRrule): List<LocalDate> {
        val ym = YearMonth.from(monthStart)
        return when {
            rule.byDay.isNotEmpty() && rule.bySetPos.isNotEmpty() -> {
                // e.g. BYDAY=SU;BYSETPOS=-1 → last Sunday
                val allMatchingDays = mutableListOf<LocalDate>()
                var d = ym.atDay(1)
                while (d.monthValue == ym.monthValue) {
                    val match = rule.byDay.any { spec -> spec.dayOfWeek == d.dayOfWeek }
                    if (match) allMatchingDays.add(d)
                    d = d.plusDays(1)
                }
                rule.bySetPos.mapNotNull { pos ->
                    val idx = if (pos > 0) pos - 1 else allMatchingDays.size + pos
                    allMatchingDays.getOrNull(idx)
                }.sorted()
            }
            rule.byDay.isNotEmpty() && rule.byDay.all { it.ordinal != null } -> {
                // e.g. BYDAY=1FR → first Friday
                rule.byDay.mapNotNull { spec ->
                    val ordinal = spec.ordinal!!
                    if (ordinal > 0) {
                        ym.atDay(1).with(TemporalAdjusters.dayOfWeekInMonth(ordinal, spec.dayOfWeek))
                            .takeIf { it.monthValue == ym.monthValue }
                    } else {
                        // negative ordinal: last, second-to-last, etc.
                        ym.atEndOfMonth()
                            .with(TemporalAdjusters.lastInMonth(spec.dayOfWeek))
                            .let { last ->
                                val offset = ordinal + 1  // -1 → +0, -2 → -7
                                last.plusWeeks(offset.toLong())
                            }.takeIf { it.monthValue == ym.monthValue }
                    }
                }.sorted()
            }
            rule.byMonthDay.isNotEmpty() -> {
                rule.byMonthDay.mapNotNull { day ->
                    try { ym.atDay(day) } catch (_: Exception) { null }
                }.sorted()
            }
            else -> listOf(monthStart)
        }
    }

    private fun expandYear(yearStart: LocalDate, rule: ParsedRrule): List<LocalDate> {
        return if (rule.byMonth.isNotEmpty()) {
            rule.byMonth.flatMap { month ->
                val ym = YearMonth.of(yearStart.year, month)
                expandMonth(ym.atDay(1), rule.copy(byMonth = emptyList()))
            }.sorted()
        } else {
            listOf(yearStart)
        }
    }

    private fun nextPeriodStart(current: LocalDate, rule: ParsedRrule): LocalDate {
        return when (rule.freq) {
            RruleFreq.DAILY   -> current.plusDays(rule.interval.toLong())
            RruleFreq.WEEKLY  -> current.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                                        .plusWeeks(rule.interval.toLong())
            RruleFreq.MONTHLY -> current.withDayOfMonth(1).plusMonths(rule.interval.toLong())
            RruleFreq.YEARLY  -> current.withDayOfYear(1).plusYears(rule.interval.toLong())
        }
    }

    private fun parseUntil(until: String): LocalDate? = runCatching {
        when {
            until.length == 8 -> LocalDate.parse(until, ISO_DATE)
            else              -> LocalDate.parse(until.take(10))
        }
    }.getOrNull()
}
