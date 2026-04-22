package com.example.calzone.ui.event

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.dashboard.heightDp
import com.example.calzone.ui.dashboard.hourLabel
import com.example.calzone.ui.dashboard.parseEventColor
import com.example.calzone.ui.dashboard.topDp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val PREVIEW_BG      = Color(0xFF1C1C1E)
private val PREVIEW_CARD    = Color(0xFF2C2C2E)
private val PREVIEW_DIVIDER = Color(0xFF3A3A3C)
private val PREVIEW_TEXT    = Color(0xFFEEEEEE)
private val PREVIEW_DIM     = Color(0xFF8E8E93)
private val PREVIEW_ACCENT  = Color(0xFF6CB4F5)

private enum class DayPreviewTab { LIST, TIMELINE }

@Composable
fun DayPreviewSheet(
    date       : LocalDate,
    events     : List<EventEntity>,
    onDismiss  : () -> Unit,
    onGoToDay  : (LocalDate) -> Unit,
    onAddClick : () -> Unit,
    onEventTap : (EventEntity) -> Unit
) {
    val dayEvents = remember(events) {
        events.filter { !it.isDeleted }
              .sortedWith(compareBy({ it.isAllDay.not() }, { it.startEpochMillis }))
    }
    val isToday = remember(date) { date == LocalDate.now() }
    var tab     by remember { mutableStateOf(DayPreviewTab.LIST) }

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .fillMaxHeight(0.72f)
                .clip(RoundedCornerShape(24.dp))
                .background(PREVIEW_BG)
        ) {
            // ── Header: large day number + weekday ───────────────────────────
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large day number
                Text(
                    text       = date.dayOfMonth.toString(),
                    fontSize   = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color      = if (isToday) PREVIEW_ACCENT else PREVIEW_TEXT
                )
                Spacer(Modifier.width(10.dp))
                // Weekday name
                Text(
                    text       = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                    fontSize   = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color      = PREVIEW_TEXT,
                    modifier   = Modifier.weight(1f)
                )
                // Toggle view (list <-> timeline)
                IconButton(
                    onClick  = { tab = if (tab == DayPreviewTab.LIST) DayPreviewTab.TIMELINE else DayPreviewTab.LIST },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector        = if (tab == DayPreviewTab.LIST) Icons.Default.Schedule else Icons.AutoMirrored.Filled.ViewList,
                        contentDescription = "Toggle view",
                        tint               = PREVIEW_DIM,
                        modifier           = Modifier.size(20.dp)
                    )
                }
                // Close
                IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Close, "Close", tint = PREVIEW_DIM, modifier = Modifier.size(18.dp))
                }
            }

            // ── Date label + emoji sticker button ───────────────────────────
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text     = date.format(DateTimeFormatter.ofPattern("MMM d")),
                    color    = PREVIEW_DIM,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick  = { /* future: day emoji/sticker */ },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.EmojiEmotions, null,
                        tint     = PREVIEW_DIM,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(
                color     = PREVIEW_DIVIDER,
                thickness = 0.5.dp,
                modifier  = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // ── Content area ─────────────────────────────────────────────────
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    DayPreviewTab.LIST     -> DayPreviewList(dayEvents, onEventTap, onGoToDay, onDismiss)
                    DayPreviewTab.TIMELINE -> DayPreviewTimeline(date, dayEvents)
                }
            }

            HorizontalDivider(
                color     = PREVIEW_DIVIDER,
                thickness = 0.5.dp,
                modifier  = Modifier.padding(horizontal = 16.dp)
            )

            // ── "Add on MM DD" pill ──────────────────────────────────────────
            Box(
                modifier         = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(PREVIEW_CARD)
                        .clickable { onAddClick() }
                        .padding(horizontal = 28.dp, vertical = 13.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text       = "Add on ${date.format(DateTimeFormatter.ofPattern("MMM d"))}",
                        color      = PREVIEW_TEXT,
                        fontSize   = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(Icons.Default.Add, null, tint = PREVIEW_ACCENT, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ── List mode ─────────────────────────────────────────────────────────────────

@Composable
private fun DayPreviewList(
    events     : List<EventEntity>,
    onEventTap : (EventEntity) -> Unit,
    onGoToDay  : (LocalDate) -> Unit,
    onDismiss  : () -> Unit
) {
    if (events.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No events  \uD83C\uDF89", color = PREVIEW_DIM, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
        return
    }

    LazyColumn(
        modifier            = Modifier.fillMaxSize(),
        contentPadding      = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(events, key = { it.payloadId }) { ev ->
            val color = parseEventColor(ev.uiColorHex)
            val timeStr = if (ev.isAllDay) "All day" else {
                runCatching {
                    val s = OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                    val e = OffsetDateTime.parse(ev.endTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                    "${s.format(DateTimeFormatter.ofPattern("h:mm a"))} \u2013 ${e.format(DateTimeFormatter.ofPattern("h:mm a"))}"
                }.getOrDefault("")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.14f))
                    .clickable { onEventTap(ev); onDismiss() }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Colored left strip
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(color)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text       = ev.title,
                        fontSize   = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = PREVIEW_TEXT,
                        maxLines   = 1,
                        overflow   = TextOverflow.Ellipsis
                    )
                    if (timeStr.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(text = timeStr, fontSize = 12.sp, color = PREVIEW_DIM)
                    }
                    if (ev.locationName.isNotBlank()) {
                        Text(text = ev.locationName, fontSize = 11.sp, color = PREVIEW_DIM, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (ev.isRecurring) {
                    Text("\u21BB", color = PREVIEW_DIM, fontSize = 13.sp)
                }
            }
        }
    }
}

// ── Timeline mode ─────────────────────────────────────────────────────────────

@Composable
private fun DayPreviewTimeline(
    date   : LocalDate,
    events : List<EventEntity>
) {
    val allDayEvents = remember(events) { events.filter { it.isAllDay } }
    val timedEvents  = remember(events) { events.filter { !it.isAllDay } }
    val hhDp         = 52f
    val scrollState  = rememberScrollState()
    val nowHour      = remember { LocalTime.now().hour }

    // Scroll to the first event of the day; fall back to current time if no events.
    val firstEventHour = remember(timedEvents) {
        timedEvents.mapNotNull { ev ->
            runCatching {
                Instant.ofEpochMilli(ev.startEpochMillis).atZone(ZoneId.systemDefault()).hour
            }.getOrNull()
        }.minOrNull()
    }

    LaunchedEffect(Unit) {
        val targetHour = if (firstEventHour != null)
            (firstEventHour - 1).coerceAtLeast(0)
        else
            (nowHour - 1).coerceAtLeast(0)
        scrollState.scrollTo((targetHour * hhDp).roundToInt())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // All-day strip
        if (allDayEvents.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PREVIEW_CARD)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                allDayEvents.forEach { ev ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(parseEventColor(ev.uiColorHex).copy(alpha = 0.25f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(ev.title, color = PREVIEW_TEXT, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            HorizontalDivider(color = PREVIEW_DIVIDER, thickness = 0.5.dp)
        }

        // Scrollable hour grid
        Box(modifier = Modifier.weight(1f).verticalScroll(scrollState)) {
            // Hour rows background
            Column(modifier = Modifier.fillMaxWidth()) {
                repeat(24) { h ->
                    Row(
                        modifier          = Modifier.height(hhDp.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Hour label
                        Text(
                            text      = if (h == 0) "" else hourLabel(h, false),
                            color     = PREVIEW_DIM,
                            fontSize  = 10.sp,
                            textAlign = TextAlign.End,
                            modifier  = Modifier.width(44.dp).padding(end = 6.dp, top = 2.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(hhDp.dp)
                                .background(PREVIEW_DIVIDER)
                        )
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            // Events overlay
            Box(modifier = Modifier.padding(start = 50.dp).fillMaxWidth()) {
                timedEvents.forEach { ev ->
                    val topFraction  = topDp(ev, hhDp)
                    val heightFraction = heightDp(ev, hhDp).coerceAtLeast(hhDp * 0.4f)
                    val color        = parseEventColor(ev.uiColorHex)
                    Box(
                        modifier = Modifier
                            .padding(
                                start = 4.dp, end = 4.dp,
                                top   = topFraction.dp
                            )
                            .height(heightFraction.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(color.copy(alpha = 0.85f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text     = ev.title,
                            color    = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // Now-line
                val nowMinute = remember { LocalTime.now() }
                val nowTopDp = (nowMinute.hour + nowMinute.minute / 60f) * hhDp
                Box(
                    modifier = Modifier
                        .padding(top = nowTopDp.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color(0xFFE74C3C))
                )
            }
        }
    }
}