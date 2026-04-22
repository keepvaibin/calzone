package com.example.calzone.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.calzone.ui.viewmodel.CalendarViewMode
import com.example.calzone.ui.viewmodel.CalzoneViewModel
import com.example.calzone.ui.viewmodel.UiState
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

// --- Design tokens ------------------------------------------------------------

private val CAL_BG        = Color(0xFF000000)  // True AMOLED Black
private val CAL_SURFACE   = Color(0xFF0D0D0D)  // Near-black surface
private val CAL_CARD      = Color(0xFF1A1A1A)  // Card / elevated surface
private val CAL_DRAWER_BG = Color(0xFF0D0D0D)  // Drawer background
private val CAL_DIVIDER   = Color(0xFF2C2C2C)  // One UI subtle divider
private val CAL_TEXT      = Color(0xFFFFFFFF)  // Pure white
private val CAL_TEXT_DIM  = Color(0xFFAAAAAA)  // Secondary text
private val CAL_ACCENT    = Color(0xFF6CB4F5)  // Samsung Blue
private val CAL_TIME_LINE = Color(0xFFE74C3C)  // Real-time indicator
private val CAL_SUN_RED   = Color(0xFFE74C3C)  // Sunday / holiday red

val EVENT_PALETTE = listOf(
    "#4285F4", "#EA4335", "#34A853", "#FBBC04",
    "#FF6D00", "#9C27B0", "#00BCD4", "#795548"
)

private const val CENTER = Int.MAX_VALUE / 2

// --- Helpers ------------------------------------------------------------------

fun parseEventColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
}.getOrDefault(CAL_ACCENT)

/**
 * Build a date ? events map in O(n) so individual cells can do O(1) lookup
 * instead of filtering the full list every recomposition.
 */
internal fun buildEventsByDate(events: List<EventEntity>): Map<LocalDate, List<EventEntity>> {
    val map = HashMap<LocalDate, MutableList<EventEntity>>(events.size * 2)
    events.forEach { ev ->
        runCatching {
            OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                .toLocalDate()
        }.getOrNull()?.let { date ->
            map.getOrPut(date) { mutableListOf() }.add(ev)
        }
    }
    return map
}

private fun eventStartTime(ev: EventEntity): LocalTime? = runCatching {
    OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalTime()
}.getOrNull()

