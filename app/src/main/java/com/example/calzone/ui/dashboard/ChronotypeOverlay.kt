package com.example.calzone.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

private val GREEN_BAND  = Color(0x3034A853)  // energy > 75%
private val AMBER_BAND  = Color(0x30FBBC04)  // energy 40–75%
private val RED_BAND    = Color(0x30EA4335)  // energy < 40%

/**
 * Semi-transparent energy heatmap drawn behind the day/week timeline.
 *
 * [chronotypeValues] = 24 floats [0f..100f], index = hour of day.
 * [hourHeightPx]     = pixel height per hour (matches the timeline).
 * [visibleStartHour] = first hour visible in the viewport (0–23).
 * [visibleEndHour]   = last hour visible (exclusive).
 */
@Composable
fun ChronotypeOverlay(
    chronotypeValues : List<Float>,
    hourHeightPx     : Float,
    visibleStartHour : Int = 0,
    visibleEndHour   : Int = 24,
    modifier         : Modifier = Modifier
) {
    if (chronotypeValues.size < 24) return

    Canvas(modifier = modifier) {
        for (h in visibleStartHour until visibleEndHour.coerceAtMost(24)) {
            val energy = chronotypeValues.getOrElse(h) { 50f }
            val color  = when {
                energy > 75f -> GREEN_BAND
                energy > 40f -> AMBER_BAND
                else         -> RED_BAND
            }
            val y0 = (h - visibleStartHour) * hourHeightPx
            val y1 = y0 + hourHeightPx
            drawRect(
                color   = color,
                topLeft = androidx.compose.ui.geometry.Offset(0f, y0),
                size    = androidx.compose.ui.geometry.Size(size.width, y1 - y0)
            )
        }
    }
}

/**
 * Returns true if the given hour is in a low-energy zone (<40%) for the given chronotype.
 * Used to trigger haptic feedback when dragging events into red zones.
 */
fun isLowEnergyHour(hour: Int, chronotypeValues: List<Float>): Boolean =
    (chronotypeValues.getOrNull(hour) ?: 50f) < 40f
