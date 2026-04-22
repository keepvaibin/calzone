package com.example.calzone.ui.foldable

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Physical state of a Samsung Galaxy Z Fold / Z Flip hinge / cover screen.
 *
 * Calzone uses this to switch between:
 *  - [Normal]          → single-pane phone layout (also fully-open Z Flip)
 *  - [FoldUnfolded]    → Z Fold inner screen, large tablet; show two-pane layout
 *  - [FlexHorizontal]  → Table-top / Flex Mode (horizontal hinge half-open)
 *  - [FlexVertical]    → Book mode (vertical hinge half-open)
 *  - [CoverScreen]     → Z Flip 3.4″ outer screen or Z Fold cover bar
 */
sealed class FoldingState {

    /** Regular phone screen or fully-open Z Flip — single pane calendar. */
    object Normal : FoldingState()

    /**
     * Z Fold fully unfolded (FLAT + VERTICAL hinge).
     * Shows two-pane layout: calendar grid on left, selected-day detail on right.
     *
     * @param hingeWidthPx Physical pixel width of the hinge gap.
     */
    data class FoldUnfolded(val hingeWidthPx: Int) : FoldingState()

    /**
     * Half-open with a HORIZONTAL hinge (table-top / Flex Mode).
     * Applies to Z Fold in landscape + Z Flip in portrait half-folded.
     * Top half shows the calendar; bottom half shows event detail and controls.
     *
     * @param hingeTopPx    Top edge of hinge area in window pixels.
     * @param hingeHeightPx Thickness of hinge area in pixels.
     */
    data class FlexHorizontal(
        val hingeTopPx    : Int,
        val hingeHeightPx : Int
    ) : FoldingState()

    /**
     * Half-open with a VERTICAL hinge (book mode on Z Fold).
     * Shows equal two-pane layout with the hinge as a natural divider.
     *
     * @param hingeLeftPx  Left edge of hinge in window pixels.
     * @param hingeWidthPx Width of the hinge area in pixels.
     */
    data class FlexVertical(
        val hingeLeftPx  : Int,
        val hingeWidthPx : Int
    ) : FoldingState()

    /**
     * Running on a narrow outer cover screen.
     * Z Flip outer ≈ 260 dp wide; Z Fold outer bar ≈ 270 dp.
     * Shows compact agenda card instead of full calendar UI.
     */
    object CoverScreen : FoldingState()
}

/**
 * Composable that observes [WindowInfoTracker] and returns a live [FoldingState].
 *
 * Cover-screen detection is heuristic: if [Configuration.screenWidthDp] < 300 dp
 * the device is assumed to be running on a narrow outer display.
 *
 * This composable is lifecycle-safe — it collects from the flow only while the
 * composition is active and automatically cancels on disposal.
 */
@Composable
fun rememberFoldingState(): State<FoldingState> {
    val context       = LocalContext.current
    val configuration = LocalConfiguration.current
    val activity      = context as? Activity

    // ── Cover-screen heuristic ─────────────────────────────────────────────────
    val initialState: FoldingState =
        if (configuration.screenWidthDp < 300) FoldingState.CoverScreen
        else FoldingState.Normal

    val state = remember { mutableStateOf(initialState) }

    // If no activity context or already a cover screen, no WindowInfoTracker needed
    if (activity == null || configuration.screenWidthDp < 300) return state

    LaunchedEffect(activity) {
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .distinctUntilChanged()
            .collect { layoutInfo ->
                val feature = layoutInfo.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull()

                state.value = when {
                    // Fully unfolded inner screen (vertical hinge, flat)
                    feature != null
                        && feature.state == FoldingFeature.State.FLAT
                        && feature.orientation == FoldingFeature.Orientation.VERTICAL ->
                        FoldingState.FoldUnfolded(hingeWidthPx = feature.bounds.width())

                    // Table-top Flex Mode (horizontal hinge, half-open)
                    feature != null
                        && feature.state == FoldingFeature.State.HALF_OPENED
                        && feature.orientation == FoldingFeature.Orientation.HORIZONTAL ->
                        FoldingState.FlexHorizontal(
                            hingeTopPx    = feature.bounds.top,
                            hingeHeightPx = feature.bounds.height()
                        )

                    // Book mode (vertical hinge, half-open)
                    feature != null
                        && feature.state == FoldingFeature.State.HALF_OPENED
                        && feature.orientation == FoldingFeature.Orientation.VERTICAL ->
                        FoldingState.FlexVertical(
                            hingeLeftPx  = feature.bounds.left,
                            hingeWidthPx = feature.bounds.width()
                        )

                    else -> FoldingState.Normal
                }
            }
    }

    return state
}
