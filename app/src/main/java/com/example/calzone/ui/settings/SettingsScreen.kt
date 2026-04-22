package com.example.calzone.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.calzone.ui.viewmodel.CalendarViewMode

private var stBg     by mutableStateOf(Color(0xFF000000))
private var stSurf   by mutableStateOf(Color(0xFF0D0D0D))
private var stDiv    by mutableStateOf(Color(0xFF2C2C2C))
private var stText   by mutableStateOf(Color(0xFFFFFFFF))
private var stDim    by mutableStateOf(Color(0xFFAAAAAA))
private var stAccent by mutableStateOf(Color(0xFF6CB4F5))

/**
 * Full-screen settings composable.
 * Sections: View, Events, Timezone, Notifications, Appearance, Batch Import.
 */
@Composable
fun SettingsScreen(
    onBack      : () -> Unit = {},
    themeMode   : String? = null,
    onThemeModeChange: ((String) -> Unit)? = null,
    viewModel   : SettingsViewModel = hiltViewModel()
) {
    val persistedThemeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val effectiveThemeMode = themeMode ?: persistedThemeMode ?: "OLED"

    // Compute theme colours synchronously — children see correct values on first frame (no flash)
    when (effectiveThemeMode) {
        "LIGHT" -> {
            stBg = Color(0xFFFAFAFA); stSurf = Color(0xFFF2F2F7); stDiv = Color(0xFFD1D1D6)
            stText = Color(0xFF1C1C1E); stDim = Color(0xFF6C6C70); stAccent = Color(0xFF4B9DFF)
        }
        "DARK" -> {
            stBg = Color(0xFF1C1C1E); stSurf = Color(0xFF2C2C2E); stDiv = Color(0xFF48484A)
            stText = Color(0xFFFFFFFF); stDim = Color(0xFF8E8E93); stAccent = Color(0xFF6CB4F5)
        }
        else -> {
            stBg = Color(0xFF000000); stSurf = Color(0xFF0D0D0D); stDiv = Color(0xFF2C2C2C)
            stText = Color(0xFFFFFFFF); stDim = Color(0xFFAAAAAA); stAccent = Color(0xFF6CB4F5)
        }
    }
    val defaultView      by viewModel.defaultView.collectAsStateWithLifecycle()
    val firstDow         by viewModel.firstDayOfWeek.collectAsStateWithLifecycle()
    val showWeekNumbers  by viewModel.showWeekNumbers.collectAsStateWithLifecycle()
    val defaultDuration  by viewModel.defaultDurationMins.collectAsStateWithLifecycle()
    val defaultReminder  by viewModel.defaultReminderMins.collectAsStateWithLifecycle()
    val lockTimezone     by viewModel.lockTimezone.collectAsStateWithLifecycle()
    val homeTimezone     by viewModel.homeTimezone.collectAsStateWithLifecycle()
    val bypassDnd        by viewModel.bypassDnd.collectAsStateWithLifecycle()
    val showPastEvents   by viewModel.showPastEvents.collectAsStateWithLifecycle()
    val hideDeclined     by viewModel.hideDeclined.collectAsStateWithLifecycle()
    val use24h           by viewModel.use24HourTime.collectAsStateWithLifecycle()
    val multiDayCount    by viewModel.multiDayCount.collectAsStateWithLifecycle()
    val showWeather      by viewModel.showWeather.collectAsStateWithLifecycle()
    val weatherSyncStatus by viewModel.weatherSyncStatus.collectAsStateWithLifecycle()

    var showBatchImport by remember { mutableStateOf(false) }
    if (showBatchImport) {
        BatchImportScreen(onBack = { showBatchImport = false }, themeMode = effectiveThemeMode)
        return
    }

    // Permission launcher: request ACCESS_FINE_LOCATION, then sync if granted
    val context = LocalContext.current
    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.forceSyncWeather()
    }
    fun requestSyncWithPermission() {
        val granted = context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.forceSyncWeather()
        else locationPermLauncher.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(stBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top bar
        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = stText)
            }
            Text("Settings", color = stText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = stDiv, thickness = 0.5.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            // ── VIEW ─────────────────────────────────────────────────────────
            SettingsSection("VIEW")
            SettingDropdown(
                label    = "Default view",
                value    = defaultView,
                options  = CalendarViewMode.entries.map { it.name },
                onSelect = viewModel::setDefaultView
            )
            SettingDropdown(
                label    = "First day of week",
                value    = firstDow,
                options  = listOf("SUNDAY", "MONDAY"),
                onSelect = viewModel::setFirstDayOfWeek
            )
            SettingToggle("Show week numbers", showWeekNumbers, viewModel::setShowWeekNumbers)
            SettingToggle("24-hour time", use24h, viewModel::setUse24HourTime)
            SettingToggle("Show weather", showWeather, viewModel::setShowWeather)

            // Force weather sync button (Samsung One UI style rounded pill)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(CircleShape)
                    .background(stAccent)
                    .clickable { requestSyncWithPermission() }
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text       = weatherSyncStatus ?: "Force Sync Weather Now",
                    color      = if (effectiveThemeMode == "LIGHT") Color(0xFF14314F) else Color(0xFF000000),
                    fontWeight = FontWeight.SemiBold,
                    fontSize   = 14.sp
                )
            }

            // Multi-day count slider
            SettingsLabel("Multi-day range: $multiDayCount days")
            Slider(
                value         = multiDayCount.toFloat(),
                onValueChange = { viewModel.setMultiDayCount(it.toInt()) },
                valueRange    = 1f..14f,
                steps         = 12,
                colors        = SliderDefaults.colors(
                    thumbColor = stAccent,
                    activeTrackColor = stAccent,
                    inactiveTrackColor = stDiv,
                    activeTickColor = stAccent.copy(alpha = 0.55f),
                    inactiveTickColor = stDiv
                ),
                modifier      = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )

            // ── EVENTS ───────────────────────────────────────────────────────
            SettingsSection("EVENTS")
            SettingsLabel("Default duration: $defaultDuration min")
            Slider(
                value         = defaultDuration.toFloat(),
                onValueChange = { viewModel.setDefaultDurationMins(it.toInt()) },
                valueRange    = 15f..480f,
                steps         = 30,
                colors        = SliderDefaults.colors(
                    thumbColor = stAccent,
                    activeTrackColor = stAccent,
                    inactiveTrackColor = stDiv,
                    activeTickColor = stAccent.copy(alpha = 0.55f),
                    inactiveTickColor = stDiv
                ),
                modifier      = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )
            SettingsLabel("Default reminder: $defaultReminder min before")
            Slider(
                value         = defaultReminder.toFloat(),
                onValueChange = { viewModel.setDefaultReminderMins(it.toInt()) },
                valueRange    = 0f..120f,
                steps         = 23,
                colors        = SliderDefaults.colors(
                    thumbColor = stAccent,
                    activeTrackColor = stAccent,
                    inactiveTrackColor = stDiv,
                    activeTickColor = stAccent.copy(alpha = 0.55f),
                    inactiveTickColor = stDiv
                ),
                modifier      = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )
            SettingToggle("Show past events", showPastEvents, viewModel::setShowPastEvents)
            SettingToggle("Hide declined events", hideDeclined, viewModel::setHideDeclined)

            // ── TIMEZONE ─────────────────────────────────────────────────────
            SettingsSection("TIMEZONE")
            SettingToggle("Lock event timezone", lockTimezone, viewModel::setLockTimezone)
            SettingItem(label = "Home timezone", detail = homeTimezone, onClick = {})

            // ── NOTIFICATIONS ────────────────────────────────────────────────
            SettingsSection("NOTIFICATIONS")
            SettingToggle("Bypass Do Not Disturb", bypassDnd, viewModel::setBypassDnd)

            // ── APPEARANCE ───────────────────────────────────────────────────
            SettingsSection("APPEARANCE")
            SettingsLabel("Theme")
            Row(
                modifier              = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("LIGHT" to "Light", "DARK" to "Dark", "OLED" to "OLED Black").forEach { (id, label) ->
                    val selected = effectiveThemeMode == id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .background(if (selected) stAccent else stSurf)
                            .clickable { (onThemeModeChange ?: viewModel::setThemeMode)(id) }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text       = label,
                            color      = if (selected) {
                                if (effectiveThemeMode == "LIGHT") Color(0xFF14314F) else Color.White
                            } else stDim,
                            fontSize   = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign  = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            // ── BATCH IMPORT ──────────────────────────────────────────────
            SettingsSection("BATCH IMPORT")
            SettingItem(
                label   = "Import calendar file",
                detail  = ".ics / iCal",
                onClick = { showBatchImport = true }
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ─── Component helpers ────────────────────────────────────────────────────────

@Composable
private fun SettingsSection(title: String) {
    Column {
        Spacer(Modifier.height(16.dp))
        Text(
            text     = title,
            color    = stAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        HorizontalDivider(color = stDiv, thickness = 0.5.dp)
    }
}

@Composable
private fun SettingsLabel(text: String) {
    Text(
        text     = text,
        color    = stDim,
        fontSize = 12.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingToggle(label: String, value: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier          = Modifier.fillMaxWidth()
            .clickable { onToggle(!value) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = stText, fontSize = 14.sp)
        Switch(
            checked         = value,
            onCheckedChange = onToggle,
            colors          = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = stAccent,
                checkedBorderColor = stAccent,
                uncheckedThumbColor = if (stBg.luminance() > 0.5f) Color.White else Color(0xFFDDDDDD),
                uncheckedTrackColor = stDiv,
                uncheckedBorderColor = stDiv
            )
        )
    }
}

@Composable
private fun SettingItem(label: String, detail: String, onClick: () -> Unit) {
    Row(
        modifier          = Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = stText, fontSize = 14.sp)
        Text(detail, color = stDim, fontSize = 13.sp)
    }
}

@Composable
private fun SettingDropdown(
    label   : String,
    value   : String,
    options : List<String>,
    onSelect: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(label, color = stDim, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { opt ->
                val sel = opt == value
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .background(if (sel) stAccent else stSurf)
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text     = opt[0] + opt.drop(1).lowercase(),
                        color    = if (sel) {
                            if (stBg.luminance() > 0.5f) Color(0xFF14314F) else Color.White
                        } else stDim,
                        fontSize = 12.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
