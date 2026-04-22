package com.example.calzone.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.event.CreateEventSheet
import com.example.calzone.ui.event.DayPreviewSheet
import com.example.calzone.ui.event.EventDetailSheet
import com.example.calzone.ui.event.RecycleBinSheet
import com.example.calzone.ui.event.SearchSheet
import com.example.calzone.ui.foldable.CoverScreenCalendar
import com.example.calzone.ui.foldable.FlexModeLayout
import com.example.calzone.ui.foldable.FoldTwoPaneLayout
import com.example.calzone.ui.foldable.FoldingState
import com.example.calzone.ui.foldable.rememberFoldingState
import com.example.calzone.data.sync.EventSharePayload
import com.example.calzone.ui.sync.IncomingSharedEventSheet
import com.example.calzone.ui.viewmodel.CalendarViewMode
import com.example.calzone.ui.viewmodel.CalzoneViewModel
import com.example.calzone.ui.viewmodel.UiState
import com.example.calzone.ui.settings.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTimeTextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

// --- Design tokens — mutableStateOf so CompositionLocal isn't needed ----------
// Updated synchronously in CalzoneDashboard() based on the effective user theme.

private var CAL_BG        by mutableStateOf(Color(0xFF000000))  // True AMOLED Black
private var CAL_SURFACE   by mutableStateOf(Color(0xFF0D0D0D))  // Near-black surface
private var CAL_CARD      by mutableStateOf(Color(0xFF1A1A1A))  // Card / elevated surface
private var CAL_DRAWER_BG by mutableStateOf(Color(0xFF0D0D0D))  // Drawer background
private var CAL_DIVIDER   by mutableStateOf(Color(0xFF2C2C2C))  // One UI subtle divider
private var CAL_TEXT      by mutableStateOf(Color(0xFFFFFFFF))  // Pure white
private var CAL_TEXT_DIM  by mutableStateOf(Color(0xFFAAAAAA))  // Secondary text
private var CAL_ACCENT    by mutableStateOf(Color(0xFF6CB4F5))  // Samsung Blue
private var CAL_TIME_LINE by mutableStateOf(Color(0xFFE74C3C))  // Real-time indicator
private var CAL_SUN_RED   by mutableStateOf(Color(0xFFE74C3C))  // Sunday / holiday red

val EVENT_PALETTE = listOf(
    "#4285F4", "#EA4335", "#34A853", "#FBBC04",
    "#FF6D00", "#9C27B0", "#00BCD4", "#795548"
)

private const val CENTER = Int.MAX_VALUE / 2

// --- Helpers ------------------------------------------------------------------

fun parseEventColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
}.getOrDefault(CAL_ACCENT)


internal fun eventStartTime(ev: EventEntity): LocalTime? = runCatching {
    OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalTime()
}.getOrNull()

