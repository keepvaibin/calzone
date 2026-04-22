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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val agBg      = Color(0xFF121212)
private val agSurface = Color(0xFF1E1E1E)
private val agText    = Color(0xFFEEEEEE)
private val agDim     = Color(0xFF888888)
private val agDivider = Color(0xFF2A2A2A)
private val agToday   = Color(0xFF4285F4)

private val timeFmt = DateTimeFormatter.ofPattern("h:mm a")
private val timeFmt24 = DateTimeFormatter.ofPattern("HH:mm")

/** Full-screen agenda view: sticky date headers + event rows in chronological order. */
@Composable
fun AgendaView(
    events     : List<EventEntity>,
    today      : LocalDate,
    onEventTap : (EventEntity) -> Unit,
    modifier   : Modifier = Modifier
) {
    val zone = ZoneId.systemDefault()

    // Build sorted date-grouped list
    val grouped: List<Pair<LocalDate, List<EventEntity>>> = events
        .filter { !it.isDeleted }
        .groupBy { event ->
            Instant.ofEpochMilli(event.startEpochMillis).atZone(zone).toLocalDate()
        }
        .entries
        .sortedBy { it.key }
        .map { it.key to it.value.sortedBy { e -> e.startEpochMillis } }

    // Scroll to today on first composition
    val listState = rememberLazyListState()
    LaunchedEffect(grouped) {
        val todayIdx = grouped.indexOfFirst { it.first >= today }
        if (todayIdx >= 0) {
            // Each date section = 1 header + N event rows; compute flat index
            var flatIdx = 0
            for (i in 0 until todayIdx) {
                flatIdx += 1 + grouped[i].second.size  // header + events
            }
            listState.animateScrollToItem(flatIdx)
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
            // Sticky date header
            stickyHeader(key = date.toString()) {
                AgendaDateHeader(date = date, today = today)
            }
            items(dayEvents, key = { it.payloadId }) { event ->
                AgendaEventRow(event = event, onTap = { onEventTap(event) })
            }
        }
        item { Spacer(Modifier.height(88.dp)) } // FAB clearance
    }
}

@Composable
private fun AgendaDateHeader(date: LocalDate, today: LocalDate) {
    val isToday = date == today
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A1A))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Day number circle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isToday) agToday else Color.Transparent)
                .width(36.dp)
                .height(36.dp)
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = if (isToday) Color.White else agText,
                fontSize = 16.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                color = if (isToday) agToday else agText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = date.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " ${date.year}",
                color = agDim,
                fontSize = 11.sp
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(agDivider))
}

@Composable
private fun AgendaEventRow(event: EventEntity, onTap: () -> Unit) {
    val color = parseEventColor(event.uiColorHex)
    val zone  = ZoneId.systemDefault()
    val startDt = Instant.ofEpochMilli(event.startEpochMillis).atZone(zone)
    val timeLabel = if (event.isAllDay) "All day"
                    else startDt.format(timeFmt)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Colored left stripe
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = event.title,
                color      = agText,
                fontSize   = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = timeLabel, color = agDim, fontSize = 12.sp)
                if (event.locationName.isNotBlank()) {
                    Text(" · ", color = agDim, fontSize = 12.sp)
                    Text(
                        text     = event.locationName,
                        color    = agDim,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (event.isRecurring) {
            Text("↻", color = agDim, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).padding(start = 32.dp).background(agDivider))
}
