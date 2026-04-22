package com.example.calzone.ui.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.calzone.data.sync.EventSharePayload
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomingSharedEventSheet(
    payload: EventSharePayload,
    themeMode: String,
    onImport: (title: String, reminderMinutes: Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val bg = when (themeMode) {
        "LIGHT" -> Color(0xFFFAFAFA)
        "DARK" -> Color(0xFF1C1C1E)
        else -> Color(0xFF000000)
    }
    val surf = when (themeMode) {
        "LIGHT" -> Color(0xFFF2F2F7)
        "DARK" -> Color(0xFF2C2C2E)
        else -> Color(0xFF0D0D0D)
    }
    val text = if (themeMode == "LIGHT") Color(0xFF1C1C1E) else Color.White
    val dim = when (themeMode) {
        "LIGHT" -> Color(0xFF6C6C70)
        "DARK" -> Color(0xFF8E8E93)
        else -> Color(0xFFAAAAAA)
    }
    val accent = if (themeMode == "LIGHT") Color(0xFF4B9DFF) else Color(0xFF6CB4F5)
    val onAccent = if (themeMode == "LIGHT") Color(0xFF14314F) else Color.Black

    val startLabel = remember(payload.startMillis) {
        runCatching {
            Instant.ofEpochMilli(payload.startMillis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("EEE, MMM d • h:mm a"))
        }.getOrDefault("Shared event")
    }

    var title by remember(payload.title) { mutableStateOf(payload.title) }
    var reminderMinutes by remember { mutableStateOf<Int?>(10) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(bg)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Incoming Shared Event", color = text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (payload.recurrenceRule.isNotBlank()) {
                    "$startLabel • recurring series from this occurrence onward"
                } else startLabel,
                color = dim,
                fontSize = 12.sp
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Title", color = dim) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = text,
                    unfocusedTextColor = text,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = dim,
                    focusedLabelColor = accent,
                    unfocusedLabelColor = dim,
                    cursorColor = accent
                )
            )

            Text("Reminder", color = dim, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf<Int?>(null, 5, 10, 30).forEach { minutes ->
                    val selected = reminderMinutes == minutes
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) accent else surf)
                            .clickable { reminderMinutes = minutes }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = minutes?.let { "$it min" } ?: "None",
                            color = if (selected) onAccent else dim,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = dim)
                }
                Button(
                    onClick = { if (title.isNotBlank()) onImport(title.trim(), reminderMinutes) },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Import")
                }
            }
        }
    }
}
