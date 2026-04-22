package com.example.calzone.ui.event

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.dashboard.parseEventColor
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

private val PREVIEW_BG      = Color(0xFF1A1A1A)
private val PREVIEW_DIVIDER = Color(0xFF282828)
private val PREVIEW_TEXT    = Color(0xFFEEEEEE)
private val PREVIEW_DIM     = Color(0xFF888888)
private val PREVIEW_ACCENT  = Color(0xFF4285F4)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPreviewSheet(
    date       : LocalDate,
    events     : List<EventEntity>,
    onDismiss  : () -> Unit,
    onGoToDay  : (LocalDate) -> Unit,
    onEventTap : (EventEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val dayEvents  = remember(events, date) {
        events.filter { ev ->
            runCatching {
                OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                    .toLocalDate() == date
            }.getOrDefault(false)
        }.sortedBy { it.startEpochMillis }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = PREVIEW_BG,
        contentColor     = PREVIEW_TEXT,
        dragHandle = {
            Box(
                modifier = Modifier.padding(vertical = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF444444))
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {

            // ── Header ───────────────────────────────────────────────────────
            Row(
                modifier          = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text       = date.format(DateTimeFormatter.ofPattern("EEEE")),
                        fontSize   = 12.sp,
                        color      = PREVIEW_DIM
                    )
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Circled day number à la Samsung
                        val isToday = date == LocalDate.now()
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(36.dp).clip(CircleShape)
                                .background(if (isToday) PREVIEW_ACCENT else Color.Transparent)
                        ) {
                            Text(
                                text       = date.dayOfMonth.toString(),
                                fontSize   = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color      = if (isToday) Color.White else PREVIEW_TEXT
                            )
                        }
                        Text(
                            text       = date.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                            fontSize   = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color      = PREVIEW_TEXT
                        )
                    }
                }
                TextButton(onClick = { onGoToDay(date); onDismiss() }) {
                    Text("Day view", color = PREVIEW_ACCENT, fontSize = 13.sp)
                }
            }

            HorizontalDivider(color = PREVIEW_DIVIDER, thickness = 0.5.dp)

            // ── Event list ────────────────────────────────────────────────────
            if (dayEvents.isEmpty()) {
                Box(
                    modifier         = Modifier.fillMaxWidth().height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No events", fontSize = 14.sp, color = PREVIEW_DIM)
                }
            } else {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    dayEvents.forEach { ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onEventTap(ev); onDismiss() }
                                .padding(horizontal = 20.dp, vertical = 11.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Color accent bar
                            Box(
                                modifier = Modifier.size(width = 3.dp, height = 38.dp)
                                    .background(
                                        parseEventColor(ev.uiColorHex),
                                        RoundedCornerShape(1.5.dp)
                                    )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text       = ev.title,
                                    fontSize   = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color      = PREVIEW_TEXT
                                )
                                val timeStr = if (ev.isAllDay) "All day" else {
                                    runCatching {
                                        val s = OffsetDateTime.parse(
                                            ev.startTimeIso,
                                            DateTimeFormatter.ISO_OFFSET_DATE_TIME
                                        )
                                        val e = OffsetDateTime.parse(
                                            ev.endTimeIso,
                                            DateTimeFormatter.ISO_OFFSET_DATE_TIME
                                        )
                                        "${s.format(DateTimeFormatter.ofPattern("h:mm a"))} – ${e.format(DateTimeFormatter.ofPattern("h:mm a"))}"
                                    }.getOrDefault("")
                                }
                                if (timeStr.isNotEmpty()) {
                                    Text(
                                        text     = timeStr,
                                        fontSize = 12.sp,
                                        color    = PREVIEW_DIM
                                    )
                                }
                            }
                            // Event color dot
                            Box(
                                modifier = Modifier.size(8.dp).clip(CircleShape)
                                    .background(parseEventColor(ev.uiColorHex))
                            )
                        }
                        HorizontalDivider(
                            color     = PREVIEW_DIVIDER,
                            thickness = 0.5.dp,
                            modifier  = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
