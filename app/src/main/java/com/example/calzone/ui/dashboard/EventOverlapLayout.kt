package com.example.calzone.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.calzone.data.db.EventEntity
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Custom Layout that positions overlapping calendar events side by side using
 * a Greedy Interval Scheduling algorithm.
 *
 * Algorithm:
 * 1. Sort events by start time.
 * 2. Assign each event to the leftmost "column" that doesn't conflict with it.
 * 3. Determine the cluster width (max column count of any overlapping group).
 * 4. Each event gets width = parentWidth / clusterCols, x = colIndex * width.
 *
 * Usage: drop inside a height-fixed Box representing the visible hour range.
 */
@Composable
fun EventOverlapLayout(
    events      : List<EventEntity>,
    hourHeightDp: Dp,
    dayStart    : LocalTime = LocalTime.of(0, 0),
    onEventTap  : (EventEntity) -> Unit,
    modifier    : Modifier = Modifier,
    eventContent: @Composable (EventEntity, colIndex: Int, colCount: Int) -> Unit
) {
    val columns = remember(events) { assignColumns(events) }
    // colCount per event = max cols in the same cluster
    val clusterMaxCols = remember(columns) { computeClusterWidths(columns) }

    Layout(
        modifier  = modifier,
        content   = {
            events.forEach { event ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEventTap(event) }
                ) {
                    val col  = columns[event.payloadId] ?: 0
                    val cols = clusterMaxCols[event.payloadId] ?: 1
                    eventContent(event, col, cols)
                }
            }
        }
    ) { measurables, constraints ->
        val hourHeightPx = hourHeightDp.toPx()
        val totalMinutes = 24 * 60f

        val placeables = measurables.mapIndexed { idx, measurable ->
            val event    = events[idx]
            val col      = columns[event.payloadId] ?: 0
            val cols     = clusterMaxCols[event.payloadId] ?: 1
            val eventW   = (constraints.maxWidth / cols)
            val startMin = eventStartMinutes(event, dayStart)
            val endMin   = eventEndMinutes(event, dayStart).coerceAtLeast(startMin + 15f)
            val h        = ((endMin - startMin) / 60f * hourHeightPx).roundToInt().coerceAtLeast(1)
            measurable.measure(constraints.copy(
                minWidth  = eventW,
                maxWidth  = eventW,
                minHeight = h,
                maxHeight = h
            )) to (col to startMin)
        }

        layout(constraints.maxWidth, constraints.maxHeight.coerceAtLeast(0)) {
            placeables.forEachIndexed { idx, (placeable, colAndStart) ->
                val event  = events[idx]
                val col    = colAndStart.first
                val cols   = clusterMaxCols[event.payloadId] ?: 1
                val startY = (colAndStart.second / 60f * hourHeightPx).roundToInt()
                val xOff   = col * (constraints.maxWidth / cols)
                placeable.placeRelative(x = xOff, y = startY)
            }
        }
    }
}

// ─── Greedy interval scheduling ───────────────────────────────────────────────

private data class EventInterval(val id: String, val startMin: Float, val endMin: Float)

/**
 * Returns a map of payloadId → column index (0-based).
 */
private fun assignColumns(events: List<EventEntity>): Map<String, Int> {
    val intervals = events.map { ev ->
        EventInterval(ev.payloadId, eventStartMinutes(ev), eventEndMinutes(ev).coerceAtLeast(eventStartMinutes(ev) + 15f))
    }.sortedBy { it.startMin }

    val colEnds = mutableListOf<Float>() // end time of last event in each column
    val result  = mutableMapOf<String, Int>()

    for (interval in intervals) {
        val col = colEnds.indexOfFirst { it <= interval.startMin }
        if (col == -1) {
            result[interval.id] = colEnds.size
            colEnds.add(interval.endMin)
        } else {
            result[interval.id] = col
            colEnds[col] = interval.endMin
        }
    }
    return result
}

/**
 * For each event, compute the maximum number of simultaneous columns in its overlap cluster.
 */
private fun computeClusterWidths(columns: Map<String, Int>): Map<String, Int> {
    if (columns.isEmpty()) return emptyMap()
    val maxCol = columns.values.maxOrNull() ?: 0
    // Simple approach: for events in same cluster (overlapping), the width = maxCol+1
    // For a precise per-cluster max, we'd need grouping — for now all share the global max
    val globalMax = maxCol + 1
    return columns.keys.associateWith { globalMax }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private val dtFmt = DateTimeFormatter.ISO_OFFSET_DATE_TIME

private fun eventStartMinutes(ev: EventEntity, dayStart: LocalTime = LocalTime.MIDNIGHT): Float =
    runCatching {
        val t = OffsetDateTime.parse(ev.startTimeIso, dtFmt).toLocalTime()
        (t.hour * 60 + t.minute).toFloat()
    }.getOrDefault(0f)

private fun eventEndMinutes(ev: EventEntity, dayStart: LocalTime = LocalTime.MIDNIGHT): Float =
    runCatching {
        val t = OffsetDateTime.parse(ev.endTimeIso, dtFmt).toLocalTime()
        (t.hour * 60 + t.minute).toFloat()
    }.getOrDefault(60f)
