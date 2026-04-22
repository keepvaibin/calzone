package com.example.calzone.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private var impBg      by mutableStateOf(Color(0xFF000000))
private var impSurf    by mutableStateOf(Color(0xFF0D0D0D))
private var impCard    by mutableStateOf(Color(0xFF1A1A1A))
private var impDiv     by mutableStateOf(Color(0xFF2C2C2C))
private var impText    by mutableStateOf(Color(0xFFFFFFFF))
private var impDim     by mutableStateOf(Color(0xFFAAAAAA))
private var impAccent  by mutableStateOf(Color(0xFF6CB4F5))
private var impSuccess by mutableStateOf(Color(0xFF34A853))
private var impWarn    by mutableStateOf(Color(0xFFFBBC04))
private var impError   by mutableStateOf(Color(0xFFE74C3C))
private var impOnAccent by mutableStateOf(Color(0xFF000000))

@Composable
fun BatchImportScreen(
    onBack    : () -> Unit = {},
    themeMode : String = "OLED",
    viewModel : BatchImportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Compute theme colours synchronously — children see correct values on first frame (no flash)
    when (themeMode) {
        "LIGHT" -> {
            impBg = Color(0xFFFAFAFA); impSurf = Color(0xFFF2F2F7); impCard = Color(0xFFE5E5EA)
            impDiv = Color(0xFFD1D1D6); impText = Color(0xFF1C1C1E); impDim = Color(0xFF6C6C70)
            impAccent = Color(0xFF4B9DFF); impSuccess = Color(0xFF46B96E); impWarn = Color(0xFFE5A100)
            impError = Color(0xFFD35C55); impOnAccent = Color(0xFF14314F)
        }
        "DARK" -> {
            impBg = Color(0xFF1C1C1E); impSurf = Color(0xFF2C2C2E); impCard = Color(0xFF3A3A3C)
            impDiv = Color(0xFF48484A); impText = Color(0xFFFFFFFF); impDim = Color(0xFF8E8E93)
            impAccent = Color(0xFF6CB4F5); impSuccess = Color(0xFF34A853); impWarn = Color(0xFFFBBC04)
            impError = Color(0xFFE74C3C); impOnAccent = Color(0xFF000000)
        }
        else -> {
            impBg = Color(0xFF000000); impSurf = Color(0xFF0D0D0D); impCard = Color(0xFF1A1A1A)
            impDiv = Color(0xFF2C2C2C); impText = Color(0xFFFFFFFF); impDim = Color(0xFFAAAAAA)
            impAccent = Color(0xFF6CB4F5); impSuccess = Color(0xFF34A853); impWarn = Color(0xFFFBBC04)
            impError = Color(0xFFE74C3C); impOnAccent = Color(0xFF000000)
        }
    }

    // File picker — accepts .ics and plain text (some exporters use text/calendar or text/plain)
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.onFilePicked(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(impBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // ── Top bar ───────────────────────────────────────────────────────────
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (state is ImportState.Preview) viewModel.cancel() else onBack()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = impText)
            }
            Text(
                text       = "Batch Calendar Import",
                color      = impText,
                fontSize   = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        HorizontalDivider(color = impDiv, thickness = 0.5.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(24.dp))

            AnimatedContent(
                targetState    = state,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label          = "import_state"
            ) { s ->
                when (s) {
                    ImportState.Idle    -> IdlePanel { filePicker.launch(arrayOf("text/calendar", "text/plain", "*/*")) }
                    ImportState.Parsing -> ParsingPanel()
                    is ImportState.Preview   -> PreviewPanel(s, onImport = viewModel::confirmImport, onCancel = viewModel::cancel)
                    is ImportState.Importing -> ImportingPanel(s)
                    is ImportState.Done      -> DonePanel(s, onReset = viewModel::reset)
                    is ImportState.Error     -> ErrorPanel(s, onRetry = { filePicker.launch(arrayOf("text/calendar", "text/plain", "*/*")) })
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── Format reference card ─────────────────────────────────────────
            if (state is ImportState.Idle || state is ImportState.Done || state is ImportState.Error) {
                FormatInfoCard()
            }
        }
    }
}

// ── Idle: drop zone + format list ─────────────────────────────────────────────

@Composable
private fun IdlePanel(onPickFile: () -> Unit) {
    Column(
        modifier            = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Big upload button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(impCard)
                .clickable { onPickFile() }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint     = impAccent,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text("Pick file", color = impAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Text(
            "Choose a calendar file to import",
            color     = impDim,
            fontSize  = 14.sp,
            textAlign = TextAlign.Center
        )

        // Supported format chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(".ics", ".ical", ".ifb").forEach { ext ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(impSurf)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(ext, color = impAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Text(
            "iCalendar (.ics) — standard format exported by\nGoogle Calendar, Apple Calendar, Outlook & more",
            color     = impDim,
            fontSize  = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

// ── Parsing spinner ────────────────────────────────────────────────────────────

@Composable
private fun ParsingPanel() {
    Box(
        modifier         = Modifier.fillMaxWidth().height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(color = impAccent, modifier = Modifier.size(48.dp))
            Text("Reading file…", color = impDim, fontSize = 14.sp)
        }
    }
}

// ── Preview: confirm before writing ───────────────────────────────────────────

@Composable
private fun PreviewPanel(s: ImportState.Preview, onImport: () -> Unit, onCancel: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // File name
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(impCard)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.Description, null, tint = impAccent, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(s.fileName, color = impText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("${s.eventCount} events found", color = impDim, fontSize = 12.sp)
            }
        }

        // Warnings
        if (s.warnings.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(impWarn.copy(alpha = 0.12f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Warning, null, tint = impWarn, modifier = Modifier.size(18.dp))
                    Text("${s.warnings.size} events skipped", color = impWarn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                s.warnings.take(5).forEach { w ->
                    Text("• $w", color = impDim, fontSize = 11.sp)
                }
                if (s.warnings.size > 5) {
                    Text("… and ${s.warnings.size - 5} more", color = impDim, fontSize = 11.sp)
                }
            }
        }

        if (s.eventCount == 0) {
            Box(
                modifier         = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(impError.copy(alpha = 0.12f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No importable events found in this file.",
                    color = impError, fontSize = 14.sp, textAlign = TextAlign.Center
                )
            }
        } else {
            // Import button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50.dp))
                    .background(impAccent)
                    .clickable { onImport() }
                    .padding(vertical = 15.dp)
            ) {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.EventNote, null, tint = impOnAccent, modifier = Modifier.size(18.dp))
                    Text(
                        "Import ${s.eventCount} Events",
                        color      = impOnAccent,
                        fontSize   = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Cancel
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50.dp))
                .background(impSurf)
                .clickable { onCancel() }
                .padding(vertical = 14.dp)
        ) {
            Text("Cancel", color = impDim, fontSize = 14.sp)
        }
    }
}

// ── Importing progress bar ─────────────────────────────────────────────────────

@Composable
private fun ImportingPanel(s: ImportState.Importing) {
    val progress by animateFloatAsState(
        targetValue = s.done.toFloat() / s.total.toFloat().coerceAtLeast(1f),
        label       = "import_progress"
    )
    Column(
        modifier            = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(Modifier.height(20.dp))
        Icon(
            Icons.Default.UploadFile, null,
            tint     = impAccent,
            modifier = Modifier.size(52.dp)
        )
        LinearProgressIndicator(
            progress        = { progress },
            modifier        = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color           = impAccent,
            trackColor      = impSurf,
            strokeCap       = StrokeCap.Round
        )
        Text(
            "${s.done} / ${s.total} events imported",
            color    = impDim,
            fontSize = 13.sp
        )
    }
}

// ── Done summary ───────────────────────────────────────────────────────────────

@Composable
private fun DonePanel(s: ImportState.Done, onReset: () -> Unit) {
    Column(
        modifier            = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            Icons.Default.CheckCircle, null,
            tint     = impSuccess,
            modifier = Modifier.size(64.dp)
        )
        Text(
            "${s.imported} events imported",
            color      = impText,
            fontSize   = 18.sp,
            fontWeight = FontWeight.Bold
        )
        if (s.skipped > 0) {
            Text("${s.skipped} events skipped", color = impDim, fontSize = 13.sp)
        }
        if (s.warnings.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(impWarn.copy(alpha = 0.10f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                s.warnings.take(5).forEach { w ->
                    Text("• $w", color = impDim, fontSize = 11.sp)
                }
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50.dp))
                .background(impSurf)
                .clickable { onReset() }
                .padding(vertical = 14.dp)
        ) {
            Text("Import another file", color = impAccent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// ── Error ──────────────────────────────────────────────────────────────────────

@Composable
private fun ErrorPanel(s: ImportState.Error, onRetry: () -> Unit) {
    Column(
        modifier            = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(Icons.Default.ErrorOutline, null, tint = impError, modifier = Modifier.size(56.dp))
        Text(
            "Import failed",
            color = impError, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
        )
        Text(s.message, color = impDim, fontSize = 12.sp, textAlign = TextAlign.Center)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50.dp))
                .background(impAccent)
                .clickable { onRetry() }
                .padding(vertical = 14.dp)
        ) {
            Text("Try a different file", color = impOnAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ── Format info card ───────────────────────────────────────────────────────────

@Composable
private fun FormatInfoCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(impSurf)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Supported formats", color = impAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        HorizontalDivider(color = impDiv, thickness = 0.5.dp)

        FormatRow(
            name   = "iCalendar (.ics / .ical)",
            detail = "RFC 5545 — supported by Google Calendar, Apple Calendar, Outlook, Proton, Fastmail"
        )
        HorizontalDivider(color = impDiv.copy(alpha = 0.4f), thickness = 0.5.dp)
        FormatRow(
            name   = "Google Calendar export",
            detail = "Download from calendar.google.com → Settings → Export"
        )
        HorizontalDivider(color = impDiv.copy(alpha = 0.4f), thickness = 0.5.dp)
        FormatRow(
            name   = "Apple Calendar (.ics)",
            detail = "File → Export from Calendar.app on Mac or iOS"
        )
        HorizontalDivider(color = impDiv.copy(alpha = 0.4f), thickness = 0.5.dp)
        FormatRow(
            name   = "Outlook .ics export",
            detail = "Settings → View all Outlook settings → Calendar → Shared calendars"
        )
        HorizontalDivider(color = impDiv.copy(alpha = 0.4f), thickness = 0.5.dp)
        FormatRow(
            name   = "Holiday calendars",
            detail = "Download iCal feeds from Google, Office 365, or timeanddate.com"
        )

        Spacer(Modifier.height(4.dp))
        Text(
            "Recurring events, exceptions, timezones and locations are fully preserved.",
            color    = impDim,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun FormatRow(name: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name,   color = impText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(detail, color = impDim,  fontSize = 11.sp)
    }
}
