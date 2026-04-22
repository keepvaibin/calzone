package com.example.calzone.ui.foldable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Two-panel side-by-side layout for:
 *  - Z Fold fully unfolded (vertical hinge, FLAT) — [leftFraction] ≈ 0.45
 *  - Z Fold book mode (vertical hinge, HALF_OPENED) — [leftFraction] ≈ 0.50
 *
 * A pure AMOLED-black gutter is placed at the hinge position.
 *
 * @param hingeWidthPx  Physical hinge width in pixels; determines gutter size.
 * @param leftFraction  Fraction of remaining width allocated to the left panel.
 * @param modifier      Applied to the outermost [Row].
 * @param leftContent   Composable for the left (primary / calendar grid) panel.
 * @param rightContent  Composable for the right (detail / agenda) panel.
 */
@Composable
fun FoldTwoPaneLayout(
    hingeWidthPx  : Int,
    leftFraction  : Float = 0.45f,
    modifier      : Modifier = Modifier,
    leftContent   : @Composable () -> Unit,
    rightContent  : @Composable () -> Unit
) {
    val density      = LocalDensity.current
    val gutterDp     = with(density) { hingeWidthPx.toDp() }.coerceAtLeast(12.dp)
    val rightFraction = 1f - leftFraction

    Row(modifier = modifier) {
        // Left panel — calendar grid
        Box(
            modifier = Modifier
                .weight(leftFraction)
                .fillMaxHeight()
        ) { leftContent() }

        // Hinge gutter — pure AMOLED black covering the physical hinge
        Spacer(
            modifier = Modifier
                .width(gutterDp)
                .fillMaxHeight()
                .background(Color(0xFF000000))
        )

        // Right panel — event detail / agenda
        Box(
            modifier = Modifier
                .weight(rightFraction)
                .fillMaxHeight()
        ) { rightContent() }
    }
}

/**
 * Top / bottom split layout for Flex Mode (table-top posture):
 *  - Z Fold landscape half-open (horizontal hinge)
 *  - Z Flip portrait half-open (horizontal hinge)
 *
 * Content is split at the hinge with a pure-black gap matching the hinge thickness.
 * The top fraction is derived from [hingeTopPx] relative to the available height,
 * clamped to [0.30, 0.70] so neither panel is unusably small.
 *
 * @param hingeTopPx     Top edge of the hinge in window pixels.
 * @param hingeHeightPx  Physical hinge thickness in pixels.
 * @param modifier       Applied to the outermost [BoxWithConstraints].
 * @param topContent     Composable for the top panel (calendar).
 * @param bottomContent  Composable for the bottom panel (controls / detail).
 */
@Composable
fun FlexModeLayout(
    hingeTopPx    : Int,
    hingeHeightPx : Int,
    modifier      : Modifier = Modifier,
    topContent    : @Composable () -> Unit,
    bottomContent : @Composable () -> Unit
) {
    val density       = LocalDensity.current
    val hingeTopDp    = with(density) { hingeTopPx.toDp() }
    val hingeHeightDp = with(density) { hingeHeightPx.toDp() }.coerceAtLeast(8.dp)

    BoxWithConstraints(modifier = modifier) {
        val totalHeight  = maxHeight
        val topFraction  = (hingeTopDp / totalHeight).coerceIn(0.30f, 0.70f)
        val botFraction  = 1f - topFraction

        Column(modifier = Modifier.fillMaxSize()) {
            // Top panel — calendar view
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(topFraction)
            ) { topContent() }

            // Physical hinge gap — pure AMOLED black
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(hingeHeightDp)
                    .background(Color(0xFF000000))
            )

            // Bottom panel — event controls / quick-add
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(botFraction)
            ) { bottomContent() }
        }
    }
}