internal fun eventEndTime(ev: EventEntity): LocalTime? = runCatching {
    OffsetDateTime.parse(ev.endTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalTime()
}.getOrNull()

internal fun topDp(ev: EventEntity, hh: Float): Float {
    val t = eventStartTime(ev) ?: return 0f
    return (t.hour + t.minute / 60f) * hh
}

internal fun heightDp(ev: EventEntity, hh: Float): Float {
    val s = eventStartTime(ev) ?: return hh
    val e = eventEndTime(ev) ?: return hh
    val mins = ((e.toSecondOfDay() - s.toSecondOfDay()) / 60f).coerceAtLeast(15f)
    return (mins / 60f * hh).coerceAtLeast(hh * 0.3f)
}

internal fun hourLabel(h: Int, use24: Boolean) = when {
    use24   -> String.format("%02d:00", h)
    h == 0  -> "12 AM"
    h < 12  -> "$h AM"
    h == 12 -> "12 PM"
    else    -> "${h - 12} PM"
}

private val DAY_ABBREVS = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

/** Tracks today button taps so cells can animate their today circle. */
private val LocalTodayPopTrigger = compositionLocalOf { 0 }

/** Returns the most contextually useful date for "Add on MM DD" label. */
private fun addOnDate(
    viewMode      : CalendarViewMode,
    displayedDate : LocalDate,
    today         : LocalDate
): LocalDate = when (viewMode) {
    CalendarViewMode.MONTH -> {
        val ym = YearMonth.of(displayedDate.year, displayedDate.month)
        if (ym == YearMonth.from(today)) today else ym.atDay(1)
    }
    CalendarViewMode.WEEK -> {
        val weekStart = displayedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val weekEnd   = weekStart.plusDays(6)
        if (today in weekStart..weekEnd) today else weekStart
    }
    CalendarViewMode.DAY    -> displayedDate
    CalendarViewMode.AGENDA -> displayedDate
    CalendarViewMode.YEAR   -> today
}

// --- Root ---------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalzoneDashboard(
    incomingSharedText: String? = null,
    onIncomingSharedHandled: () -> Unit = {},
    viewModel: CalzoneViewModel = hiltViewModel()
) {
    val settingsVm: SettingsViewModel = hiltViewModel()
    val persistedThemeMode by settingsVm.themeMode.collectAsStateWithLifecycle()
    var themeModeOverride by remember { mutableStateOf<String?>(null) }
    val themeMode = themeModeOverride ?: persistedThemeMode

    LaunchedEffect(persistedThemeMode, themeModeOverride) {
        if (persistedThemeMode != null && persistedThemeMode == themeModeOverride) {
            themeModeOverride = null
        }
    }

    if (themeMode == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        )
        return
    }

    val tBg     = when (themeMode) { "LIGHT" -> Color(0xFFFAFAFA); "DARK" -> Color(0xFF1C1C1E); else -> Color(0xFF000000) }
    val tSurf   = when (themeMode) { "LIGHT" -> Color(0xFFF2F2F7); "DARK" -> Color(0xFF2C2C2E); else -> Color(0xFF0D0D0D) }
    val tCard   = when (themeMode) { "LIGHT" -> Color(0xFFE5E5EA); "DARK" -> Color(0xFF3A3A3C); else -> Color(0xFF1A1A1A) }
    val tDrawer = when (themeMode) { "LIGHT" -> Color(0xFFF2F2F7); "DARK" -> Color(0xFF2C2C2E); else -> Color(0xFF0D0D0D) }
    val tDiv    = when (themeMode) { "LIGHT" -> Color(0xFFD1D1D6); "DARK" -> Color(0xFF48484A); else -> Color(0xFF2C2C2C) }
    val tText   = when (themeMode) { "LIGHT" -> Color(0xFF1C1C1E); else -> Color(0xFFFFFFFF) }
    val tDim    = when (themeMode) { "LIGHT" -> Color(0xFF6C6C70); "DARK" -> Color(0xFF8E8E93); else -> Color(0xFFAAAAAA) }
    val tAccent = when (themeMode) { "LIGHT" -> Color(0xFF4B9DFF); else -> Color(0xFF6CB4F5) }
    val tLine   = when (themeMode) { "LIGHT" -> Color(0xFFD32F2F); "DARK" -> Color(0xFFE57373); else -> Color(0xFFE74C3C) }
    CAL_BG = tBg; CAL_SURFACE = tSurf; CAL_CARD = tCard; CAL_DRAWER_BG = tDrawer
    CAL_DIVIDER = tDiv; CAL_TEXT = tText; CAL_TEXT_DIM = tDim
    CAL_ACCENT = tAccent; CAL_TIME_LINE = tLine; CAL_SUN_RED = tLine

    val viewMode      by viewModel.viewMode.collectAsStateWithLifecycle()
    val selectedDate  by viewModel.selectedDate.collectAsStateWithLifecycle()
    val eventsRaw     by viewModel.events.collectAsStateWithLifecycle()
    val uiState       by viewModel.uiState.collectAsStateWithLifecycle()
    val jsonText      by viewModel.jsonInputText.collectAsStateWithLifecycle()
    val selectedEvent by viewModel.selectedEvent.collectAsStateWithLifecycle()
    val use24h        by viewModel.use24HourTime.collectAsStateWithLifecycle()
    val deletedEvents by viewModel.deletedEvents.collectAsStateWithLifecycle()
    val searchQuery   by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val lockTimezone  by viewModel.lockTimezone.collectAsStateWithLifecycle()

    val events        = remember(eventsRaw) { eventsRaw.map { it.event } }
    // -- Use RRULE-expanded events for correct recurring event display --------
    val expandedByDate by viewModel.expandedEventsByDate.collectAsStateWithLifecycle()
    val eventsByDate   = remember(expandedByDate) {
        expandedByDate.mapValues { (_, items) -> items.map { it.event } }
    }

    val today   = remember { LocalDate.now() }
    val haptic  = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope       = rememberCoroutineScope()

    // -- Overlay state ----------------------------------------------------------
    var showCreate     by remember { mutableStateOf(false) }
    var showDevTools   by remember { mutableStateOf(false) }
    var showSearch     by remember { mutableStateOf(false) }
    var showTrash      by remember { mutableStateOf(false) }
    var showSettings   by remember { mutableStateOf(false) }
    var showBranches   by remember { mutableStateOf(false) }
    var showP2pSync    by remember { mutableStateOf(false) }
    var showSPenCanvas by remember { mutableStateOf(false) }
    var dayPreviewDate by remember { mutableStateOf<LocalDate?>(null) }
    var pendingSharedText by remember { mutableStateOf<String?>(incomingSharedText) }

    LaunchedEffect(incomingSharedText) {
        if (!incomingSharedText.isNullOrBlank()) pendingSharedText = incomingSharedText
    }

    val incomingSharedEvent = remember(pendingSharedText) {
        EventSharePayload.fromShareText(pendingSharedText)
    }
    var displayedDate  by remember { mutableStateOf(selectedDate) }
    var todayBounce    by remember { mutableIntStateOf(0) }

    // -- Samsung Fold / Flip adaptive state ------------------------------------
    val foldState by rememberFoldingState()

    LaunchedEffect(uiState) {
        when (val s = uiState) {
            is UiState.Error   -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                snackbar.showSnackbar(s.message)
                viewModel.resetState()
            }
            is UiState.Success -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            else               -> {}
        }
    }

    val drawerScrimColor = when (themeMode) {
        "LIGHT" -> Color(0xB3000000)
        "DARK" -> Color(0x99000000)
        else -> Color(0x99000000)
    }

    ModalNavigationDrawer(
        drawerState   = drawerState,
        drawerContent = {
            CalzoneDrawer(
                themeMode       = themeMode,
                viewMode        = viewMode,
                lockTimezone    = lockTimezone,
                deletedCount    = deletedEvents.size,
                onDismiss       = { scope.launch { drawerState.close() } },
                onToggleLockTz  = { viewModel.toggleLockTimezone() },
                onSearchClick    = { showSearch = true; scope.launch { drawerState.close() } },
                onTrashClick     = { showTrash = true; scope.launch { drawerState.close() } },
                onDevToolsClick  = { showDevTools = true; scope.launch { drawerState.close() } },
                onBranchesClick  = { showBranches = true; scope.launch { drawerState.close() } },
                onP2pSyncClick   = { showP2pSync = true; scope.launch { drawerState.close() } },
                onSettingsClick  = { showSettings = true; scope.launch { drawerState.close() } }
            )
        },
        scrimColor = drawerScrimColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(if (drawerState.targetValue != DrawerValue.Closed || drawerState.isAnimationRunning) 16.dp else 0.dp)
        ) {
            Scaffold(
                modifier            = Modifier.fillMaxSize(),
                containerColor      = CAL_BG,
                contentWindowInsets = WindowInsets(0),
                snackbarHost        = { SnackbarHost(snackbar) },
                topBar = {
                    CalendarTopBar(
                        displayedDate   = displayedDate,
                        today           = today,
                        viewMode        = viewMode,
                        onMenuClick     = { scope.launch { drawerState.open() } },
                        onTodayClick    = {
                            viewModel.selectedDate.value = today
                            displayedDate = today
                            viewModel.viewMode.value = CalendarViewMode.MONTH
                            todayBounce++
                        },
                        onSearchClick   = { showSearch = true },
                        onSPenClick     = { showSPenCanvas = true },
                        onDevToolsClick = { showDevTools = true }
                    )
                }
            ) { pad ->
                // --- Local helper: reusable calendar content ------------------
                @Composable
                fun CalendarGrid(modifier: Modifier = Modifier) {
                    Column(modifier = modifier) {
                        // M/W/D pills — left-aligned, between title and day-of-week header
                        if (viewMode != CalendarViewMode.AGENDA && viewMode != CalendarViewMode.YEAR) {
                            Row(modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CAL_SURFACE)
                                        .padding(2.dp)
                                ) {
                                    listOf(
                                        CalendarViewMode.MONTH to "Month",
                                        CalendarViewMode.WEEK  to "Week",
                                        CalendarViewMode.DAY   to "Day"
                                    ).forEach { (mode, label) ->
                                        val active = mode == viewMode
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) CAL_ACCENT else Color.Transparent)
                                                .clickable(
                                                    indication = null,
                                                    interactionSource = remember { MutableInteractionSource() }
                                                ) { viewModel.viewMode.value = mode }
                                                .padding(horizontal = 13.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text       = label,
                                                fontSize   = 12.sp,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                color      = if (active) Color.White else CAL_TEXT_DIM
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (viewMode == CalendarViewMode.MONTH) DayOfWeekHeader()
                        AnimatedContent(
                            targetState    = viewMode,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label          = "view_switch",
                            modifier       = Modifier.weight(1f)
                        ) { mode ->
                            when (mode) {
                                CalendarViewMode.YEAR -> YearViewPager(
                                    today           = today,
                                    selectedDate    = selectedDate,
                                    eventsByDate    = eventsByDate,
                                    onMonthTap      = { ym ->
                                        viewModel.selectedDate.value = ym.atDay(1)
                                        displayedDate = ym.atDay(1)
                                        viewModel.viewMode.value = CalendarViewMode.MONTH
                                    },
                                    onVisibleChange = { year ->
                                        displayedDate = LocalDate.of(year, 1, 1)
                                    },
                                    modifier        = Modifier.fillMaxSize()
                                )
                                CalendarViewMode.MONTH -> MonthViewPager(
                                    today           = today,
                                    selectedDate    = selectedDate,
                                    eventsByDate    = eventsByDate,
                                    onDayTap        = { date ->
                                        viewModel.selectedDate.value = date
                                        dayPreviewDate = date
                                    },
                                    onDayDoubleTap  = { date ->
                                        viewModel.selectedDate.value = date
                                        showCreate = true
                                    },
                                    onVisibleChange = { ym ->
                                        displayedDate = ym.atDay(1)
                                    },
                                    modifier        = Modifier.fillMaxSize()
                                )
                                CalendarViewMode.WEEK -> WeekViewPager(
                                    today           = today,
                                    anchor          = selectedDate,
                                    eventsByDate    = eventsByDate,
                                    use24h          = use24h,
                                    onDayTap        = {
                                        viewModel.selectedDate.value = it
                                        displayedDate = it
                                        viewModel.viewMode.value = CalendarViewMode.DAY
                                    },
                                    onVisibleChange = { d -> displayedDate = d },
                                    onEventTap      = { viewModel.selectedEvent.value = it },
                                    modifier        = Modifier.fillMaxSize()
                                )
                                CalendarViewMode.DAY -> DayViewPager(
                                    today         = today,
                                    anchor        = selectedDate,
                                    eventsByDate  = eventsByDate,
                                    use24h        = use24h,
                                    onDateChanged = {
                                        viewModel.selectedDate.value = it
                                        displayedDate = it
                                    },
                                    onEventTap    = { viewModel.selectedEvent.value = it },
                                    modifier      = Modifier.fillMaxSize()
                                )
                                CalendarViewMode.AGENDA -> AgendaView(
                                    events              = expandedByDate,
                                    today               = today,
                                    themeMode           = themeMode,
                                    onEventTap          = { viewModel.selectedEvent.value = it },
                                    onVisibleDateChange = { displayedDate = it },
                                    modifier            = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // --- Fold / flip routing --------------------------------------
                when (val fold = foldState) {
                    // -- Z Flip / Z Fold outer cover screen --------------------
                    is FoldingState.CoverScreen -> CoverScreenCalendar(
                        today    = today,
                        events   = events,
                        onAddTap = { showCreate = true },
                        onTap    = {},
                        modifier = Modifier.fillMaxSize().padding(pad)
                    )
                    // -- Z Fold fully unfolded � two-pane ---------------------
                    is FoldingState.FoldUnfolded -> FoldTwoPaneLayout(
                        hingeWidthPx = fold.hingeWidthPx,
                        leftFraction = 0.45f,
                        modifier     = Modifier.fillMaxSize().padding(pad),
                        leftContent  = {
                            CalendarGrid(Modifier.fillMaxSize())
                        },
                        rightContent = {
                            FoldDetailPanel(
                                selectedDate  = selectedDate,
                                events        = eventsByDate[selectedDate] ?: emptyList(),
                                use24h        = use24h,
                                onEventTap    = { viewModel.selectedEvent.value = it },
                                onCreateEvent = { showCreate = true },
                                modifier      = Modifier.fillMaxSize()
                            )
                        }
                    )

                    // -- Z Fold / Flip table-top Flex Mode ---------------------
                    is FoldingState.FlexHorizontal -> FlexModeLayout(
                        hingeTopPx    = fold.hingeTopPx,
                        hingeHeightPx = fold.hingeHeightPx,
                        modifier      = Modifier.fillMaxSize().padding(pad),
                        topContent    = {
                            CalendarGrid(Modifier.fillMaxSize())
                        },
                        bottomContent = {
                            FoldFlexBottomPanel(
                                today         = today,
                                displayedDate = displayedDate,
                                viewMode      = viewMode,
                                onCreateEvent = { showCreate = true },
                                onViewChange  = { viewModel.viewMode.value = it },
                                onMenuClick   = { scope.launch { drawerState.open() } },
                                onSearchClick = { showSearch = true },
                                onSPenClick   = { showSPenCanvas = true },
                                onDevToolsClick = { showDevTools = true },
                                modifier      = Modifier.fillMaxSize()
                            )
                        }
                    )

                    // -- Z Fold book mode (vertical hinge, half-open) ----------
                    is FoldingState.FlexVertical -> FoldTwoPaneLayout(
                        hingeWidthPx = fold.hingeWidthPx,
                        leftFraction = 0.50f,
                        modifier     = Modifier.fillMaxSize().padding(pad),
                        leftContent  = {
                            CalendarGrid(Modifier.fillMaxSize())
                        },
                        rightContent = {
                            FoldDetailPanel(
                                selectedDate  = selectedDate,
                                events        = eventsByDate[selectedDate] ?: emptyList(),
                                use24h        = use24h,
                                onEventTap    = { viewModel.selectedEvent.value = it },
                                onCreateEvent = { showCreate = true },
                                modifier      = Modifier.fillMaxSize()
                            )
                        }
                    )

                    // -- Normal single-pane (phone / Flip fully open) ----------
                    else -> CompositionLocalProvider(LocalTodayPopTrigger provides todayBounce) {
                        // Add bottom padding so the grid doesn't go behind the floating "Add on" pill
                        CalendarGrid(
                            Modifier.fillMaxSize().padding(pad)
                                .padding(bottom = if (viewMode != CalendarViewMode.AGENDA && viewMode != CalendarViewMode.YEAR) 78.dp else 0.dp)
                        )
                    }
                }
            }

            // --- Samsung One UI � bottom "Add on [date] +" pill --------------
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(CAL_CARD)
                        .clickable { showCreate = true }
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text       = "Add on ${DateTimeFormatter.ofPattern("MMM d").format(addOnDate(viewMode, displayedDate, today))}",
                            color      = CAL_TEXT,
                            fontSize   = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = CAL_TEXT,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // S Pen canvas overlay � full-screen drawing layer
            if (showSPenCanvas) {
                CanvasAnnotationLayer(
                    visibleDate = selectedDate,
                    dao         = viewModel.calzoneDao,
                    modifier    = Modifier.fillMaxSize(),
                    onDone      = { showSPenCanvas = false }
                )
            }
        }
    }

    // -- Sheets / overlays ------------------------------------------------------

    dayPreviewDate?.let { previewDate ->
        val previewEvents = eventsByDate[previewDate] ?: emptyList()
        DayPreviewSheet(
            date       = previewDate,
            events     = previewEvents,
            onDismiss  = { dayPreviewDate = null },
            onGoToDay  = { date ->
                viewModel.selectedDate.value = date
                displayedDate = date
                viewModel.viewMode.value = CalendarViewMode.DAY
            },
            onAddClick = {
                viewModel.selectedDate.value = previewDate
                dayPreviewDate = null
                showCreate = true
            },
            onEventTap = { viewModel.selectedEvent.value = it }
        )
    }

    if (selectedEvent != null) {
        EventDetailSheet(
            event     = selectedEvent!!,
            onDismiss = { viewModel.selectedEvent.value = null },
            onDelete  = { ev, mode ->
                // TODO: Implement mode handling in ViewModel
                viewModel.deleteEvent(ev)
                viewModel.selectedEvent.value = null
            }
        )
    }

    if (showCreate) {
        CreateEventSheet(
            initialDate = selectedDate,
            onDismiss   = { showCreate = false },
            onSave      = { title, desc, color, startMs, endMs, allDay, reminderMins, rrule ->
                viewModel.createLocalEvent(title, desc, color, startMs, endMs, allDay, reminderMins, rrule)
                showCreate = false
            }
        )
    }

    if (showSearch) {
        SearchSheet(
            query         = searchQuery,
            onQueryChange = { viewModel.searchQuery.value = it },
            results       = searchResults,
            onDismiss     = { showSearch = false; viewModel.searchQuery.value = "" },
            onEventTap    = { viewModel.selectedEvent.value = it }
        )
    }

    if (showTrash) {
        RecycleBinSheet(
            events    = deletedEvents,
            onDismiss = { showTrash = false },
            onRestore = { viewModel.restoreEvent(it) },
            onPurge   = { viewModel.purgeTrash() }
        )
    }

    if (showDevTools) {
        Dialog(onDismissRequest = {
            showDevTools = false
            viewModel.resetState()
            viewModel.jsonInputText.value = ""
        }) {
            DevToolsIsland(
                jsonText  = jsonText,
                uiState   = uiState,
                viewModel = viewModel,
                onDismiss = {
                    showDevTools = false
                    viewModel.resetState()
                    viewModel.jsonInputText.value = ""
                }
            )
        }
    }

    if (showSettings) {
        com.example.calzone.ui.settings.SettingsScreen(
            onBack = { showSettings = false },
            themeMode = themeMode,
            onThemeModeChange = {
                themeModeOverride = it
                settingsVm.setThemeMode(it)
            }
        )
    }

    if (showBranches) {
        com.example.calzone.ui.branch.BranchManagerSheet(
            onDismiss = { showBranches = false },
            themeMode = themeMode
        )
    }

    if (showP2pSync) {
        com.example.calzone.ui.sync.P2pSyncSheet(
            onDismiss = { showP2pSync = false },
            themeMode = themeMode
        )
    }

    incomingSharedEvent?.let { payload ->
        IncomingSharedEventSheet(
            payload = payload,
            themeMode = themeMode,
            onImport = { title, reminderMinutes ->
                viewModel.createLocalEvent(
                    title = title,
                    description = payload.description,
                    colorHex = payload.uiColorHex,
                    startMillis = payload.startMillis,
                    endMillis = payload.endMillis,
                    isAllDay = payload.isAllDay,
                    reminderOffsetMinutes = reminderMinutes,
                    recurrenceRule = payload.recurrenceRule
                )
                pendingSharedText = null
                onIncomingSharedHandled()
            },
            onDismiss = {
                pendingSharedText = null
                onIncomingSharedHandled()
            }
        )
    }
}

// --- Navigation drawer --------------------------------------------------------

@Composable
private fun CalzoneDrawer(
    themeMode       : String,
    viewMode        : CalendarViewMode,
    lockTimezone    : Boolean,
    deletedCount    : Int,
    onDismiss       : () -> Unit,
    onToggleLockTz  : () -> Unit,
    onSearchClick   : () -> Unit,
    onTrashClick    : () -> Unit,
    onDevToolsClick : () -> Unit,
    onBranchesClick : () -> Unit,
    onP2pSyncClick  : () -> Unit,
    onSettingsClick : () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLargeFoldLayout = configuration.screenWidthDp >= 700
    val drawerWidthFraction = if (isLargeFoldLayout) 0.46f else 0.82f
    val drawerCornerRadius = 16.dp
    val drawerSurfaceAlpha = 0.94f
    val drawerBlurRadius = 16.dp

    ModalDrawerSheet(
        drawerContainerColor = Color.Transparent,
        drawerContentColor   = CAL_TEXT,
        drawerShape          = RoundedCornerShape(drawerCornerRadius),
        modifier             = Modifier
            .fillMaxHeight()
            .fillMaxWidth(drawerWidthFraction)
            .padding(start = if (isLargeFoldLayout) 20.dp else 0.dp, top = 0.dp, bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(drawerCornerRadius))
        ) {
            // Background blur layer (underneath the content)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CAL_DRAWER_BG.copy(alpha = drawerSurfaceAlpha))
                    .blur(drawerBlurRadius)
            )

            // Content layer (NOT blurred)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Menu, null, tint = CAL_TEXT, modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, null, tint = CAL_TEXT, modifier = Modifier.size(24.dp))
                    }
                }

                DrawerSearchBar(
                    onClick = onSearchClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                DrawerDottedDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))

                DrawerSectionLabel("VIEWS")
                CalendarViewMode.entries.forEach { mode ->
                    DrawerViewItem(
                        label    = drawerViewLabel(mode),
                        selected = viewMode == mode,
                        onClick  = {
                            // View switching handled via top bar/gestures
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                DrawerDottedDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))

                DrawerSectionLabel("MY CALENDARS")

                listOf("#4285F4" to "Personal", "#34A853" to "Work", "#EA4335" to "Birthdays")
                    .forEach { (hex, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {}
                                .padding(horizontal = 22.dp, vertical = 11.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(12.dp).clip(CircleShape)
                                    .background(parseEventColor(hex))
                            )
                            Text(label, fontSize = 14.sp, color = CAL_TEXT)
                        }
                    }

                DrawerDottedDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onToggleLockTz() }
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Settings, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lock time zone", fontSize = 14.sp, color = CAL_TEXT)
                        Text(
                            if (lockTimezone) "Events keep saved zone" else "Auto-adjust to local zone",
                            fontSize = 11.sp, color = CAL_TEXT_DIM
                        )
                    }
                    ToggleChip(on = lockTimezone)
                }

                DrawerDottedDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))

                NavigationDrawerItem(
                    label  = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Recycle Bin", fontSize = 14.sp)
                            if (deletedCount > 0) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(18.dp).clip(CircleShape)
                                        .background(CAL_TEXT_DIM.copy(alpha = 0.3f))
                                ) { Text(deletedCount.toString(), fontSize = 9.sp, color = CAL_TEXT_DIM) }
                            }
                        }
                    },
                    icon     = { Icon(Icons.Default.DeleteSweep, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp)) },
                    selected = false,
                    onClick  = onTrashClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    colors   = drawerItemColors()
                )
                NavigationDrawerItem(
                    label    = { Text("JSON Calendar Addition", fontSize = 13.sp, color = CAL_TEXT_DIM) },
                    icon     = { Icon(Icons.Default.Code, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(18.dp)) },
                    selected = false,
                    onClick  = onDevToolsClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    colors   = drawerItemColors()
                )
                NavigationDrawerItem(
                    label    = { Text("Schedule Branches", fontSize = 14.sp) },
                    icon     = { Icon(Icons.Default.AccountTree, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp)) },
                    selected = false,
                    onClick  = onBranchesClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    colors   = drawerItemColors()
                )
                NavigationDrawerItem(
                    label    = { Text("Nearby Share", fontSize = 14.sp) },
                    icon     = { Icon(Icons.Default.Bluetooth, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp)) },
                    selected = false,
                    onClick  = onP2pSyncClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    colors   = drawerItemColors()
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DrawerDottedDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        drawLine(
            color = CAL_TEXT.copy(alpha = 0.58f),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 16f), 0f)
        )
    }
}