private fun eventEndTime(ev: EventEntity): LocalTime? = runCatching {
    OffsetDateTime.parse(ev.endTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalTime()
}.getOrNull()

private fun topDp(ev: EventEntity, hh: Float): Float {
    val t = eventStartTime(ev) ?: return 0f
    return (t.hour + t.minute / 60f) * hh
}

private fun heightDp(ev: EventEntity, hh: Float): Float {
    val s = eventStartTime(ev) ?: return hh
    val e = eventEndTime(ev) ?: return hh
    val mins = ((e.toSecondOfDay() - s.toSecondOfDay()) / 60f).coerceAtLeast(15f)
    return (mins / 60f * hh).coerceAtLeast(hh * 0.3f)
}

private fun hourLabel(h: Int, use24: Boolean) = when {
    use24   -> String.format("%02d:00", h)
    h == 0  -> "12 AM"
    h < 12  -> "$h AM"
    h == 12 -> "12 PM"
    else    -> "${h - 12} PM"
}

private val DAY_ABBREVS = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

// --- Root ---------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalzoneDashboard(viewModel: CalzoneViewModel = hiltViewModel()) {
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
    // -- KEY PERF: build once per events change; O(1) per-cell lookups --------
    val eventsByDate  = remember(events) { buildEventsByDate(events) }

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
    var displayedDate  by remember { mutableStateOf(selectedDate) }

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

    ModalNavigationDrawer(
        drawerState   = drawerState,
        drawerContent = {
            CalzoneDrawer(
                today           = today,
                viewMode        = viewMode,
                use24h          = use24h,
                lockTimezone    = lockTimezone,
                deletedCount    = deletedEvents.size,
                onViewChange    = { mode ->
                    viewModel.viewMode.value = mode
                    scope.launch { drawerState.close() }
                },
                onTodayClick    = {
                    viewModel.selectedDate.value = today
                    displayedDate = today
                    viewModel.viewMode.value = CalendarViewMode.MONTH
                    scope.launch { drawerState.close() }
                },
                onToggle24h     = { viewModel.toggleUse24HourTime() },
                onToggleLockTz  = { viewModel.toggleLockTimezone() },
                onSearchClick    = { showSearch = true; scope.launch { drawerState.close() } },
                onTrashClick     = { showTrash = true; scope.launch { drawerState.close() } },
                onDevToolsClick  = { showDevTools = true; scope.launch { drawerState.close() } },
                onSettingsClick  = { showSettings = true; scope.launch { drawerState.close() } },
                onBranchesClick  = { showBranches = true; scope.launch { drawerState.close() } },
                onP2pSyncClick   = { showP2pSync = true; scope.launch { drawerState.close() } }
            )
        },
        scrimColor = Color(0x99000000)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                        onViewChange    = { viewModel.viewMode.value = it },
                        onTodayClick    = {
                            viewModel.selectedDate.value = today
                            displayedDate = today
                            viewModel.viewMode.value = CalendarViewMode.MONTH
                        },
                        onSearchClick   = { showSearch = true },
                        onSettingsClick = { showSettings = true },
                        onSPenClick     = { showSPenCanvas = true },
                        onDevToolsClick = { showDevTools = true }
                    )
                }
            ) { pad ->
                // --- Local helper: reusable calendar content ------------------
                @Composable
                fun CalendarGrid(modifier: Modifier = Modifier) {
                    Column(modifier = modifier) {
                        if (viewMode == CalendarViewMode.MONTH) DayOfWeekHeader()
                        AnimatedContent(
                            targetState    = viewMode,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label          = "view_switch",
                            modifier       = Modifier.weight(1f)
                        ) { mode ->
                            when (mode) {
                                CalendarViewMode.YEAR -> YearView(
                                    today           = today,
                                    selectedDate    = selectedDate,
                                    eventsByDate    = eventsByDate,
                                    onMonthTap      = { ym ->
                                        viewModel.selectedDate.value = ym.atDay(1)
                                        displayedDate = ym.atDay(1)
                                        viewModel.viewMode.value = CalendarViewMode.MONTH
                                    },
                                    modifier        = Modifier.fillMaxSize()
                                )
                                CalendarViewMode.MONTH -> MonthViewPager(
                                    today           = today,
                                    selectedDate    = selectedDate,
                                    eventsByDate    = eventsByDate,
                                    onDayTap        = { date -> dayPreviewDate = date },
                                    onVisibleChange = { ym ->
                                        val d = ym.atDay(1)
                                        viewModel.selectedDate.value = d
                                        displayedDate = d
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
                                    events      = events,
                                    today       = today,
                                    onEventTap  = { viewModel.selectedEvent.value = it },
                                    modifier    = Modifier.fillMaxSize()
                                )
                                CalendarViewMode.MULTI_DAY -> DayViewPager(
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
                                selectedDate  = selectedDate,
                                events        = eventsByDate[selectedDate] ?: emptyList(),
                                use24h        = use24h,
                                viewMode      = viewMode,
                                onEventTap    = { viewModel.selectedEvent.value = it },
                                onCreateEvent = { showCreate = true },
                                onViewChange  = { viewModel.viewMode.value = it },
                                onMenuClick   = { scope.launch { drawerState.open() } },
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
                    else -> CalendarGrid(Modifier.fillMaxSize().padding(pad))
                }
            }

            // --- Samsung One UI � bottom "Add on [date] +" pill --------------
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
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
                            text       = "Add on ${DateTimeFormatter.ofPattern("MMM d").format(selectedDate)}",
                            color      = CAL_TEXT,
                            fontSize   = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector        = Icons.Default.Add,
                            contentDescription = null,
                            tint               = CAL_ACCENT,
                            modifier           = Modifier.size(16.dp)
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
        // Pre-filter for the preview date so DayPreviewSheet doesn't re-scan full list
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
            onEventTap = { viewModel.selectedEvent.value = it }
        )
    }

    if (selectedEvent != null) {
        EventDetailSheet(
            event     = selectedEvent!!,
            onDismiss = { viewModel.selectedEvent.value = null },
            onDelete  = { ev ->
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
        DevToolsSheet(
            jsonText  = jsonText,
            uiState   = uiState,
            viewModel = viewModel,
            onDismiss = { showDevTools = false }
        )
    }

    if (showSettings) {
        com.example.calzone.ui.settings.SettingsScreen(
            onBack = { showSettings = false }
        )
    }

    if (showBranches) {
        com.example.calzone.ui.branch.BranchManagerSheet(
            onDismiss = { showBranches = false }
        )
    }

    if (showP2pSync) {
        com.example.calzone.ui.sync.P2pSyncSheet(
            onDismiss = { showP2pSync = false }
        )
    }
}

// --- Navigation drawer --------------------------------------------------------

@Composable
private fun CalzoneDrawer(
    today           : LocalDate,
    viewMode        : CalendarViewMode,
    use24h          : Boolean,
    lockTimezone    : Boolean,
    deletedCount    : Int,
    onViewChange    : (CalendarViewMode) -> Unit,
    onTodayClick    : () -> Unit,
    onToggle24h     : () -> Unit,
    onToggleLockTz  : () -> Unit,
    onSearchClick   : () -> Unit,
    onTrashClick    : () -> Unit,
    onDevToolsClick : () -> Unit,
    onSettingsClick : () -> Unit,
    onBranchesClick : () -> Unit,
    onP2pSyncClick  : () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = CAL_DRAWER_BG,
        drawerContentColor   = CAL_TEXT,
        modifier             = Modifier.width(280.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // App name
                Text("Calzone", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CAL_ACCENT,
                    letterSpacing = 1.5.sp)
                Spacer(modifier = Modifier.height(10.dp))
                // Big date widget — tappable to jump to today
                Row(
                    modifier          = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(CAL_CARD)
                        .clickable(onClick = onTodayClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Large day-of-month circle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(CAL_ACCENT)
                    ) {
                        Text(
                            text       = today.dayOfMonth.toString(),
                            color      = Color.White,
                            fontSize   = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text          = DateTimeFormatter.ofPattern("MMMM yyyy").format(today),
                            color         = CAL_TEXT,
                            fontSize      = 15.sp,
                            fontWeight    = FontWeight.SemiBold
                        )
                        Text(
                            text      = today.dayOfWeek
                                .getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()),
                            color     = CAL_TEXT_DIM,
                            fontSize  = 12.sp
                        )
                    }
                }
            }
            HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp)

            NavigationDrawerItem(
                label    = { Text("Today", fontSize = 14.sp) },
                icon     = { Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(20.dp)) },
                selected = false,
                onClick  = onTodayClick,
                colors   = drawerItemColors()
            )
            NavigationDrawerItem(
                label    = { Text("Search", fontSize = 14.sp) },
                icon     = { Icon(Icons.Default.Search, null, modifier = Modifier.size(20.dp)) },
                selected = false,
                onClick  = onSearchClick,
                colors   = drawerItemColors()
            )

            Spacer(modifier = Modifier.height(4.dp))
            DrawerSectionLabel("VIEWS")

            CalendarViewMode.entries.forEach { mode ->
                NavigationDrawerItem(
                    label    = { Text(mode.name[0] + mode.name.drop(1).lowercase(), fontSize = 14.sp) },
                    selected = viewMode == mode,
                    onClick  = { onViewChange(mode) },
                    colors   = drawerItemColors()
                )
            }

            HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))
            DrawerSectionLabel("MY CALENDARS")

            listOf("#4285F4" to "Personal", "#34A853" to "Work", "#EA4335" to "Birthdays")
                .forEach { (hex, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {}
                            .padding(horizontal = 20.dp, vertical = 11.dp),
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

            HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))
            DrawerSectionLabel("SETTINGS")

            Row(
                modifier = Modifier.fillMaxWidth().clickable { onToggle24h() }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Settings, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("24-hour format", fontSize = 14.sp, color = CAL_TEXT)
                    Text(if (use24h) "On" else "Off", fontSize = 11.sp, color = CAL_TEXT_DIM)
                }
                ToggleChip(on = use24h)
            }
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onToggleLockTz() }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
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

            HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))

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
                colors   = drawerItemColors()
            )
            NavigationDrawerItem(
                label    = { Text("Developer Tools", fontSize = 13.sp, color = CAL_TEXT_DIM) },
                icon     = { Icon(Icons.AutoMirrored.Filled.Send, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(18.dp)) },
                selected = false,
                onClick  = onDevToolsClick,
                colors   = drawerItemColors()
            )
            NavigationDrawerItem(
                label    = { Text("Settings", fontSize = 14.sp) },
                icon     = { Icon(Icons.Default.Settings, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp)) },
                selected = false,
                onClick  = onSettingsClick,
                colors   = drawerItemColors()
            )
            NavigationDrawerItem(
                label    = { Text("Schedule Branches", fontSize = 14.sp) },
                icon     = { Icon(Icons.Default.AccountTree, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp)) },
                selected = false,
                onClick  = onBranchesClick,
                colors   = drawerItemColors()
            )
            NavigationDrawerItem(
                label    = { Text("Nearby Share", fontSize = 14.sp) },
                icon     = { Icon(Icons.Default.Bluetooth, null, tint = CAL_TEXT_DIM, modifier = Modifier.size(20.dp)) },
                selected = false,
                onClick  = onP2pSyncClick,
                colors   = drawerItemColors()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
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
    selectedContainerColor   = CAL_ACCENT.copy(alpha = 0.18f),
    unselectedContainerColor = Color.Transparent,
    selectedTextColor        = Color.White,
    unselectedTextColor      = CAL_TEXT,
    selectedIconColor        = CAL_ACCENT,
    unselectedIconColor      = CAL_TEXT_DIM
)

