package com.example.calzone.ui.event

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.dashboard.parseEventColor
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

// ─── Design tokens ────────────────────────────────────────────────────────────

private val BG       = Color(0xFF1A1A1A)
private val SURFACE  = Color(0xFF242424)
private val DIVIDER  = Color(0xFF2A2A2A)
private val TEXT     = Color(0xFFEEEEEE)
private val TEXT_DIM = Color(0xFF888888)
private val DANGER   = Color(0xFFEA4335)

private val DISPLAY_FMT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy · h:mm a")

// ─── EventDetailSheet ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailSheet(
    event     : EventEntity,
    onDismiss : () -> Unit,
    onDelete  : (EventEntity, DeleteMode) -> Unit
) {
    var confirmDelete   by remember { mutableStateOf(false) }
    var deleteMode      by remember { mutableStateOf(DeleteMode.THIS_EVENT) }
    val accentColor     = remember(event.uiColorHex) { parseEventColor(event.uiColorHex) }

    // Formatted time range
    val timeRange = remember(event.startTimeIso, event.endTimeIso) {
        try {
            val s = OffsetDateTime.parse(event.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val e = OffsetDateTime.parse(event.endTimeIso,   DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            if (event.isAllDay) {
                s.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")) + " — All day"
            } else {
                val startStr = s.format(DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a"))
                val endStr   = e.format(DateTimeFormatter.ofPattern("h:mm a"))
                "$startStr – $endStr"
            }
        } catch (_: Exception) {
            event.startTimeIso
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp))
                .background(BG)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                // ── Header ───────────────────────────────────────────────────────
                Row(
                    modifier          = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close", tint = TEXT_DIM)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.DeleteOutline, "Delete", tint = DANGER)
                    }
                }

                // ── Color bar + title ─────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(width = 4.dp, height = 40.dp)
                            .background(accentColor, RoundedCornerShape(2.dp))
                    )
                    Column {
                        Text(
                            text       = event.title,
                            fontSize   = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color      = TEXT
                        )
                        if (event.isRecurring) {
                            Text("Recurring event", fontSize = 11.sp, color = TEXT_DIM)
                        }
                    }
                }

                HorizontalDivider(color = DIVIDER, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))

                // ── Time ─────────────────────────────────────────────────────────
                DetailRow(
                    icon  = Icons.Default.AccessTime,
                    label = timeRange
                )

                // ── Description ──────────────────────────────────────────────────
                if (event.description.isNotBlank()) {
                    HorizontalDivider(color = DIVIDER, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Spacer(modifier = Modifier.width(20.dp))
                        Text(
                            text     = event.description,
                            fontSize = 14.sp,
                            color    = TEXT_DIM,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ── All-day badge ─────────────────────────────────────────────────
                if (event.isAllDay) {
                    HorizontalDivider(color = DIVIDER, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    DetailRow(
                        icon  = Icons.Default.NotificationsNone,
                        label = "All-day event"
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    // ── Delete confirmation dialog ────────────────────────────────────────────
    if (confirmDelete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title            = { Text(if (event.isRecurring) "Delete recurring event" else "Delete event?", color = TEXT) },
            text             = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (event.isRecurring) {
                        Text("This is a recurring event. Which occurrences would you like to delete?", color = TEXT_DIM)
                        Column {
                            DeleteOption(
                                label    = "This event",
                                selected = deleteMode == DeleteMode.THIS_EVENT,
                                onClick  = { deleteMode = DeleteMode.THIS_EVENT }
                            )
                            DeleteOption(
                                label    = "This and following events",
                                selected = deleteMode == DeleteMode.THIS_AND_FUTURE,
                                onClick  = { deleteMode = DeleteMode.THIS_AND_FUTURE }
                            )
                            DeleteOption(
                                label    = "All events",
                                selected = deleteMode == DeleteMode.ALL_EVENTS,
                                onClick  = { deleteMode = DeleteMode.ALL_EVENTS }
                            )
                        }
                    } else {
                        Text("\"${event.title}\" will be permanently deleted.", color = TEXT_DIM)
                    }
                }
            },
            containerColor   = Color(0xFF1E1E1E),
            confirmButton    = {
                TextButton(onClick = { onDelete(event, deleteMode); confirmDelete = false }) {
                    Text("Delete", color = DANGER, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton    = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

enum class DeleteMode { THIS_EVENT, THIS_AND_FUTURE, ALL_EVENTS }

@Composable
private fun DeleteOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.material3.RadioButton(selected = selected, onClick = null)
        Text(label, color = TEXT, fontSize = 14.sp)
    }
}

// ─── Shared row ───────────────────────────────────────────────────────────────

@Composable
private fun DetailRow(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment     = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, null, tint = TEXT_DIM, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 14.sp, color = TEXT)
    }
}
