package com.example.calzone.data.importer

import com.example.calzone.data.db.EventEntity
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Parses iCalendar (.ics / RFC 5545) streams into [EventEntity] list.
 * Handles:
 *  - LINE FOLDING (leading whitespace continuation)
 *  - DTSTART/DTEND with DATE, DATE-TIME (local, UTC Z, and TZID= param)
 *  - RRULE, EXDATE, SUMMARY, DESCRIPTION, LOCATION, UID
 *  - All-day events (DATE values)
 *  - Multi-value EXDATE lines
 */
object ICalImporter {

    private val dateFmt    = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    data class ParseResult(
        val events    : List<EventEntity>,
        val skipped   : Int,
        val warnings  : List<String>
    )

    fun parse(stream: InputStream, defaultColor: String = "#6CB4F5"): ParseResult {
        val raw      = stream.bufferedReader(Charsets.UTF_8).readText()
        val lines    = unfold(raw)
        val events   = mutableListOf<EventEntity>()
        val warnings = mutableListOf<String>()
        var skipped  = 0

        var inEvent  = false
        val props    = mutableMapOf<String, String>()  // name -> value
        val params   = mutableMapOf<String, String>()  // name -> raw params string (TZID etc)

        for (raw in lines) {
            val line = raw.trim()
            when {
                line.equals("BEGIN:VEVENT", ignoreCase = true) -> {
                    inEvent = true
                    props.clear()
                    params.clear()
                }
                line.equals("END:VEVENT", ignoreCase = true) -> {
                    inEvent = false
                    try {
                        val entity = buildEntity(props, params, defaultColor)
                        if (entity != null) events.add(entity) else skipped++
                    } catch (e: Exception) {
                        warnings.add("Skipped event (${props["SUMMARY"] ?: "?"}): ${e.message}")
                        skipped++
                    }
                }
                inEvent && line.contains(':') -> {
                    // Split at first ':'
                    val colonIdx = line.indexOf(':')
                    val nameAndParams = line.substring(0, colonIdx)
                    val value = line.substring(colonIdx + 1)
                        .replace("\\n", "\n")
                        .replace("\\N", "\n")
                        .replace("\\,", ",")
                        .replace("\\;", ";")
                        .replace("\\\\", "\\")

                    // Split name from parameters (e.g. DTSTART;TZID=America/Los_Angeles)
                    val semiIdx = nameAndParams.indexOf(';')
                    val name = if (semiIdx >= 0) nameAndParams.substring(0, semiIdx).uppercase()
                               else nameAndParams.uppercase()
                    val paramStr = if (semiIdx >= 0) nameAndParams.substring(semiIdx + 1) else ""

                    // For EXDATE we accumulate multiple values
                    if (name == "EXDATE") {
                        val existing = props["EXDATE"]
                        props["EXDATE"] = if (existing.isNullOrEmpty()) value else "$existing,$value"
                    } else {
                        props[name] = value
                    }
                    if (paramStr.isNotEmpty()) params[name] = paramStr
                }
            }
        }

        return ParseResult(events, skipped, warnings)
    }

    // ── Line unfolding: RFC 5545 §3.1 ────────────────────────────────────────
    private fun unfold(text: String): List<String> {
        val lines   = mutableListOf<String>()
        val builder = StringBuilder()
        for (raw in text.lines()) {
            if (raw.isNotEmpty() && (raw[0] == ' ' || raw[0] == '\t')) {
                builder.append(raw.drop(1))
            } else {
                if (builder.isNotEmpty()) lines.add(builder.toString())
                builder.clear()
                builder.append(raw)
            }
        }
        if (builder.isNotEmpty()) lines.add(builder.toString())
        return lines
    }

