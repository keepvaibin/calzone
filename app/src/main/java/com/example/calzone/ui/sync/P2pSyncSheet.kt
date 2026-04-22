package com.example.calzone.ui.sync

import android.content.Intent
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.EventEntity
import com.example.calzone.data.sync.EventSharePayload
import com.example.calzone.data.sync.NearbyPeer
import com.example.calzone.data.sync.P2pSyncManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private var syncBg     by mutableStateOf(Color(0xFF1A1A1A))
private var syncDiv    by mutableStateOf(Color(0xFF2A2A2A))
private var syncText   by mutableStateOf(Color(0xFFEEEEEE))
private var syncDim    by mutableStateOf(Color(0xFF888888))
private var syncAccent by mutableStateOf(Color(0xFF4285F4))
private var syncGreen  by mutableStateOf(Color(0xFF34A853))

@HiltViewModel
class P2pSyncViewModel @Inject constructor(
    val syncManager: P2pSyncManager,
    dao: CalzoneDao
) : ViewModel() {
    val peers = syncManager.peers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val isBroadcasting = syncManager.isBroadcasting
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val shareableEvents = dao.observeAllEvents()
        .map { items -> items.filter { !it.isDeleted }.sortedBy { it.startEpochMillis } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun startDiscovery()  = viewModelScope.launch { syncManager.startDiscovery() }
    fun stopDiscovery()   = viewModelScope.launch { syncManager.stopDiscovery() }
    fun shareAvailability() = viewModelScope.launch {
        val today = LocalDate.now()
        syncManager.shareAvailability(today..today.plusWeeks(2))
    }
}

/**
 * Bottom sheet for nearby P2P device discovery and free/busy sharing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P2pSyncSheet(
    onDismiss : () -> Unit,
    themeMode : String = "OLED",
    viewModel : P2pSyncViewModel = hiltViewModel()
) {
    val context        = LocalContext.current
    val sheetState     = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val peers          by viewModel.peers.collectAsStateWithLifecycle()
    val isBroadcasting by viewModel.isBroadcasting.collectAsStateWithLifecycle()
    val events         by viewModel.shareableEvents.collectAsStateWithLifecycle()
    var selectedEventId by remember { mutableStateOf<String?>(null) }

    when (themeMode) {
        "LIGHT" -> {
            syncBg = Color(0xFFFAFAFA); syncDiv = Color(0xFFD1D1D6); syncText = Color(0xFF1C1C1E)
            syncDim = Color(0xFF6C6C70); syncAccent = Color(0xFF4B9DFF); syncGreen = Color(0xFF46B96E)
        }
        "DARK" -> {
            syncBg = Color(0xFF1C1C1E); syncDiv = Color(0xFF48484A); syncText = Color(0xFFFFFFFF)
            syncDim = Color(0xFF8E8E93); syncAccent = Color(0xFF6CB4F5); syncGreen = Color(0xFF34A853)
        }
        else -> {
            syncBg = Color(0xFF1A1A1A); syncDiv = Color(0xFF2A2A2A); syncText = Color(0xFFEEEEEE)
            syncDim = Color(0xFF888888); syncAccent = Color(0xFF6CB4F5); syncGreen = Color(0xFF34A853)
        }
    }

    DisposableEffect(Unit) {
        viewModel.startDiscovery()
        onDispose { viewModel.stopDiscovery() }
    }

    val shareCandidates = events.filter {
        it.isRecurring || it.startEpochMillis >= System.currentTimeMillis() - 86_400_000L
    }.take(24)
    val selectedEvent = shareCandidates.firstOrNull { it.payloadId == selectedEventId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = syncBg,
        contentColor     = syncText
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Nearby Share", color = syncText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Choose an event series, then send it with Android Nearby Share", color = syncDim, fontSize = 12.sp)
                }
                Icon(Icons.Default.Wifi, "WiFi", tint = if (isBroadcasting) syncGreen else syncDim)
            }
            HorizontalDivider(color = syncDiv, thickness = 0.5.dp)

            // Status bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (peers.isEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = syncAccent
                    )
                    Text("Scanning for devices…", color = syncDim, fontSize = 12.sp)
                } else {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(syncGreen))
                    Text("${peers.size} device(s) found", color = syncText, fontSize = 12.sp)
                }
            }

            // Device list
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(peers, key = { it.deviceAddress }) { peer ->
                    PeerRow(peer = peer)
                }
                if (peers.isEmpty()) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No devices nearby yet.", color = syncDim, fontSize = 13.sp)
                        }
                    }
                }
                item {
                    Text(
                        text = "Shareable events",
                        color = syncAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                items(shareCandidates, key = { it.payloadId }) { event ->
                    ShareableEventRow(
                        event = event,
                        selected = event.payloadId == selectedEventId,
                        onSelect = { selectedEventId = event.payloadId }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = selectedEvent != null,
                    onClick = {
                        val event = selectedEvent ?: return@Button
                        val payload = EventSharePayload.fromEvent(event).toShareText()
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Calzone event share")
                            putExtra(Intent.EXTRA_TEXT, payload)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share event with Nearby Share"))
                    },
                    colors  = ButtonDefaults.buttonColors(containerColor = syncAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Bluetooth, null, modifier = Modifier.size(16.dp))
                    Text("  Share Selected")
                }
                Button(
                    onClick = { viewModel.stopDiscovery() },
                    colors  = ButtonDefaults.buttonColors(containerColor = Color(0xFF444444)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Stop, null, modifier = Modifier.size(16.dp))
                    Text("  Stop")
                }
            }
        }
    }
}

@Composable
private fun PeerRow(peer: NearbyPeer) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(syncAccent.copy(alpha = 0.7f)))
        Column(modifier = Modifier.weight(1f)) {
            Text(peer.deviceName, color = syncText, fontSize = 14.sp)
            Text(peer.deviceAddress, color = syncDim, fontSize = 11.sp)
        }
        Text(peer.platform, color = syncDim, fontSize = 11.sp)
    }
    HorizontalDivider(color = syncDiv, thickness = 0.5.dp)
}

@Composable
private fun ShareableEventRow(
    event: EventEntity,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val dateText = runCatching {
        java.time.Instant.ofEpochMilli(event.startEpochMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    }.getOrDefault("—")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) syncAccent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(parseShareEventColor(event.uiColorHex))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                color = syncText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (event.isRecurring) "$dateText · recurring series" else dateText,
                color = syncDim,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(syncAccent)
            )
        }
    }
}

private fun parseShareEventColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(syncAccent.copy(alpha = 0.7f))
