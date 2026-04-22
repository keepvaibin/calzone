package com.example.calzone.ui.event

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.rrule.DaySpec
import com.example.calzone.data.rrule.RruleBuilder
import com.example.calzone.data.rrule.RruleExpander
import com.example.calzone.data.rrule.RruleFreq
import com.example.calzone.data.rrule.RruleParser
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dlgBg     = Color(0xFF1E1E1E)
private val dlgText   = Color(0xFFEEEEEE)
private val dlgDim    = Color(0xFF888888)
private val dlgAccent = Color(0xFF4285F4)
private val dlgChip   = Color(0xFF2A2A2A)

/**
 * Full recurrence configuration dialog.
 *
 * On confirm, calls [onConfirm] with the resulting RRULE string.
 * Pass the current rrule string in [initialRrule] to pre-populate fields (for editing).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecurrenceDialog(
    initialRrule: String = "",
    dtStart     : LocalDate = LocalDate.now(),
    onConfirm   : (rrule: String) -> Unit,
    onDismiss   : () -> Unit
) {
    // ── Parse initial state ────────────────────────────────────────────────────
    val parsed = remember(initialRrule) { RruleParser.parse(initialRrule) }

    var freq     by remember { mutableStateOf(parsed?.freq ?: RruleFreq.WEEKLY) }
    var interval by remember { mutableStateOf((parsed?.interval ?: 1).toString()) }
    // Weekly selected days
    var byDays   by remember { mutableStateOf(
        if (parsed?.byDay?.isNotEmpty() == true)
            parsed.byDay.map { it.dayOfWeek }.toSet()
        else setOf(dtStart.dayOfWeek)
    )}
    // Monthly mode: "byMonthDay" or "bySetPos"
    var monthlyMode by remember { mutableStateOf(
        if (parsed?.bySetPos?.isNotEmpty() == true) "bySetPos" else "byMonthDay"
    )}
    // End condition: "never", "count", "until"
    var endMode  by remember { mutableStateOf(
        when {
            parsed?.count != null -> "count"
            parsed?.until != null -> "until"
            else                  -> "never"
        }
    )}
    var countStr by remember { mutableStateOf((parsed?.count ?: 10).toString()) }
    var untilStr by remember { mutableStateOf(parsed?.until ?: dtStart.plusMonths(3)
        .format(DateTimeFormatter.ofPattern("yyyyMMdd"))) }
    var showUntilDatePicker by remember { mutableStateOf(false) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(dlgBg)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Custom Recurrence", color = dlgText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)

            // ── Frequency ────────────────────────────────────────────────────
            SectionLabel("Frequency")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RruleFreq.entries.forEach { f ->
                    FilterChip(
                        selected = freq == f,
                        onClick  = { freq = f },
                        label    = { Text(f.name[0] + f.name.drop(1).lowercase()) },
                        colors   = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = dlgAccent,
                            selectedLabelColor     = Color.White,
                            containerColor         = dlgChip,
                            labelColor             = dlgDim
                        )
                    )
                }
            }

            // ── Interval ─────────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Every", color = dlgDim, fontSize = 13.sp)
                OutlinedTextField(
                    value         = interval,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 2) interval = it },
                    modifier      = Modifier.width(64.dp),
                    singleLine    = true,
                    colors        = OutlinedTextFieldDefaults.colors(
                        focusedTextColor   = dlgText, unfocusedTextColor = dlgText,
                        focusedBorderColor = dlgAccent, unfocusedBorderColor = dlgDim
                    )
                )
                Text(freq.name.lowercase() + if ((interval.toIntOrNull() ?: 1) > 1) "s" else "", color = dlgDim, fontSize = 13.sp)
            }

            // ── Weekly: day picker ────────────────────────────────────────────
            if (freq == RruleFreq.WEEKLY) {
                SectionLabel("Repeat on")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { dow ->
                        val selected = dow in byDays
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) dlgAccent else dlgChip)
                                .clickable {
                                    byDays = if (selected && byDays.size > 1) byDays - dow
                                             else byDays + dow
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(dow.name.take(2), color = if (selected) Color.White else dlgDim, fontSize = 12.sp)
                        }
                    }
                }
            }

            // ── Monthly mode ─────────────────────────────────────────────────
            if (freq == RruleFreq.MONTHLY) {
                SectionLabel("Repeat by")
                listOf("byMonthDay" to "Day of month (e.g. the ${dtStart.dayOfMonth}th)",
                       "bySetPos"   to "Day of week (e.g. ${nthWeekdayLabel(dtStart)})")
                    .forEach { (mode, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { monthlyMode = mode },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = monthlyMode == mode,
                                onClick  = { monthlyMode = mode },
                                colors   = RadioButtonDefaults.colors(selectedColor = dlgAccent)
                            )
                            Text(label, color = dlgText, fontSize = 13.sp)
                        }
                    }
            }

            // ── End condition ─────────────────────────────────────────────────
            SectionLabel("Ends")
            listOf("never" to "Never", "count" to "After N occurrences", "until" to "On date")
                .forEach { (mode, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { endMode = mode },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = endMode == mode,
                            onClick  = { endMode = mode },
                            colors   = RadioButtonDefaults.colors(selectedColor = dlgAccent)
                        )
                        Text(label, color = dlgText, fontSize = 13.sp)
                        if (mode == "count" && endMode == "count") {
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value         = countStr,
                                onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 3) countStr = it },
                                modifier      = Modifier.width(72.dp),
                                singleLine    = true,
                                colors        = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = dlgText, unfocusedTextColor = dlgText,
                                    focusedBorderColor = dlgAccent, unfocusedBorderColor = dlgDim
                                )
                            )
                        }
                        if (mode == "until" && endMode == "until") {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(dlgChip)
                                    .clickable { showUntilDatePicker = true }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = runCatching {
                                        LocalDate.parse(untilStr, DateTimeFormatter.ofPattern("yyyyMMdd"))
                                            .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
                                    }.getOrDefault(untilStr),
                                    color    = dlgAccent,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

            // ── Preview ───────────────────────────────────────────────────────
            val preview = buildPreview(dtStart, freq, interval, byDays, monthlyMode, endMode, countStr, untilStr)
            if (preview.isNotBlank()) {
                SectionLabel("Next 5 occurrences")
                Text(preview, color = dlgAccent, fontSize = 12.sp)
            }

            // ── Actions ───────────────────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = dlgDim) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val rrule = buildRrule(freq, interval, byDays, monthlyMode, dtStart, endMode, countStr, untilStr)
                        onConfirm(rrule)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = dlgAccent)
                ) { Text("Done") }
            }
        }
    }

    // DatePickerDialog for "On date" end condition (outside BasicAlertDialog)
    if (showUntilDatePicker) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = runCatching {
                LocalDate.parse(untilStr, DateTimeFormatter.ofPattern("yyyyMMdd"))
                    .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showUntilDatePicker = false },
            confirmButton    = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { ms ->
                        untilStr = Instant.ofEpochMilli(ms)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                    }
                    showUntilDatePicker = false
                }) { Text("OK", color = dlgAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showUntilDatePicker = false }) {
                    Text("Cancel", color = dlgDim)
                }
            }
        ) { DatePicker(state = dpState) }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = dlgDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp))
}

private fun nthWeekdayLabel(date: LocalDate): String {
    val nth = ((date.dayOfMonth - 1) / 7) + 1
    val dow = date.dayOfWeek.name[0] + date.dayOfWeek.name.drop(1).lowercase()
    return "${nth}th $dow"
}

private fun buildRrule(
    freq      : RruleFreq,
    intervalS : String,
    byDays    : Set<DayOfWeek>,
    monthlyMode: String,
    dtStart   : LocalDate,
    endMode   : String,
    countStr  : String,
    untilStr  : String
): String {
    val interval = intervalS.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val count = if (endMode == "count") countStr.toIntOrNull() else null
    val until = if (endMode == "until") runCatching {
        LocalDate.parse(untilStr, DateTimeFormatter.ofPattern("yyyyMMdd"))
    }.getOrNull() else null

    val byDay: List<DaySpec>
    val bySetPos: List<Int>
    val byMonthDay: List<Int>

    when {
        freq == RruleFreq.WEEKLY -> {
            byDay      = byDays.map { DaySpec(it) }
            bySetPos   = emptyList()
            byMonthDay = emptyList()
        }
        freq == RruleFreq.MONTHLY && monthlyMode == "bySetPos" -> {
            val nth    = ((dtStart.dayOfMonth - 1) / 7) + 1
            byDay      = listOf(DaySpec(dtStart.dayOfWeek))
            bySetPos   = listOf(nth)
            byMonthDay = emptyList()
        }
        freq == RruleFreq.MONTHLY -> {
            byDay      = emptyList()
            bySetPos   = emptyList()
            byMonthDay = listOf(dtStart.dayOfMonth)
        }
        else -> {
            byDay = emptyList(); bySetPos = emptyList(); byMonthDay = emptyList()
        }
    }

    return RruleBuilder.build(
        freq       = freq,
        interval   = interval,
        byDay      = byDay,
        bySetPos   = bySetPos,
        byMonthDay = byMonthDay,
        count      = count,
        until      = until
    )
}

private fun buildPreview(
    dtStart    : LocalDate,
    freq       : RruleFreq,
    intervalS  : String,
    byDays     : Set<DayOfWeek>,
    monthlyMode: String,
    endMode    : String,
    countStr   : String,
    untilStr   : String
): String {
    val rrule = buildRrule(freq, intervalS, byDays, monthlyMode, dtStart, endMode, countStr, untilStr)
    if (rrule.isBlank()) return ""
    val parsed = RruleParser.parse(rrule) ?: return ""
    val preview = runCatching {
        RruleExpander.expand(parsed, dtStart, dtStart, dtStart.plusYears(2))
            .take(5)
            .joinToString("  ·  ") { it.format(DateTimeFormatter.ofPattern("MMM d")) }
    }.getOrDefault("")
    return preview
}
