package com.example.calzone.ui.foldable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.EventEntity
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

// ─── Cover screen colour tokens (intentionally distinct from main dashboard) ──
private val CoverBg      = Color(0xFF000000)
private val CoverText    = Color(0xFFFFFFFF)
private val CoverTextDim = Color(0xFFAAAAAA)
private val CoverAccent  = Color(0xFF6CB4F5)  // Samsung Blue
private val CoverCard    = Color(0xFF1A1A1A)

/**
 * Compact calendar widget for Samsung Galaxy Z Flip / Z Fold outer cover screens.
 *
 * Designed for very small displays (≈ 260 dp wide × 512 dp tall on Z Flip,
 * ≈ 270 dp wide on Z Fold outer bar). Shows:
 *  - Large bold date (day of week + day number + month)
 *  - Up to 4 upcoming events for today with color strip + time
 *  - "No events today" empty state
 *  - Tap-to-add pill at the bottom
 *  - Whole-screen tap to bring the app to the foreground
 *
 * @param today    Today's [LocalDate].
 * @param events   Full event list; filtered internally to today's events.
 * @param onAddTap Invoked when the user taps the "+ Add event" pill.
 * @param onTap    Invoked on a general tap (brings app to foreground).
 * @param modifier Optional modifier.
 */
@Composable
fun CoverScreenCalendar(
    today    : LocalDate,
    events   : List<EventEntity>,
    onAddTap : () -> Unit,
    onTap    : () -> Unit,
    modifier : Modifier = Modifier
) {
    val isoFmt  = remember { DateTimeFormatter.ISO_OFFSET_DATE_TIME }
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a") }
    val dayFmt  = remember { DateTimeFormatter.ofPattern("d") }
    val monFmt  = remember { DateTimeFormatter.ofPattern("MMMM") }
    val dowFmt  = remember { DateTimeFormatter.ofPattern("EEEE") }

    // Only today's events, sorted by start time, capped at 4
    val todayEvents = remember(events, today) {
        events
            .filter { ev ->
                runCatching {
                    OffsetDateTime.parse(ev.startTimeIso, isoFmt).toLocalDate() == today
                }.getOrDefault(false)
            }
            .sortedBy { ev ->
                runCatching { OffsetDateTime.parse(ev.startTimeIso, isoFmt).toEpochSecond() }
                    .getOrDefault(Long.MAX_VALUE)
            }
            .take(4)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CoverBg)
            .clickable { onTap() }
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // ── Date header ───────────────────────────────────────────────────────
        Column {
            Text(
                text          = today.format(dowFmt).uppercase(),
                color         = CoverAccent,
                fontSize      = 10.sp,
                fontWeight    = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
            Text(
                text       = today.format(dayFmt),
                color      = CoverText,
                fontSize   = 52.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 56.sp
            )
            Text(
                text          = today.format(monFmt).uppercase(),
                color         = CoverTextDim,
                fontSize      = 11.sp,
                fontWeight    = FontWeight.Medium,
                letterSpacing = 1.5.sp
            )
        }

        // ── Event list ────────────────────────────────────────────────────────
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            if (todayEvents.isEmpty()) {
                Text(
                    text     = "No events today",
                    color    = Color(0xFF555555),
                    fontSize = 12.sp
                )
            } else {
                todayEvents.forEach { ev ->
                    val timeStr = runCatching {
                        OffsetDateTime.parse(ev.startTimeIso, isoFmt).format(timeFmt)
                    }.getOrDefault("")
                    val evColor = runCatching {
                        Color(android.graphics.Color.parseColor(
                            if (ev.uiColorHex.startsWith("#")) ev.uiColorHex else "#${ev.uiColorHex}"
                        ))
                    }.getOrDefault(CoverAccent)

                    Row(
                        modifier          = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Colour indicator strip
                        Box(
                            modifier = Modifier
                                .size(width = 3.dp, height = 34.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(evColor)
                        )
                        Column {
                            Text(
                                text       = ev.title,
                                color      = CoverText,
                                fontSize   = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines   = 1,
                                overflow   = TextOverflow.Ellipsis
                            )
                            if (timeStr.isNotEmpty()) {
                                Text(
                                    text     = timeStr,
                                    color    = CoverTextDim,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Quick-add pill ────────────────────────────────────────────────────
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50.dp))
                .background(CoverCard)
                .clickable { onAddTap() }
                .padding(vertical = 11.dp)
        ) {
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector        = Icons.Default.Add,
                    contentDescription = null,
                    tint               = CoverAccent,
                    modifier           = Modifier.size(14.dp)
                )
                Text(
                    text       = "Add event",
                    color      = CoverText,
                    fontSize   = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