// --- Top bar ------------------------------------------------------------------

@Composable
private fun CalendarTopBar(
    displayedDate   : LocalDate,
    today           : LocalDate,
    viewMode        : CalendarViewMode,
    onMenuClick     : () -> Unit,
    onViewChange    : (CalendarViewMode) -> Unit,
    onTodayClick    : () -> Unit,
    onSearchClick   : () -> Unit,
    onSettingsClick : () -> Unit,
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
            // Today date badge — mini calendar card, tappable to jump to today
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onTodayClick)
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
        // ── View-mode pill sub-row + quick-access icons ────────────────────────
        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // View mode pills
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(CAL_SURFACE)
                    .padding(3.dp)
            ) {
                listOf(CalendarViewMode.MONTH, CalendarViewMode.WEEK, CalendarViewMode.DAY).forEach { mode ->
                    val active = mode == viewMode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (active) CAL_ACCENT else Color.Transparent)
                            .clickable { onViewChange(mode) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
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
            Spacer(modifier = Modifier.weight(1f))
            // Settings — moved here from crowded icon row
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onSettingsClick)
            ) {
                Icon(Icons.Default.Settings, "Settings", tint = CAL_TEXT_DIM, modifier = Modifier.size(17.dp))
            }
            // Dev Tools shortcut — "</>" gives quick access to JSON injection
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onDevToolsClick)
            ) {
                Text(
                    text       = "</>",
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color      = CAL_TEXT_DIM.copy(alpha = 0.55f)
                )
            }
        }
        HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp)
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
private fun YearView(
    today        : LocalDate,
    selectedDate : LocalDate,
    eventsByDate : Map<LocalDate, List<EventEntity>>,
    onMonthTap   : (YearMonth) -> Unit,
    modifier     : Modifier = Modifier
) {
    val year        = selectedDate.year
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier.verticalScroll(scrollState).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text       = year.toString(),
            fontSize   = 26.sp,
            fontWeight = FontWeight.Bold,
            color      = CAL_TEXT,
            modifier   = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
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
    val rows           = ((padStart + total) + 6) / 7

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
                    if (dayNum < 1 || dayNum > total) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val date    = yearMonth.atDay(dayNum)
                        val isToday = date == today
                        // O(1) lookup � no list filtering
                        val evList  = eventsByDate[date]
                        val hasEvents = evList != null && evList.isNotEmpty()
                        val evColor   = evList?.firstOrNull()?.uiColorHex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).aspectRatio(1f)
                                .clip(CircleShape)
                                .background(if (isToday) CAL_ACCENT else Color.Transparent)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text     = dayNum.toString(),
                                    fontSize = 7.sp,
                                    color    = if (isToday) Color.White else CAL_TEXT.copy(alpha = 0.85f)
                                )
                                if (hasEvents && !isToday) {
                                    Box(
                                        modifier = Modifier.size(3.dp).clip(CircleShape)
                                            .background(evColor?.let { parseEventColor(it) } ?: CAL_ACCENT)
                                    )
                                }
                            }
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
        MonthGrid(yearMonth = ym, today = today, eventsByDate = eventsByDate, onDayTap = onDayTap)
    }
}

