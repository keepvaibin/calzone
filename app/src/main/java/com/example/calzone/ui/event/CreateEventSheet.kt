package com.example.calzone.ui.event

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.nlp.NlpParser
import com.example.calzone.ui.dashboard.EVENT_PALETTE
import com.example.calzone.ui.dashboard.parseEventColor
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

// ─── Design tokens (mirror CalzoneDashboard) ─────────────────────────────────

private val BG       = Color(0xFF1A1A1A)
private val SURFACE  = Color(0xFF242424)
private val DIVIDER  = Color(0xFF2A2A2A)
private val TEXT     = Color(0xFFEEEEEE)
private val TEXT_DIM = Color(0xFF888888)
private val ACCENT   = Color(0xFF4285F4)

private val DATE_FMT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
private val TIME_FMT_12 = DateTimeFormatter.ofPattern("h:mm a")
private val TIME_FMT_24 = DateTimeFormatter.ofPattern("HH:mm")

private val REMINDER_OPTIONS = listOf(
    null    to "No reminder",
    0       to "At event time",
    5       to "5 minutes before",
    15      to "15 minutes before",
    30      to "30 minutes before",
    60      to "1 hour before",
    1440    to "1 day before"
)

// ─── CreateEventSheet ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventSheet(
    initialDate : LocalDate,
    onDismiss   : () -> Unit,
    onSave      : (
        title         : String,
        description   : String,
        colorHex      : String,
        startMillis   : Long,
        endMillis     : Long,
        isAllDay      : Boolean,
        reminderMins  : Int?,
        recurrenceRule: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // ── Form state ────────────────────────────────────────────────────────────
    var nlpInput    by remember { mutableStateOf("") }
    var title       by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedSticker by remember { mutableStateOf("") }
    var showStickerPicker by remember { mutableStateOf(false) }
    var isAllDay    by remember { mutableStateOf(false) }
    var colorHex    by remember { mutableStateOf(EVENT_PALETTE[0]) }
    var reminderIdx by remember { mutableIntStateOf(4) }  // 30 min default
    var recurrenceRule    by remember { mutableStateOf("") }
    var showRecurrencePicker by remember { mutableStateOf(false) }

    val zone         = remember { ZoneId.systemDefault() }
    val initStart    = remember { ZonedDateTime.of(initialDate, LocalTime.now().withSecond(0).withNano(0).plusHours(1).withMinute(0), zone) }
    var startMillis  by remember { mutableLongStateOf(initStart.toInstant().toEpochMilli()) }
    var endMillis    by remember { mutableLongStateOf(initStart.plusHours(1).toInstant().toEpochMilli()) }

    // ── Dialog visibility ─────────────────────────────────────────────────────
    var showStartDatePicker  by remember { mutableStateOf(false) }
    var showStartTimePicker  by remember { mutableStateOf(false) }
    var showEndDatePicker    by remember { mutableStateOf(false) }
    var showEndTimePicker    by remember { mutableStateOf(false) }
    var showReminderPicker   by remember { mutableStateOf(false) }
    var showRecurrenceDialog by remember { mutableStateOf(false) }
    var showCustomRecurrence by remember { mutableStateOf(false) }

    // Derived display values
    val startZdt    = remember(startMillis) { Instant.ofEpochMilli(startMillis).atZone(zone) }
    val endZdt      = remember(endMillis)   { Instant.ofEpochMilli(endMillis).atZone(zone) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = BG,
        contentColor     = TEXT,
        dragHandle       = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            // ── Header ───────────────────────────────────────────────────────
            Row(
                modifier          = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Cancel", tint = TEXT_DIM)
                }
                Text(
                    text       = "New event",
                    fontSize   = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier   = Modifier.weight(1f).padding(horizontal = 8.dp),
                    color      = TEXT
                )
                TextButton(
                    onClick  = {
                        if (title.isNotBlank()) {
                            onSave(
                                title,
                                description,
                                colorHex,
                                startMillis,
                                endMillis,
                                isAllDay,
                                REMINDER_OPTIONS[reminderIdx].first,
                                recurrenceRule
                            )
                        }
                    },
                    enabled = title.isNotBlank()
                ) {
                    Text("Save", color = if (title.isNotBlank()) ACCENT else TEXT_DIM, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── NLP Quick-add ─────────────────────────────────────────────────
            OutlinedTextField(
                value         = nlpInput,
                onValueChange = { nlpInput = it },
                placeholder   = { Text("Quick add: \"Meeting Friday 3pm\"", color = TEXT_DIM) },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors        = outlinedFieldColors(),
                textStyle     = androidx.compose.ui.text.TextStyle(color = TEXT, fontSize = 14.sp),
                shape         = RoundedCornerShape(8.dp),
                trailingIcon  = {
                    if (nlpInput.isNotBlank()) {
                        TextButton(onClick = {
                            val result = NlpParser.parse(nlpInput)
                            if (result.title.isNotBlank()) title = result.title
                            result.date?.let { date ->
                                val zdt = date.atTime(
                                    result.startTime ?: LocalTime.of(9, 0)
                                ).atZone(zone)
                                startMillis = zdt.toInstant().toEpochMilli()
                                endMillis = (result.endTime?.let { date.atTime(it).atZone(zone).toInstant().toEpochMilli() }
                                    ?: (startMillis + 3_600_000L))
                            }
                            nlpInput = ""
                        }) { Text("Parse", color = ACCENT, fontSize = 12.sp) }
                    }
                }
            )

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── Title ────────────────────────────────────────────────────────
            OutlinedTextField(
                value         = title,
                onValueChange = { title = it },
                placeholder   = { Text("Add title", color = TEXT_DIM) },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                colors        = outlinedFieldColors(),
                textStyle     = androidx.compose.ui.text.TextStyle(color = TEXT, fontSize = 18.sp),
                shape         = RoundedCornerShape(8.dp)
            )

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── All-day toggle ───────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AccessTime, null, tint = TEXT_DIM, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text("All day", fontSize = 14.sp, color = TEXT, modifier = Modifier.weight(1f))
                Switch(
                    checked         = isAllDay,
                    onCheckedChange = { isAllDay = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor   = Color.White,
                        checkedTrackColor   = ACCENT,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = DIVIDER
                    )
                )
            }

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── Start date/time ──────────────────────────────────────────────
            DateTimeRow(
                label     = "Starts",
                date      = startZdt.toLocalDate(),
                time      = startZdt.toLocalTime(),
                isAllDay  = isAllDay,
                onDateTap = { showStartDatePicker = true },
                onTimeTap = { showStartTimePicker = true }
            )

            // ── End date/time ────────────────────────────────────────────────
            DateTimeRow(
                label     = "Ends",
                date      = endZdt.toLocalDate(),
                time      = endZdt.toLocalTime(),
                isAllDay  = isAllDay,
                onDateTap = { showEndDatePicker = true },
                onTimeTap = { showEndTimePicker = true }
            )

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── Description ──────────────────────────────────────────────────
            OutlinedTextField(
                value         = description,
                onValueChange = { description = it },
                placeholder   = { Text("Add description", color = TEXT_DIM) },
                modifier      = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                colors        = outlinedFieldColors(),
                textStyle     = androidx.compose.ui.text.TextStyle(color = TEXT, fontSize = 14.sp),
                shape         = RoundedCornerShape(8.dp),
                minLines      = 2
            )

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── Reminder ─────────────────────────────────────────────────────
            FormRow(
                icon    = Icons.Default.NotificationsNone,
                label   = REMINDER_OPTIONS[reminderIdx].second,
                onClick = { showReminderPicker = true }
            )

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── Recurrence ───────────────────────────────────────────────────
            val recurrenceLabel = when (recurrenceRule) {
                "FREQ=DAILY"   -> "Daily"
                "FREQ=WEEKLY"  -> "Weekly"
                "FREQ=MONTHLY" -> "Monthly"
                "FREQ=YEARLY"  -> "Yearly"
                ""             -> "Does not repeat"
                else           -> recurrenceRule
            }
            FormRow(
                icon    = Icons.Default.Repeat,
                label   = recurrenceLabel,
                onClick = { showRecurrenceDialog = true }
            )

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── Sticker picker ────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sticker", fontSize = 13.sp, color = TEXT_DIM, modifier = Modifier.width(50.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SURFACE)
                        .clickable { showStickerPicker = true }
                ) {
                    Text(
                        text = selectedSticker.ifBlank { "+" },
                        fontSize = if (selectedSticker.isNotBlank()) 22.sp else 20.sp,
                        color = if (selectedSticker.isBlank()) TEXT_DIM else Color.Unspecified
                    )
                }
                if (selectedSticker.isNotBlank()) {
                    TextButton(onClick = { selectedSticker = "" }) {
                        Text("Clear", color = TEXT_DIM, fontSize = 12.sp)
                    }
                }
            }

            HorizontalDivider(color = DIVIDER, thickness = 0.5.dp)

            // ── Color picker ─────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text("Color", fontSize = 13.sp, color = TEXT_DIM, modifier = Modifier.width(50.dp))
                EVENT_PALETTE.forEach { hex ->
                    val selected = hex == colorHex
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(parseEventColor(hex))
                            .then(if (selected) Modifier.border(2.5.dp, Color.White, CircleShape) else Modifier)
                            .clickable { colorHex = hex }
                    ) {
                        if (selected) {
                            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // ── Date/Time picker dialogs ──────────────────────────────────────────────

    if (showStartDatePicker) {
        CalDatePickerDialog(
            initialMillis = startMillis,
            onConfirm     = { ms ->
                val newDate  = Instant.ofEpochMilli(ms).atZone(zone)
                val oldStart = Instant.ofEpochMilli(startMillis).atZone(zone)
                val delta    = ms - oldStart.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
                startMillis  = oldStart.with(newDate.toLocalDate()).toInstant().toEpochMilli()
                showStartDatePicker = false
            },
            onDismiss     = { showStartDatePicker = false }
        )
    }

    if (showStartTimePicker) {
        val startZdtNow = Instant.ofEpochMilli(startMillis).atZone(zone)
        CalTimePickerDialog(
            initialHour   = startZdtNow.hour,
            initialMinute = startZdtNow.minute,
            onConfirm     = { h, m ->
                val zdt     = Instant.ofEpochMilli(startMillis).atZone(zone)
                startMillis = zdt.withHour(h).withMinute(m).withSecond(0).toInstant().toEpochMilli()
                // Ensure end >= start
                if (endMillis < startMillis) endMillis = startMillis + 3_600_000L
                showStartTimePicker = false
            },
            onDismiss     = { showStartTimePicker = false }
        )
    }

    if (showEndDatePicker) {
        CalDatePickerDialog(
            initialMillis = endMillis,
            onConfirm     = { ms ->
                val newDate = Instant.ofEpochMilli(ms).atZone(zone)
                val oldEnd  = Instant.ofEpochMilli(endMillis).atZone(zone)
                endMillis   = oldEnd.with(newDate.toLocalDate()).toInstant().toEpochMilli()
                if (endMillis < startMillis) endMillis = startMillis + 3_600_000L
                showEndDatePicker = false
            },
            onDismiss     = { showEndDatePicker = false }
        )
    }

    if (showEndTimePicker) {
        val endZdtNow = Instant.ofEpochMilli(endMillis).atZone(zone)
        CalTimePickerDialog(
            initialHour   = endZdtNow.hour,
            initialMinute = endZdtNow.minute,
            onConfirm     = { h, m ->
                val zdt   = Instant.ofEpochMilli(endMillis).atZone(zone)
                endMillis = zdt.withHour(h).withMinute(m).withSecond(0).toInstant().toEpochMilli()
                if (endMillis < startMillis) endMillis = startMillis + 3_600_000L
                showEndTimePicker = false
            },
            onDismiss     = { showEndTimePicker = false }
        )
    }

    if (showReminderPicker) {
        ReminderPickerDialog(
            options      = REMINDER_OPTIONS,
            selectedIdx  = reminderIdx,
            onSelect     = { reminderIdx = it; showReminderPicker = false },
            onDismiss    = { showReminderPicker = false }
        )
    }

    if (showRecurrenceDialog) {
        RecurrencePickerDialog(
            current        = recurrenceRule,
            onSelect       = { recurrenceRule = it; showRecurrenceDialog = false },
            onCustom       = { showRecurrenceDialog = false; showCustomRecurrence = true },
            onDismiss      = { showRecurrenceDialog = false }
        )
    }

    if (showCustomRecurrence) {
        com.example.calzone.ui.event.RecurrenceDialog(
            initialRrule = recurrenceRule,
            dtStart      = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate(),
            onConfirm    = { rrule -> recurrenceRule = rrule; showCustomRecurrence = false },
            onDismiss    = { showCustomRecurrence = false }
        )
    }

    if (showStickerPicker) {
        StickerPickerSheet(
            currentSticker = selectedSticker,
            onSelect       = { selectedSticker = it },
            onDismiss      = { showStickerPicker = false }
        )
    }
}

// ─── Recurrence picker dialog ─────────────────────────────────────────────────

@Composable
private fun RecurrencePickerDialog(
    current   : String,
    onSelect  : (String) -> Unit,
    onCustom  : () -> Unit,
    onDismiss : () -> Unit
) {
    val options = listOf(
        ""              to "Does not repeat",
        "FREQ=DAILY"    to "Daily",
        "FREQ=WEEKLY"   to "Weekly",
        "FREQ=MONTHLY"  to "Monthly",
        "FREQ=YEARLY"   to "Yearly",
        "CUSTOM"        to "Custom…"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title            = { Text("Repeat", color = TEXT) },
        containerColor   = Color(0xFF1E1E1E),
        textContentColor = TEXT,
        text = {
            Column {
                options.forEach { (rule, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (rule == "CUSTOM") onCustom() else onSelect(rule)
                        }.padding(vertical = 12.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape)
                                .border(2.dp, if (rule == current) ACCENT else DIVIDER, CircleShape)
                                .background(if (rule == current) ACCENT else Color.Transparent)
                        )
                        Text(label, fontSize = 14.sp, color = TEXT)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ─── Sub-components ───────────────────────────────────────────────────────────

@Composable
private fun DateTimeRow(
    label     : String,
    date      : LocalDate,
    time      : LocalTime,
    isAllDay  : Boolean,
    onDateTap : () -> Unit,
    onTimeTap : () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text     = label,
            fontSize = 13.sp,
            color    = TEXT_DIM,
            modifier = Modifier.width(50.dp)
        )
        Text(
            text     = date.format(DATE_FMT),
            fontSize = 14.sp,
            color    = ACCENT,
            modifier = Modifier.clickable(onClick = onDateTap)
        )
        if (!isAllDay) {
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text     = time.format(TIME_FMT_12),
                fontSize = 14.sp,
                color    = ACCENT,
                modifier = Modifier.clickable(onClick = onTimeTap)
            )
        }
    }
}

@Composable
private fun FormRow(
    icon    : ImageVector,
    label   : String,
    onClick : () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, null, tint = TEXT_DIM, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 14.sp, color = TEXT)
    }
}

// ─── Date picker dialog ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalDatePickerDialog(
    initialMillis : Long,
    onConfirm     : (Long) -> Unit,
    onDismiss     : () -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton    = {
            TextButton(onClick = { state.selectedDateMillis?.let { onConfirm(it) } ?: onDismiss() }) {
                Text("OK")
            }
        },
        dismissButton    = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = state)
    }
}

