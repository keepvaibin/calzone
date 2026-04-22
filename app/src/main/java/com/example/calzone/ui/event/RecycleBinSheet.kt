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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.dashboard.parseEventColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val BIN_BG      = Color(0xFF1A1A1A)
private val BIN_SURFACE = Color(0xFF222222)
private val BIN_DIVIDER = Color(0xFF282828)
private val BIN_TEXT    = Color(0xFFEEEEEE)
private val BIN_DIM     = Color(0xFF888888)
private val BIN_DANGER  = Color(0xFFEA4335)
private val BIN_GREEN   = Color(0xFF34A853)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecycleBinSheet(
    events    : List<EventEntity>,
    onDismiss : () -> Unit,
    onRestore : (EventEntity) -> Unit,
    onPurge   : () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmPurge by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = BIN_BG,
        contentColor     = BIN_TEXT,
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
                modifier          = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text       = "Recycle Bin",
                        fontSize   = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = BIN_TEXT
                    )
                    Text(
                        text     = "${events.size} item${if (events.size != 1) "s" else ""}",
                        fontSize = 12.sp,
                        color    = BIN_DIM
                    )
                }
                if (events.isNotEmpty()) {
                    Button(
                        onClick = { showConfirmPurge = true },
                        colors  = ButtonDefaults.buttonColors(
                            containerColor = BIN_DANGER.copy(alpha = 0.15f),
                            contentColor   = BIN_DANGER
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteForever,
                            null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Empty Trash", fontSize = 13.sp)
                    }
                }
            }

            HorizontalDivider(color = BIN_DIVIDER, thickness = 0.5.dp)

            // ── Empty state ───────────────────────────────────────────────────
            if (events.isEmpty()) {
                Box(
                    modifier         = Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.DeleteForever,
                            null,
                            tint     = BIN_DIM,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Recycle bin is empty", fontSize = 14.sp, color = BIN_DIM)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(events, key = { it.payloadId }) { ev ->
                        BinEventRow(
                            event     = ev,
                            onRestore = { onRestore(ev) }
                        )
                        HorizontalDivider(
                            color     = BIN_DIVIDER,
                            thickness = 0.5.dp,
                            modifier  = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // ── Confirm empty trash ────────────────────────────────────────────────────
    if (showConfirmPurge) {
        AlertDialog(
            onDismissRequest = { showConfirmPurge = false },
            title            = { Text("Empty Trash?", color = BIN_TEXT) },
            text             = {
                Text(
                    "All ${events.size} deleted event${if (events.size != 1) "s" else ""} will be permanently removed. This cannot be undone.",
                    color = BIN_DIM
                )
            },
            containerColor   = Color(0xFF1E1E1E),
            confirmButton = {
                TextButton(onClick = { onPurge(); showConfirmPurge = false; onDismiss() }) {
                    Text("Empty Trash", color = BIN_DANGER, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPurge = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BinEventRow(event: EventEntity, onRestore: () -> Unit) {
    val accentColor = remember(event.uiColorHex) { parseEventColor(event.uiColorHex) }
    val deletedDate = remember(event.deletedAtMillis) {
        if (event.deletedAtMillis > 0L) {
            Instant.ofEpochMilli(event.deletedAtMillis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
        } else ""
    }

    Row(
        modifier          = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Color accent bar
        Box(
            modifier = Modifier.size(width = 3.dp, height = 42.dp)
                .background(accentColor, RoundedCornerShape(1.5.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = event.title,
                fontSize   = 14.sp,
                fontWeight = FontWeight.Medium,
                color      = BIN_TEXT
            )
            if (deletedDate.isNotEmpty()) {
                Text(
                    text     = "Deleted $deletedDate",
                    fontSize = 11.sp,
                    color    = BIN_DIM
                )
            }
        }
        // Restore button
        IconButton(onClick = onRestore) {
            Icon(
                imageVector = Icons.Default.RestoreFromTrash,
                contentDescription = "Restore",
                tint = BIN_GREEN
            )
        }
    }
}