    // ── Build EventEntity from parsed props ───────────────────────────────────
    private fun buildEntity(
        props      : Map<String, String>,
        params     : Map<String, String>,
        defColor   : String
    ): EventEntity? {
        val summary     = props["SUMMARY"].orEmpty().ifBlank { "Untitled" }
        val uid         = props["UID"].orEmpty().ifBlank { UUID.randomUUID().toString() }
        val description = props["DESCRIPTION"].orEmpty()
        val location    = props["LOCATION"].orEmpty()
        val rrule       = props["RRULE"].orEmpty()
        val color       = props["COLOR"].orEmpty().let { if (it.startsWith("#")) it else defColor }

        // DTSTART
        val dtStartRaw  = props["DTSTART"] ?: return null
        val dtStartParam = params["DTSTART"].orEmpty()
        val isAllDay    = !dtStartRaw.contains('T')

        val (startIso, startMillis) = parseDateTime(dtStartRaw, dtStartParam, isEndOfDay = false)
            ?: return null

        // DTEND — fall back to DURATION, or +1h for timed / +1d for all-day
        val dtEndRaw    = props["DTEND"] ?: props["DUE"]
        val dtEndParam  = params["DTEND"] ?: params["DUE"] ?: dtStartParam
        val (endIso, _) = if (dtEndRaw != null) {
            parseDateTime(dtEndRaw, dtEndParam, isEndOfDay = false) ?: (startIso to startMillis)
        } else {
            val fallbackMs = if (isAllDay) startMillis + 86_400_000L else startMillis + 3_600_000L
            val fbIso = OffsetDateTime.ofInstant(Instant.ofEpochMilli(fallbackMs), ZoneId.systemDefault())
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            fbIso to fallbackMs
        }

        // EXDATE → JSON array of ISO date strings
        val exDateJson = buildExDateJson(props["EXDATE"].orEmpty(), dtStartParam)

        // RRULE → already in "FREQ=..." format — store as-is
        return EventEntity(
            payloadId        = uid,
            title            = summary,
            description      = description,
            uiColorHex       = defColor,
            iconTag          = "",
            startTimeIso     = startIso,
            endTimeIso       = endIso,
            timezone         = extractTzId(dtStartParam)
                               ?: ZoneId.systemDefault().id,
            isAllDay         = isAllDay,
            isRecurring      = rrule.isNotEmpty(),
            startEpochMillis = startMillis,
            recurrenceRule   = rrule,
            locationName     = location,
            exceptionDates   = exDateJson
        )
    }

    // ── Date/time parser ──────────────────────────────────────────────────────
    private fun parseDateTime(
        value      : String,
        paramStr   : String,
        isEndOfDay : Boolean
    ): Pair<String, Long>? {
        val v = value.trim()
        return try {
            if (!v.contains('T')) {
                // DATE value — all-day
                val date = LocalDate.parse(v, dateFmt)
                val odt  = date.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime()
                odt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) to odt.toInstant().toEpochMilli()
            } else if (v.endsWith('Z')) {
                // UTC
                val ldt = LocalDateTime.parse(v.dropLast(1), dateTimeFmt)
                val odt = ldt.atOffset(ZoneOffset.UTC)
                odt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) to odt.toInstant().toEpochMilli()
            } else {
                // Local or TZID
                val tzId  = extractTzId(paramStr) ?: ZoneId.systemDefault().id
                val zone  = runCatching { ZoneId.of(tzId) }.getOrDefault(ZoneId.systemDefault())
                val ldt   = LocalDateTime.parse(v, dateTimeFmt)
                val zdt   = ldt.atZone(zone)
                val odt   = zdt.toOffsetDateTime()
                odt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) to odt.toInstant().toEpochMilli()
            }
        } catch (e: Exception) { null }
    }

    private fun extractTzId(paramStr: String): String? {
        val m = Regex("""TZID=([^;]+)""", RegexOption.IGNORE_CASE).find(paramStr)
        return m?.groupValues?.get(1)?.trim()
    }

    private fun buildExDateJson(exdateRaw: String, dtStartParam: String): String {
        if (exdateRaw.isBlank()) return "[]"
        val dates = exdateRaw.split(',')
            .mapNotNull { raw ->
                parseDateTime(raw.trim(), dtStartParam, false)?.let { (iso, _) ->
                    // trim to date portion for exception matching
                    "\"${iso.take(10)}\""
                }
            }
        return "[${dates.joinToString(",")}]"
    }
}