// ─── Time picker dialog ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalTimePickerDialog(
    initialHour   : Int,
    initialMinute : Int,
    onConfirm     : (Int, Int) -> Unit,
    onDismiss     : () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour   = initialHour,
        initialMinute = initialMinute,
        is24Hour      = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title            = { Text("Select time") },
        text             = { TimePicker(state = state) },
        confirmButton    = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("OK") } },
        dismissButton    = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor   = Color(0xFF1E1E1E),
        textContentColor = TEXT
    )
}

// ─── Reminder picker ──────────────────────────────────────────────────────────

@Composable
private fun ReminderPickerDialog(
    options     : List<Pair<Int?, String>>,
    selectedIdx : Int,
    onSelect    : (Int) -> Unit,
    onDismiss   : () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title            = { Text("Reminder", color = TEXT) },
        containerColor   = Color(0xFF1E1E1E),
        textContentColor = TEXT,
        text = {
            Column {
                options.forEachIndexed { idx, (_, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(idx) }
                            .padding(vertical = 12.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape)
                                .border(2.dp, if (idx == selectedIdx) ACCENT else DIVIDER, CircleShape)
                                .background(if (idx == selectedIdx) ACCENT else Color.Transparent)
                        )
                        Text(label, fontSize = 14.sp, color = TEXT)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ─── TextField colors ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun outlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = ACCENT,
    unfocusedBorderColor = DIVIDER,
    focusedLabelColor    = ACCENT,
    unfocusedLabelColor  = TEXT_DIM,
    focusedTextColor     = TEXT,
    unfocusedTextColor   = TEXT,
    cursorColor          = ACCENT
)