@Composable
private fun DrawerSearchBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CAL_CARD.copy(alpha = 0.94f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Default.Search, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp))
        Text("Search", color = CAL_TEXT_DIM, fontSize = 15.sp)
    }
}

@Composable
private fun DrawerViewItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) CAL_CARD.copy(alpha = 0.98f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            Icons.Default.CalendarToday,
            null,
            tint = if (selected) CAL_TEXT else CAL_TEXT.copy(alpha = 0.95f),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = CAL_TEXT,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

private fun drawerViewLabel(mode: CalendarViewMode): String = when (mode) {
    CalendarViewMode.AGENDA -> "Schedule"
    else -> mode.name[0] + mode.name.drop(1).lowercase()
}

@Composable private fun DrawerSectionLabel(text: String) {
    Text(
        text       = text,
        fontSize   = 11.sp,
        color      = CAL_TEXT_DIM,
        fontWeight = FontWeight.SemiBold,
        modifier   = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
    )
}

@Composable private fun ToggleChip(on: Boolean) {
    Box(
        modifier = Modifier.size(width = 38.dp, height = 22.dp)
            .clip(CircleShape)
            .background(if (on) CAL_ACCENT else CAL_DIVIDER)
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) { Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color.White)) }
}

@Composable private fun drawerItemColors() = NavigationDrawerItemDefaults.colors(
    selectedContainerColor   = CAL_CARD.copy(alpha = 0.96f),
    unselectedContainerColor = Color.Transparent,
    selectedTextColor        = CAL_TEXT,
    unselectedTextColor      = CAL_TEXT,
    selectedIconColor        = CAL_TEXT,
    unselectedIconColor      = CAL_TEXT_DIM
)

