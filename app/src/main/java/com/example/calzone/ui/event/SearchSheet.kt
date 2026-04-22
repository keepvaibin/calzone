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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.dashboard.parseEventColor
import kotlinx.coroutines.delay
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

private val SRCH_BG      = Color(0xFF1A1A1A)
private val SRCH_SURFACE = Color(0xFF222222)
private val SRCH_DIVIDER = Color(0xFF282828)
private val SRCH_TEXT    = Color(0xFFEEEEEE)
private val SRCH_DIM     = Color(0xFF888888)
private val SRCH_ACCENT  = Color(0xFF4285F4)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSheet(
    query        : String,
    onQueryChange: (String) -> Unit,
    results      : List<EventEntity>,
    onDismiss    : () -> Unit,
    onEventTap   : (EventEntity) -> Unit
) {
    val sheetState    = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = SRCH_BG,
        contentColor     = SRCH_TEXT,
        dragHandle = {
            Box(
                modifier = Modifier.padding(vertical = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF444444))
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
        ) {
            // ── Search field ──────────────────────────────────────────────────
            OutlinedTextField(
                value         = query,
                onValueChange = onQueryChange,
                placeholder   = { Text("Search events…", color = SRCH_DIM, fontSize = 14.sp) },
                leadingIcon   = {
                    Icon(
                        Icons.Default.Search,
                        null,
                        tint     = SRCH_DIM,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, null, tint = SRCH_DIM, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                singleLine   = true,
                modifier     = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .focusRequester(focusRequester),
                textStyle = TextStyle(color = SRCH_TEXT, fontSize = 15.sp),
                shape     = RoundedCornerShape(12.dp),
                colors    = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = SRCH_ACCENT,
                    unfocusedBorderColor = SRCH_SURFACE,
                    focusedContainerColor   = SRCH_SURFACE,
                    unfocusedContainerColor = SRCH_SURFACE,
                    cursorColor = SRCH_ACCENT
                )
            )

            HorizontalDivider(color = SRCH_DIVIDER, thickness = 0.5.dp)

            // ── Results ───────────────────────────────────────────────────────
            when {
                query.isBlank() -> {
                    Box(
                        modifier         = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Type to search events", fontSize = 13.sp, color = SRCH_DIM)
                    }
                }
                results.isEmpty() -> {
                    Box(
                        modifier         = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No results for \"$query\"", fontSize = 13.sp, color = SRCH_DIM)
                    }
                }
                else -> {
                    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                        items(results, key = { it.payloadId }) { ev ->
                            SearchResultRow(
                                event     = ev,
                                query     = query,
                                onTap     = { onEventTap(ev); onDismiss() }
                            )
                            HorizontalDivider(
                                color     = SRCH_DIVIDER,
                                thickness = 0.5.dp,
                                modifier  = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    event : EventEntity,
    query : String,
    onTap : () -> Unit
) {
    val accentColor = remember(event.uiColorHex) { parseEventColor(event.uiColorHex) }
    val dateStr = remember(event.startTimeIso) {
        runCatching {
            OffsetDateTime.parse(event.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                .format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy · h:mm a"))
        }.getOrDefault(event.startTimeIso)
    }

    Row(
        modifier          = Modifier.fillMaxWidth().clickable(onClick = onTap)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Color dot
        Box(
            modifier = Modifier.size(10.dp).clip(CircleShape).background(accentColor)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = event.title,
                fontSize   = 14.sp,
                fontWeight = FontWeight.Medium,
                color      = SRCH_TEXT
            )
            Text(
                text     = dateStr,
                fontSize = 11.sp,
                color    = SRCH_DIM
            )
            if (event.description.isNotBlank() &&
                event.description.contains(query, ignoreCase = true)
            ) {
                Text(
                    text     = event.description.take(80) + if (event.description.length > 80) "…" else "",
                    fontSize = 11.sp,
                    color    = SRCH_DIM
                )
            }
        }
    }
}