@Composable
private fun MonthGrid(
    yearMonth    : YearMonth,
    today        : LocalDate,
    eventsByDate : Map<LocalDate, List<EventEntity>>,
    onDayTap     : (LocalDate) -> Unit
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
                                date      = date,
                                isToday   = date == today,
                                isSun     = col == 0,
                                dayEvents = dayEvents,
                                onClick   = { onDayTap(date) },
                                modifier  = Modifier.weight(1f)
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
    date      : LocalDate,
    isToday   : Boolean,
    isSun     : Boolean,
    dayEvents : List<EventEntity>,   // already filtered � no work done here
    onClick   : () -> Unit,
    modifier  : Modifier = Modifier
) {
    Column(
        modifier            = modifier.clickable(onClick = onClick)
                                      .padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(26.dp).clip(CircleShape)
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
        dayEvents.take(3).forEach { ev ->
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
                    .height(3.dp).clip(RoundedCornerShape(2.dp))
                    .background(parseEventColor(ev.uiColorHex))
            )
            Spacer(modifier = Modifier.height(1.dp))
        }
        if (dayEvents.size > 3) {
            Text("+${dayEvents.size - 3}", fontSize = 8.sp, color = CAL_TEXT_DIM)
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
            val isToday = day == today
            Column(
                modifier            = Modifier.weight(1f).clickable { onDayTap(day) },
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
                    modifier = Modifier.size(28.dp).clip(CircleShape)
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
    today         : LocalDate,
    selectedDate  : LocalDate,
    events        : List<EventEntity>,
    use24h        : Boolean,
    viewMode      : CalendarViewMode,
    onEventTap    : (EventEntity) -> Unit,
    onCreateEvent : () -> Unit,
    onViewChange  : (CalendarViewMode) -> Unit,
    onMenuClick   : () -> Unit,
    modifier      : Modifier = Modifier
) {
    val timeFmt = remember(use24h) { DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a") }
    val sorted  = remember(events) {
        events.sortedBy { ev ->
            runCatching {
                OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toEpochSecond()
            }.getOrDefault(Long.MAX_VALUE)
        }.take(5)
    }
    val dateHeaderFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    Column(modifier = modifier.background(CAL_CARD).navigationBarsPadding()) {
        // ── Control bar: hamburger + date + view mode pills ──────────────────
        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Hamburger — reachable on the bottom half of the Flip
            IconButton(onClick = onMenuClick, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Menu, "Menu", tint = CAL_TEXT, modifier = Modifier.size(22.dp))
            }
            // Compact selected-date label
            Text(
                text       = selectedDate.format(dateHeaderFmt),
                color      = CAL_TEXT_DIM,
                fontSize   = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier   = Modifier.weight(1f)
            )
            // View mode pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    CalendarViewMode.MONTH,
                    CalendarViewMode.WEEK,
                    CalendarViewMode.DAY,
                    CalendarViewMode.AGENDA
                ).forEach { mode ->
                    val active = viewMode == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier         = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) CAL_ACCENT else CAL_SURFACE)
                            .clickable { onViewChange(mode) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text       = mode.name[0] + mode.name.drop(1).lowercase(),
                            fontSize   = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color      = if (active) Color.White else CAL_TEXT_DIM
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = CAL_DIVIDER, thickness = 0.5.dp)
        if (sorted.isEmpty()) {
            Box(
                modifier         = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("No events today", color = CAL_TEXT_DIM, fontSize = 13.sp)
            }
        } else {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                sorted.forEach { ev ->
                    val startTime = runCatching {
                        OffsetDateTime.parse(ev.startTimeIso, DateTimeFormatter.ISO_OFFSET_DATE_TIME).format(timeFmt)
                    }.getOrDefault("")
                    Row(
                        modifier              = Modifier.fillMaxWidth().clickable { onEventTap(ev) }
                                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(8.dp).clip(CircleShape)
                                               .background(parseEventColor(ev.uiColorHex))
                        )
                        Text(
                            ev.title,
                            color    = CAL_TEXT,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (startTime.isNotEmpty()) {
                            Text(startTime, color = CAL_TEXT_DIM, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier         = Modifier.fillMaxWidth()
                                       .padding(horizontal = 16.dp, vertical = 10.dp)
                                       .clip(RoundedCornerShape(50.dp))
                                       .background(CAL_SURFACE)
                                       .clickable { onCreateEvent() }
                                       .padding(vertical = 10.dp)
        ) {
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Add, null, tint = CAL_ACCENT, modifier = Modifier.size(14.dp))
                Text("Add event", color = CAL_TEXT, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// --- Developer Tools sheet ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DevToolsSheet(
    jsonText  : String,
    uiState   : UiState,
    viewModel : CalzoneViewModel,
    onDismiss : () -> Unit
) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor   = Color(0xFF1A1A1A),
        contentColor     = CAL_TEXT,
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
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Developer Tools // JSON Injection",
                fontFamily = FontFamily.Monospace,
                fontSize   = 13.sp,
                color      = Color(0xFF00FF88)
            )
            Box(
                modifier = Modifier.fillMaxWidth().height(220.dp)
                    .background(Color(0xFF0D0D0D), RoundedCornerShape(8.dp)).padding(12.dp)
            ) {
                if (jsonText.isEmpty()) {
                    Text(
                        "// Paste your event JSON here, then tap Inject ...",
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
                        is UiState.Success -> Text("✓  Injected: ${state.eventTitle}", fontSize = 11.sp, color = Color(0xFF4CAF50), modifier = Modifier.weight(1f))
                        else               -> Spacer(modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = { if (state !is UiState.Parsing) viewModel.injectPayload() },
                        shape   = RoundedCornerShape(8.dp),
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
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Inject", fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }
    }
}