// --- Top bar ------------------------------------------------------------------

@Composable
private fun CalendarTopBar(
    displayedDate   : LocalDate,
    today           : LocalDate,
    viewMode        : CalendarViewMode,
    onMenuClick     : () -> Unit,
    onTodayClick    : () -> Unit,
    onSearchClick   : () -> Unit,
    onSPenClick     : () -> Unit,
    onDevToolsClick : () -> Unit
) {
    // Compute view-aware title � Samsung One UI 6.0 shows large bold date context
    val titleText = when (viewMode) {
        CalendarViewMode.YEAR      -> DateTimeFormatter.ofPattern("yyyy").format(displayedDate)
        CalendarViewMode.DAY       -> DateTimeFormatter.ofPattern("MMMM d, yyyy").format(displayedDate)
        else                       -> DateTimeFormatter.ofPattern("MMMM yyyy").format(displayedDate)
    }
    // statusBarsPadding() pushes the TopBar content below the transparent status bar.
    Column(modifier = Modifier.fillMaxWidth().background(CAL_BG).statusBarsPadding()) {
        // ── Main icon row ──────────────────────────────────────────────────────
        Row(
            modifier          = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hamburger — opens side drawer
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, "Menu", tint = CAL_TEXT, modifier = Modifier.size(24.dp))
            }
            // Large bold month / date title
            AnimatedContent(
                targetState    = titleText,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label          = "top_bar_title",
                modifier       = Modifier.weight(1f).padding(start = 4.dp)
            ) { title ->
                Text(
                    text       = title,
                    color      = CAL_TEXT,
                    fontSize   = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            // S Pen — compact Box (saves ~8dp vs IconButton min target)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onSPenClick)
            ) {
                Icon(Icons.Default.Edit, "S Pen", tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp))
            }
            // Search — compact Box
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onSearchClick)
            ) {
                Icon(Icons.Default.Search, "Search", tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp))
            }
            // Dev Tools — code bracket icon, same size as other icons
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onDevToolsClick)
            ) {
                Icon(Icons.Default.Code, "Dev Tools", tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp))
            }
            // Today date badge — static, no ripple, no animation
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(
                        indication        = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onTodayClick() }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .size(width = 28.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CAL_CARD)
                ) {
                    // Accent-coloured header strip (mimics calendar top bar)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .background(CAL_ACCENT)
                    )
                    // Day number centred in the body
                    Box(
                        modifier         = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text       = today.dayOfMonth.toString(),
                            fontSize   = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color      = CAL_TEXT,
                            lineHeight = 11.sp
                        )
                    }
                }
            }
        }
        // ── View-mode pills removed from here (now in CalendarGrid) ──────────────
    }
}

