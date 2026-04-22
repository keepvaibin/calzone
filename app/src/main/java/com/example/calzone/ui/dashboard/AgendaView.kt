package com.example.calzone.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.viewmodel.ExpandedEventItem
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private var agBg      by mutableStateOf(Color(0xFF000000))
private var agText    by mutableStateOf(Color(0xFFFFFFFF))
private var agDim     by mutableStateOf(Color(0xFF8E8E93))
private var agDivider by mutableStateOf(Color(0xFF1C1C1E))
private var agToday   by mutableStateOf(Color(0xFF6CB4F5))
private var agHeader  by mutableStateOf(Color(0xFF0A0A0A))

private val timeFmt12 = DateTimeFormatter.ofPattern("h:mm a")

/** Full-screen agenda view matching Samsung One UI style */
@Composable
fun AgendaView(
    events              : Map<LocalDate, List<ExpandedEventItem>>,
    today               : LocalDate,
    themeMode           : String = "OLED",
    onEventTap          : (EventEntity) -> Unit,
    onVisibleDateChange : (LocalDate) -> Unit = {},
    modifier            : Modifier = Modifier
) {
    when (themeMode) {
        "LIGHT" -> {
            agBg = Color(0xFFFAFAFA)
            agHeader = Color(0xFFF2F2F7)
            agText = Color(0xFF1C1C1E)
            agDim = Color(0xFF6C6C70)
            agDivider = Color(0xFFD1D1D6)
            agToday = Color(0xFF4B9DFF)
        }
        "DARK" -> {
            agBg = Color(0xFF1C1C1E)
            agHeader = Color(0xFF2C2C2E)
            agText = Color(0xFFFFFFFF)
            agDim = Color(0xFF8E8E93)
            agDivider = Color(0xFF48484A)
            agToday = Color(0xFF6CB4F5)
        }
        else -> {
            agBg = Color(0xFF000000)
            agHeader = Color(0xFF0A0A0A)
            agText = Color(0xFFFFFFFF)
            agDim = Color(0xFF8E8E93)
            agDivider = Color(0xFF1C1C1E)
            agToday = Color(0xFF6CB4F5)
        }
    }

    // Build grouped structure: list of (date, [events])
    val grouped: List<Pair<LocalDate, List<EventEntity>>> = events
        .entries
        .sortedBy { it.key }
        .map { (date, items) ->
            date to items
                .sortedWith(compareBy({ it.event.isAllDay.not() }, { it.event.startEpochMillis }))
                .map { it.event }
                .filter { !it.isDeleted }
        }
        .filter { it.second.isNotEmpty() }

    val listState = rememberLazyListState()

    // Scroll to today (or nearest future date) on first composition
    LaunchedEffect(grouped) {
        val todayIdx = grouped.indexOfFirst { it.first >= today }
        if (todayIdx >= 0) {
            var flatIdx = 0
            for (i in 0 until todayIdx) {
                flatIdx += 1 + grouped[i].second.size
            }
            listState.animateScrollToItem(flatIdx)
        }
    }

    // Report the topmost visible date for the "Add on" button
    LaunchedEffect(listState.firstVisibleItemIndex) {
        var flatIdx = 0
        for ((date, events) in grouped) {
            flatIdx += 1 + events.size
            if (listState.firstVisibleItemIndex < flatIdx) {
                onVisibleDateChange(date)
                break
            }
        }
    }

    if (grouped.isEmpty()) {
        Box(modifier = modifier.fillMaxSize().background(agBg), contentAlignment = Alignment.Center) {
            Text("No events. Enjoy your day!", color = agDim, fontSize = 15.sp)
        }
        return
    }

    LazyColumn(
        state    = listState,
        modifier = modifier.fillMaxSize().background(agBg)
    ) {
        for ((date, dayEvents) in grouped) {
            stickyHeader(key = "h_${date}") {
                AgendaDateHeader(date = date, today = today)
            }
            items(dayEvents, key = { "${date}_${it.payloadId}" }) { event ->
                AgendaEventRow(event = event, onTap = { onEventTap(event) })
            }
        }
        item { Spacer(Modifier.height(100.dp)) }
    }
}

@Composable
private fun AgendaDateHeader(date: LocalDate, today: LocalDate) {
    val isToday = date == today
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(agHeader)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Day number — circle for today
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (isToday) agToday else Color.Transparent)
        ) {
            Text(
                text       = date.dayOfMonth.toString(),
                color      = if (isToday) Color.White else agText,
                fontSize   = 17.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text       = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                color      = if (isToday) agToday else agText,
                fontSize   = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text     = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " ${date.year}",
                color    = agDim,
                fontSize = 12.sp
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(0.5.dp).background(agDivider))
}

@Composable
private fun AgendaEventRow(event: EventEntity, onTap: () -> Unit) {
    val accentColor = parseEventColor(event.uiColorHex)

    val timeLabel = when {
        event.isAllDay -> "All day"
        else -> runCatching {
            OffsetDateTime.parse(event.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                .format(timeFmt12)
        }.getOrDefault("")
    }
    val endLabel = if (!event.isAllDay) {
        runCatching {
            OffsetDateTime.parse(event.endTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                .format(timeFmt12)
        }.getOrDefault("")
    } else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Time column — fixed width, right-aligned like Samsung
        Column(
            modifier           = Modifier.width(56.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text       = timeLabel,
                color      = agDim,
                fontSize   = 12.sp,
                fontWeight = FontWeight.Normal,
                maxLines   = 1
            )
            if (endLabel.isNotEmpty()) {
                Text(
                    text     = endLabel,
                    color    = agDim.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        // Colored accent bar
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(accentColor)
        )

        Spacer(Modifier.width(10.dp))

        // Title + location
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = event.title,
                color      = agText,
                fontSize   = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis
            )
            val sub = buildString {
                if (!event.isAllDay && timeLabel.isNotEmpty() && endLabel.isNotEmpty()) {
                    append("$timeLabel - $endLabel")
                }
                if (event.locationName.isNotBlank()) {
                    if (isNotEmpty()) append("  ")
                    append(event.locationName)
                }
            }
            if (sub.isNotEmpty()) {
                Text(
                    text     = sub,
                    color    = agDim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Recurrence indicator
        if (event.isRecurring) {
            Text("↻", color = agDim, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
        }
    }
    Box(
        Modifier.fillMaxWidth().height(0.5.dp)
            .padding(start = 82.dp)
            .background(agDivider)
    )
}