// --- Day-of-week header -------------------------------------------------------

@Composable
private fun DayOfWeekHeader() {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        DAY_ABBREVS.forEachIndexed { i, name ->
            Text(
                text       = name,
                modifier   = Modifier.weight(1f),
                textAlign  = TextAlign.Center,
                fontSize   = 11.sp,
                fontWeight = FontWeight.Medium,
                color      = if (i == 0) CAL_SUN_RED else CAL_TEXT_DIM
            )
        }
    }
    HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp)
}

// --- Year view ----------------------------------------------------------------

@Composable
private fun YearViewPager(
    today        : LocalDate,
    selectedDate : LocalDate,
    eventsByDate : Map<LocalDate, List<EventEntity>>,
    onMonthTap   : (YearMonth) -> Unit,
    onVisibleChange : (Int) -> Unit,
    modifier     : Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val initPage = remember { CENTER + (selectedDate.year - today.year) }
    val pagerState = rememberPagerState(initialPage = initPage) { Int.MAX_VALUE }
    val targetPage by remember(selectedDate.year) {
        derivedStateOf { CENTER + (selectedDate.year - today.year) }
    }

    LaunchedEffect(targetPage) {
        if (pagerState.currentPage != targetPage) pagerState.animateScrollToPage(targetPage)
    }

    LaunchedEffect(pagerState.currentPage) {
        val visibleYear = today.year + (pagerState.currentPage - CENTER)
        onVisibleChange(visibleYear)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    HorizontalPager(state = pagerState, modifier = modifier) { page ->
        val year = today.year + (page - CENTER)
        YearView(
            year = year,
            today = today,
            eventsByDate = eventsByDate,
            onMonthTap = onMonthTap,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun YearView(
    year         : Int,
    today        : LocalDate,
    eventsByDate : Map<LocalDate, List<EventEntity>>,
    onMonthTap   : (YearMonth) -> Unit,
    modifier     : Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier.verticalScroll(scrollState).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (row in 0..3) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (col in 0..2) {
                    val ym = YearMonth.of(year, row * 3 + col + 1)
                    MiniMonthGrid(
                        yearMonth    = ym,
                        today        = today,
                        eventsByDate = eventsByDate,
                        onClick      = { onMonthTap(ym) },
                        modifier     = Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun MiniMonthGrid(
    yearMonth    : YearMonth,
    today        : LocalDate,
    eventsByDate : Map<LocalDate, List<EventEntity>>,
    onClick      : () -> Unit,
    modifier     : Modifier = Modifier
) {
    val isCurrentMonth = yearMonth == YearMonth.from(today)
    val first          = yearMonth.atDay(1)
    val padStart       = first.dayOfWeek.value % 7
    val total          = yearMonth.lengthOfMonth()
    // Always render 6 rows so every card has identical height regardless of month length.
    val rows           = 6

    Column(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(CAL_SURFACE)
            .clickable(onClick = onClick).padding(6.dp)
    ) {
        Text(
            text       = yearMonth.month.getDisplayName(JTimeTextStyle.SHORT, Locale.getDefault()),
            fontSize   = 11.sp,
            fontWeight = if (isCurrentMonth) FontWeight.Bold else FontWeight.Medium,
            color      = if (isCurrentMonth) CAL_ACCENT else CAL_TEXT,
            modifier   = Modifier.padding(bottom = 3.dp)
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            DAY_ABBREVS.forEach { abbrev ->
                Text(
                    text      = abbrev.take(1),
                    modifier  = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize  = 6.sp,
                    color     = CAL_TEXT_DIM
                )
            }
        }
        for (gridRow in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val idx    = gridRow * 7 + col
                    val dayNum = idx - padStart + 1
                    if (dayNum !in 1..total) {
                        // Empty cell — same size as a real cell so the grid stays uniform
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val date      = yearMonth.atDay(dayNum)
                        val isToday   = date == today
                        val evList    = eventsByDate[date]
                        // Most common event color for the day
                        val dominantEvColor = if (!evList.isNullOrEmpty()) {
                            evList.groupingBy { it.uiColorHex ?: "#6CB4F5" }
                                .eachCount()
                                .maxByOrNull { it.value }
                                ?.key
                                ?.let { parseEventColor(it) }
                                ?: CAL_ACCENT
                        } else null
                        // Outer cell keeps layout square; background and text are centered independently.
                        // The fixed-width text box plus slight upward offset compensates for numeral baseline,
                        // which was making the highlight look visually off-center even when the Box math was correct.
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).aspectRatio(1f)
                        ) {
                            if (isToday || dominantEvColor != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(if (isToday) 0.97f else 0.72f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (isToday) CAL_ACCENT
                                            else dominantEvColor!!.copy(alpha = 0.30f)
                                        )
                                )
                            }
                            Text(
                                text     = dayNum.toString(),
                                fontSize = 7.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                lineHeight = 7.sp,
                                textAlign = TextAlign.Center,
                                color    = if (isToday) Color.White else CAL_TEXT.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .fillMaxWidth(0.80f)
                                    .offset(y = (-0.4).dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- Month pager --------------------------------------------------------------

@Composable
private fun MonthViewPager(
    today           : LocalDate,
    selectedDate    : LocalDate,
    eventsByDate    : Map<LocalDate, List<EventEntity>>,
    onDayTap        : (LocalDate) -> Unit,
    onDayDoubleTap  : (LocalDate) -> Unit = {},
    onVisibleChange : (YearMonth) -> Unit,
    modifier        : Modifier = Modifier
) {
    val haptic   = LocalHapticFeedback.current
    val initPage = remember { CENTER + ChronoUnit.MONTHS.between(YearMonth.now(), YearMonth.from(selectedDate)).toInt() }
    val pagerState = rememberPagerState(initialPage = initPage) { Int.MAX_VALUE }

    // Scroll pager when selectedDate changes externally (e.g. Today button while already in Month view)
    val targetPage by remember(selectedDate) {
        derivedStateOf {
            CENTER + ChronoUnit.MONTHS.between(YearMonth.now(), YearMonth.from(selectedDate)).toInt()
        }
    }
    LaunchedEffect(targetPage) {
        if (pagerState.currentPage != targetPage) pagerState.animateScrollToPage(targetPage)
    }

    LaunchedEffect(pagerState.currentPage) {
        val ym = YearMonth.now().plusMonths((pagerState.currentPage - CENTER).toLong())
        onVisibleChange(ym)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    HorizontalPager(state = pagerState, modifier = modifier) { page ->
        val ym = YearMonth.now().plusMonths((page - CENTER).toLong())
        MonthGrid(yearMonth = ym, today = today, eventsByDate = eventsByDate, onDayTap = onDayTap, onDayDoubleTap = onDayDoubleTap)
    }
}

@Composable
private fun MonthGrid(
    yearMonth      : YearMonth,
    today          : LocalDate,
    eventsByDate   : Map<LocalDate, List<EventEntity>>,
    onDayTap       : (LocalDate) -> Unit,
    onDayDoubleTap : (LocalDate) -> Unit = {}
) {
    val first      = yearMonth.atDay(1)
    val padStart   = first.dayOfWeek.value % 7
    val total      = yearMonth.lengthOfMonth()
    val rows       = ((padStart + total) + 6) / 7
    val prevMonthLen = yearMonth.minusMonths(1).lengthOfMonth()

    Column(modifier = Modifier.fillMaxSize()) {
        for (row in 0 until rows) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0..6) {
                    val idx    = row * 7 + col
                    val dayNum = idx - padStart + 1
                    when {
                        dayNum < 1 -> OutMonthDayCell(
                            dayNum   = prevMonthLen + dayNum,
                            modifier = Modifier.weight(1f)
                        )
                        dayNum > total -> OutMonthDayCell(
                            dayNum   = dayNum - total,
                            modifier = Modifier.weight(1f)
                        )
                        else -> {
                            val date      = yearMonth.atDay(dayNum)
                            // O(1) lookup � no filtering
                            val dayEvents = eventsByDate[date] ?: emptyList()
                            DayCell(
                                date        = date,
                                isToday     = date == today,
                                isSun       = col == 0,
                                dayEvents   = dayEvents,
                                onClick     = { onDayTap(date) },
                                onDoubleTap = { onDayDoubleTap(date) },
                                modifier    = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            if (row < rows - 1) HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp)
        }
    }
}

@Composable
private fun OutMonthDayCell(dayNum: Int, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.padding(horizontal = 2.dp, vertical = 3.dp)
    ) {
        Text(text = dayNum.toString(), fontSize = 13.sp, color = CAL_TEXT.copy(alpha = 0.22f))
    }
}

@Composable
private fun DayCell(
    date        : LocalDate,
    isToday     : Boolean,
    isSun       : Boolean,
    dayEvents   : List<EventEntity>,
    onClick     : () -> Unit,
    onDoubleTap : () -> Unit = {},
    modifier    : Modifier = Modifier
) {
    val popTrigger = LocalTodayPopTrigger.current
    val circleAnim = remember { Animatable(26f) }
    LaunchedEffect(popTrigger) {
        if (isToday && popTrigger > 0) {
            circleAnim.animateTo(34f, tween(35))
            circleAnim.animateTo(26f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh))
        }
    }
    val circleSize = circleAnim.value

    Column(
        modifier            = modifier
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap       = { onClick() },
                                        onDoubleTap = { onDoubleTap() }
                                    )
                                }
                                .padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(circleSize.dp).clip(CircleShape)
                               .background(if (isToday) CAL_ACCENT else Color.Transparent)
        ) {
            Text(
                text       = date.dayOfMonth.toString(),
                fontSize   = 13.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color      = when {
                    isToday -> Color.White
                    isSun   -> CAL_SUN_RED
                    else    -> CAL_TEXT
                }
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        dayEvents.take(2).forEach { ev ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(parseEventColor(ev.uiColorHex))
            ) {
                Text(
                    text     = ev.title,
                    fontSize = 8.sp,
                    color    = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
        }
        if (dayEvents.size > 2) {
            Text("+${dayEvents.size - 2}", fontSize = 8.sp, color = CAL_TEXT_DIM)
        }
    }
}

// --- Week pager ---------------------------------------------------------------

@Composable
private fun WeekViewPager(
    today           : LocalDate,
    anchor          : LocalDate,
    eventsByDate    : Map<LocalDate, List<EventEntity>>,
    use24h          : Boolean,
    onDayTap        : (LocalDate) -> Unit,
    onVisibleChange : (LocalDate) -> Unit,
    onEventTap      : (EventEntity) -> Unit,
    modifier        : Modifier = Modifier
) {
    val haptic          = LocalHapticFeedback.current
    val todayWeekStart  = remember { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)) }
    val anchorWeekStart = remember(anchor) { anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)) }
    val initPage        = remember { CENTER + ChronoUnit.WEEKS.between(todayWeekStart, anchorWeekStart).toInt() }
    val pagerState      = rememberPagerState(initialPage = initPage) { Int.MAX_VALUE }
    val targetPage by remember(anchorWeekStart) {
        derivedStateOf { CENTER + ChronoUnit.WEEKS.between(todayWeekStart, anchorWeekStart).toInt() }
    }

    LaunchedEffect(targetPage) {
        if (pagerState.currentPage != targetPage) pagerState.animateScrollToPage(targetPage)
    }

    LaunchedEffect(pagerState.currentPage) {
        val weekStart = todayWeekStart.plusWeeks((pagerState.currentPage - CENTER).toLong())
        onVisibleChange(weekStart)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    HorizontalPager(state = pagerState, modifier = modifier) { page ->
        val weekStart = todayWeekStart.plusWeeks((page - CENTER).toLong())
        val days = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
        ZoomableTimeline(
            days         = days,
            today        = today,
            eventsByDate = eventsByDate,
            use24h       = use24h,
            onDayTap     = onDayTap,
            onEventTap   = onEventTap
        )
    }
}

// --- Day pager ----------------------------------------------------------------

@Composable
private fun DayViewPager(
    today         : LocalDate,
    anchor        : LocalDate,
    eventsByDate  : Map<LocalDate, List<EventEntity>>,
    use24h        : Boolean,
    onDateChanged : (LocalDate) -> Unit,
    onEventTap    : (EventEntity) -> Unit,
    modifier      : Modifier = Modifier
) {
    val haptic     = LocalHapticFeedback.current
    val initPage   = remember { CENTER + ChronoUnit.DAYS.between(today, anchor).toInt() }
    val pagerState = rememberPagerState(initialPage = initPage) { Int.MAX_VALUE }
    val targetPage by remember(anchor) {
        derivedStateOf { CENTER + ChronoUnit.DAYS.between(today, anchor).toInt() }
    }

    LaunchedEffect(targetPage) {
        if (pagerState.currentPage != targetPage) pagerState.animateScrollToPage(targetPage)
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val date = today.plusDays((page - CENTER).toLong())
            onDateChanged(date)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    HorizontalPager(state = pagerState, modifier = modifier) { page ->
        val day = today.plusDays((page - CENTER).toLong())
        ZoomableTimeline(
            days         = listOf(day),
            today        = today,
            eventsByDate = eventsByDate,
            use24h       = use24h,
            onDayTap     = {},
            onEventTap   = onEventTap
        )
    }
}

// --- Zoomable timeline --------------------------------------------------------

@Composable
private fun ZoomableTimeline(
    days         : List<LocalDate>,
    today        : LocalDate,
    eventsByDate : Map<LocalDate, List<EventEntity>>,
    use24h       : Boolean,
    onDayTap     : (LocalDate) -> Unit,
    onEventTap   : (EventEntity) -> Unit
) {
    var hh          by remember { mutableFloatStateOf(64f) }
    val scrollState = rememberScrollState()
    val nowHour     = remember { LocalTime.now().hour }

    LaunchedEffect(Unit) {
        scrollState.scrollTo(((nowHour - 1).coerceAtLeast(0) * hh).roundToInt())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TimelineHeader(days = days, today = today, onDayTap = onDayTap)
        HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp)

        Box(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                awaitEachGesture {
                    awaitPointerEvent()
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.size >= 2) {
                            val z = event.calculateZoom()
                            if (z != 1f) {
                                hh = (hh * z).coerceIn(36f, 160f)
                                event.changes.forEach { it.consume() }
                            }
                        } else if (event.changes.all { !it.pressed }) break
                    }
                }
            }
        ) {
            Row(modifier = Modifier.fillMaxWidth().verticalScroll(scrollState)) {
                Column(modifier = Modifier.width(52.dp)) {
                    repeat(24) { h ->
                        Box(
                            modifier         = Modifier.height(hh.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            if (h > 0) {
                                Text(
                                    text     = hourLabel(h, use24h),
                                    fontSize = 10.sp,
                                    color    = CAL_TEXT_DIM,
                                    modifier = Modifier.padding(end = 6.dp).offset(y = (-6).dp)
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.width(0.5.dp).height((24 * hh).dp).background(CAL_DIVIDER))

                Row(modifier = Modifier.weight(1f)) {
                    days.forEachIndexed { idx, day ->
                        // O(1) lookup
                        val dayEvents = eventsByDate[day] ?: emptyList()
                        TimelineDayColumn(
                            day        = day,
                            isToday    = day == today,
                            dayEvents  = dayEvents,
                            hh         = hh,
                            onEventTap = onEventTap,
                            modifier   = Modifier.weight(1f)
                        )
                        if (idx < days.lastIndex) {
                            Box(modifier = Modifier.width(0.5.dp).height((24 * hh).dp).background(CAL_DIVIDER))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineHeader(
    days     : List<LocalDate>,
    today    : LocalDate,
    onDayTap : (LocalDate) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Spacer(modifier = Modifier.width(52.dp))
        days.forEach { day ->
            TimelineHeaderDayCell(
                day      = day,
                today    = today,
                onDayTap = onDayTap,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TimelineHeaderDayCell(
    day      : LocalDate,
    today    : LocalDate,
    onDayTap : (LocalDate) -> Unit,
    modifier : Modifier = Modifier
) {
    val isToday    = day == today
    val popTrigger = LocalTodayPopTrigger.current
    val circleAnim = remember { Animatable(28f) }
    LaunchedEffect(popTrigger) {
        if (isToday && popTrigger > 0) {
            circleAnim.animateTo(36f, tween(35))
            circleAnim.animateTo(28f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh))
        }
    }
    val circleSize = circleAnim.value
    Column(
        modifier            = modifier.clickable { onDayTap(day) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text     = day.dayOfWeek.getDisplayName(JTimeTextStyle.SHORT, Locale.getDefault())
                       .uppercase().take(3),
            fontSize = 10.sp,
            color    = if (day.dayOfWeek == DayOfWeek.SUNDAY) CAL_SUN_RED else CAL_TEXT_DIM
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(circleSize.dp).clip(CircleShape)
                       .background(if (isToday) CAL_ACCENT else Color.Transparent)
        ) {
            Text(
                text       = day.dayOfMonth.toString(),
                fontSize   = 14.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color      = if (isToday) Color.White else CAL_TEXT
            )
        }
    }
}

@Composable
private fun TimelineDayColumn(
    day        : LocalDate,
    isToday    : Boolean,
    dayEvents  : List<EventEntity>,   // already looked up � no filtering here
    hh         : Float,
    onEventTap : (EventEntity) -> Unit,
    modifier   : Modifier = Modifier
) {
    val totalHeight = (24 * hh).dp

    // Real-time minute � updates every 60 s so the red line creeps smoothly
    var nowMinute by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) { delay(60_000L); nowMinute = LocalTime.now() }
    }
    val timeTopDp = (nowMinute.hour + nowMinute.minute / 60f) * hh

    Box(modifier = modifier.height(totalHeight)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            repeat(24) { h ->
                val y = h * hh.dp.toPx()
                drawLine(CAL_DIVIDER, Offset(0f, y), Offset(size.width, y), 0.5.dp.toPx())
                val yh = (h + 0.5f) * hh.dp.toPx()
                drawLine(
                    color       = CAL_DIVIDER.copy(alpha = 0.5f),
                    start       = Offset(0f, yh),
                    end         = Offset(size.width, yh),
                    strokeWidth = 0.5.dp.toPx(),
                    pathEffect  = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                )
            }
        }

        dayEvents.forEach { ev ->
            val top    = topDp(ev, hh)
            val height = heightDp(ev, hh)
            val color  = remember(ev.uiColorHex) { parseEventColor(ev.uiColorHex) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
                    .offset(y = top.dp)
                    .height(height.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color.copy(alpha = 0.9f))
                    .clickable { onEventTap(ev) }
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text       = ev.title,
                    fontSize   = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color      = Color.White,
                    maxLines   = if (height >= 28f) 2 else 1,
                    overflow   = TextOverflow.Ellipsis
                )
            }
        }

        if (isToday) {
            Canvas(
                modifier = Modifier.fillMaxWidth().height(2.dp).offset(y = (timeTopDp - 1f).dp)
            ) {
                drawCircle(CAL_TIME_LINE.copy(alpha = 0.3f), radius = 7.dp.toPx(), center = Offset(4.dp.toPx(), 1.dp.toPx()))
                drawCircle(CAL_TIME_LINE, radius = 4.dp.toPx(), center = Offset(4.dp.toPx(), 1.dp.toPx()))
                drawLine(CAL_TIME_LINE, Offset(8.dp.toPx(), 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 1.5.dp.toPx())
            }
        }
    }
}

// --- Fold detail panel (right/bottom pane on Z Fold) -------------------------

@Composable
private fun FoldDetailPanel(
    selectedDate  : LocalDate,
    events        : List<EventEntity>,
    use24h        : Boolean,
    onEventTap    : (EventEntity) -> Unit,
    onCreateEvent : () -> Unit,
    modifier      : Modifier = Modifier
) {
    val timeFmt   = remember(use24h) { DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a") }
    val headerFmt = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d") }
    val sorted    = remember(events) {
        events.sortedBy { ev ->
            runCatching {
                OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toEpochSecond()
            }.getOrDefault(Long.MAX_VALUE)
        }
    }
    Column(modifier = modifier.background(CAL_SURFACE)) {
        Text(
            text       = selectedDate.format(headerFmt),
            color      = CAL_TEXT,
            fontSize   = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier   = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp)
        if (sorted.isEmpty()) {
            Box(
                modifier          = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment  = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No events", color = CAL_TEXT_DIM, fontSize = 14.sp)
                    Text("Enjoy your day!", color = CAL_TEXT_DIM.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(sorted, key = { it.payloadId }) { ev ->
                    val startTime = runCatching {
                        OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).format(timeFmt)
                    }.getOrDefault("")
                    val endTime = runCatching {
                        OffsetDateTime.parse(ev.endTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).format(timeFmt)
                    }.getOrDefault("")
                    Row(
                        modifier              = Modifier.fillMaxWidth().clickable { onEventTap(ev) }
                                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(width = 4.dp, height = 40.dp)
                                               .clip(RoundedCornerShape(2.dp))
                                               .background(parseEventColor(ev.uiColorHex))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                ev.title,
                                color      = CAL_TEXT,
                                fontSize   = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines   = 1,
                                overflow   = TextOverflow.Ellipsis
                            )
                            if (startTime.isNotEmpty()) {
                                Text("$startTime � $endTime", color = CAL_TEXT_DIM, fontSize = 11.sp)
                            }
                        }
                    }
                    HorizontalDivider(
                        color     = CAL_DIVIDER,
                        thickness = 0.5.dp,
                        modifier  = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier         = Modifier.fillMaxWidth().padding(16.dp)
                                       .clip(RoundedCornerShape(50.dp))
                                       .background(CAL_CARD)
                                       .clickable { onCreateEvent() }
                                       .padding(vertical = 12.dp)
        ) {
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Add, null, tint = CAL_ACCENT, modifier = Modifier.size(16.dp))
                Text("Add event", color = CAL_TEXT, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// --- Flex mode bottom panel (table-top hinge) ---------------------------------

@Composable
private fun FoldFlexBottomPanel(
    today           : LocalDate,
    displayedDate   : LocalDate,
    viewMode        : CalendarViewMode,
    onCreateEvent   : () -> Unit,
    onViewChange    : (CalendarViewMode) -> Unit,
    onMenuClick     : () -> Unit,
    onSearchClick   : () -> Unit,
    onSPenClick     : () -> Unit,
    onDevToolsClick : () -> Unit,
    modifier        : Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .background(CAL_CARD.copy(alpha = 0.98f))
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // ── View mode pills ──────────────────────────────────────────────────
        Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Hamburger
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onMenuClick)
                ) {
                    Icon(Icons.Default.Menu, "Menu", tint = CAL_TEXT, modifier = Modifier.size(22.dp))
                }
                // Pills — centered
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CAL_SURFACE)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    listOf(CalendarViewMode.MONTH, CalendarViewMode.WEEK, CalendarViewMode.DAY, CalendarViewMode.AGENDA)
                        .forEach { mode ->
                            val active = viewMode == mode
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) CAL_ACCENT else Color.Transparent)
                                    .clickable { onViewChange(mode) }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text       = mode.name[0] + mode.name.drop(1).lowercase(),
                                    fontSize   = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color      = if (active) Color.White else CAL_TEXT_DIM
                                )
                            }
                        }
                }
                // Spacer to balance hamburger
                Spacer(Modifier.size(40.dp))
            }
            HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp, modifier = Modifier.padding(top = 14.dp))
        }

        // ── Action icons ─────────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple(Icons.Default.Edit, "S Pen", onSPenClick),
                Triple(Icons.Default.Search, "Search", onSearchClick),
                Triple(Icons.Default.Code, "JSON Add", onDevToolsClick)
            ).forEach { (icon, label, action) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(CAL_SURFACE).clickable { action() }
                    ) {
                        Icon(icon, label, tint = CAL_TEXT_DIM, modifier = Modifier.size(22.dp))
                    }
                    Text(label, color = CAL_TEXT_DIM, fontSize = 10.sp)
                }
            }
        }

        // ── Add on [date] pill ───────────────────────────────────────────────
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(CAL_ACCENT)
                    .clickable { onCreateEvent() }
                    .padding(horizontal = 32.dp, vertical = 14.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text       = "Add on ${DateTimeFormatter.ofPattern("MMM d").format(addOnDate(viewMode, displayedDate, today))}",
                    color      = Color.White,
                    fontSize   = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}
// --- JSON Calendar Addition Island ------------------------------------------

@Composable
private fun DevToolsIsland(
    jsonText  : String,
    uiState   : UiState,
    viewModel : CalzoneViewModel,
    onDismiss : () -> Unit
) {
    // When success, dismiss after a short delay
    LaunchedEffect(uiState) {
        if (uiState is UiState.Success) {
            delay(1500)
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF1A1A1A))
            .padding(20.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "JSON Calendar Addition",
                fontFamily = FontFamily.Monospace,
                fontSize   = 14.sp,
                fontWeight = FontWeight.Bold,
                color      = Color(0xFF00FF88)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(Color(0xFF0D0D0D), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                if (jsonText.isEmpty()) {
                    Text(
                        "// paste your JSON here ...",
                        style = TextStyle(fontFamily = FontFamily.Monospace, color = Color(0xFF444444), fontSize = 12.sp)
                    )
                }
                BasicTextField(
                    value         = jsonText,
                    onValueChange = { viewModel.jsonInputText.value = it },
                    modifier      = Modifier.fillMaxSize(),
                    textStyle     = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        color      = Color(0xFF00FF88),
                        fontSize   = 12.sp,
                        lineHeight = 18.sp
                    ),
                    cursorBrush = SolidColor(Color(0xFF00FF88))
                )
            }

            AnimatedContent(
                targetState    = uiState,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label          = "inject_btn"
            ) { state ->
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    when (state) {
                        is UiState.Error   -> Text("✕  ${state.message}", fontSize = 11.sp, color = CAL_TIME_LINE, modifier = Modifier.weight(1f))
                        is UiState.Success -> Text("✓  Injected!", fontSize = 11.sp, color = Color(0xFF4CAF50), modifier = Modifier.weight(1f))
                        else               -> Spacer(modifier = Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = CAL_TEXT_DIM)
                        }
                        Button(
                            onClick = { if (state !is UiState.Parsing) viewModel.injectPayload() },
                            shape   = RoundedCornerShape(12.dp),
                            colors  = ButtonDefaults.buttonColors(
                                containerColor = when (state) {
                                    is UiState.Success -> Color(0xFF4CAF50)
                                    is UiState.Error   -> CAL_TIME_LINE
                                    else               -> CAL_ACCENT
                                }
                            )
                        ) {
                            when (state) {
                                is UiState.Parsing ->
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                is UiState.Success ->
                                    Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                                else -> {
                                    Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Inject", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
