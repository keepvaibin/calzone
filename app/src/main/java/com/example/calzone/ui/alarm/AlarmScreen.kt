package com.example.calzone.ui.alarm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.AlertEntity
import com.example.calzone.data.db.EventEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.gestures.detectDragGestures
import kotlin.math.sqrt

private const val DISMISS_THRESHOLD_PX = 300f
private const val RING_RADIUS_BASE_DP = 56f
private const val RING_EXPAND_DP = 80f

@Composable
fun AlarmScreen(
    alertEntity: AlertEntity?,
    eventEntity: EventEntity?,
    onDismiss: () -> Unit
) {
    // ── Accent color from event hex (falls back to a vibrant teal) ─────────
    val accentColor = remember(eventEntity?.uiColorHex) {
        runCatching {
            val hex = eventEntity?.uiColorHex ?: "#00BCD4"
            val cleaned = if (hex.startsWith("#")) hex else "#$hex"
            val packed = android.graphics.Color.parseColor(cleaned)
            Color(packed)
        }.getOrDefault(Color(0xFF00BCD4))
    }

    // ── Pulsing background alpha ────────────────────────────────────────────
    val infiniteTransition = rememberInfiniteTransition(label = "bg_pulse")
    val bgAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue  = 0.55f,
        animationSpec = InfiniteRepeatableSpec(
            animation  = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = bgAlpha),
                        Color.Black
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(72.dp))
            AlarmClock(accentColor = accentColor)
            Spacer(modifier = Modifier.height(32.dp))
            AlarmInfo(eventEntity = eventEntity, alertEntity = alertEntity)
        }

        // Drag-to-dismiss anchored at the bottom center
        SwipeToDismissNode(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp),
            accentColor = accentColor,
            onDismiss = onDismiss
        )
    }
}

// ─── AlarmClock ──────────────────────────────────────────────────────────────

@Composable
private fun AlarmClock(accentColor: Color) {
    var currentTime by remember { mutableStateOf(LocalTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            currentTime = LocalTime.now()
        }
    }

    val hourMinute = currentTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    val seconds    = currentTime.format(DateTimeFormatter.ofPattern("ss"))

    Box(contentAlignment = Alignment.BottomEnd) {
        Text(
            text       = hourMinute,
            fontSize   = 96.sp,
            fontWeight = FontWeight.Thin,
            fontFamily = FontFamily.SansSerif,
            color      = Color.White,
            textAlign  = TextAlign.Center
        )
        Text(
            text       = seconds,
            fontSize   = 28.sp,
            fontWeight = FontWeight.Light,
            color      = accentColor,
            modifier   = Modifier.padding(bottom = 14.dp, start = 4.dp)
        )
    }
}

// ─── AlarmInfo ───────────────────────────────────────────────────────────────

@Composable
private fun AlarmInfo(eventEntity: EventEntity?, alertEntity: AlertEntity?) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (eventEntity != null) {
            Text(
                text      = eventEntity.title,
                style     = MaterialTheme.typography.headlineMedium,
                color     = Color.White,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (alertEntity != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text      = alertEntity.message,
                style     = MaterialTheme.typography.bodyLarge,
                color     = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─── SwipeToDismissNode ───────────────────────────────────────────────────────

@Composable
private fun SwipeToDismissNode(
    modifier: Modifier = Modifier,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    // Two independent floats instead of Animatable<Offset> to avoid VectorConverter import issues
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }

    // ── Three staggered ripple rings ────────────────────────────────────────
    val infiniteTransition = rememberInfiniteTransition(label = "ripple")
    val ring1 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = InfiniteRepeatableSpec(
            tween(1600, easing = LinearEasing), RepeatMode.Restart
        ), label = "r1"
    )
    val ring2 by infiniteTransition.animateFloat(
        initialValue = 0.33f, targetValue = 1.33f,
        animationSpec = InfiniteRepeatableSpec(
            tween(1600, easing = LinearEasing), RepeatMode.Restart
        ), label = "r2"
    )
    val ring3 by infiniteTransition.animateFloat(
        initialValue = 0.66f, targetValue = 1.66f,
        animationSpec = InfiniteRepeatableSpec(
            tween(1600, easing = LinearEasing), RepeatMode.Restart
        ), label = "r3"
    )

    val canvasSizeDp = (RING_RADIUS_BASE_DP + RING_EXPAND_DP) * 2 + 32

    Canvas(
        modifier = modifier
            .size(canvasSizeDp.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            dragX.snapTo(dragX.value + dragAmount.x)
                            dragY.snapTo(dragY.value + dragAmount.y)
                        }
                    },
                    onDragEnd = {
                        val dist = sqrt(dragX.value * dragX.value + dragY.value * dragY.value)
                        if (dist >= DISMISS_THRESHOLD_PX) {
                            onDismiss()
                        } else {
                            val springSpec = spring<Float>(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness    = Spring.StiffnessMedium
                            )
                            scope.launch { dragX.animateTo(0f, springSpec) }
                            scope.launch { dragY.animateTo(0f, springSpec) }
                        }
                    },
                    onDragCancel = {
                        val springSpec = spring<Float>(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness    = Spring.StiffnessMedium
                        )
                        scope.launch { dragX.animateTo(0f, springSpec) }
                        scope.launch { dragY.animateTo(0f, springSpec) }
                    }
                )
            }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadiusPx    = RING_RADIUS_BASE_DP.dp.toPx()
        val expandRadiusPx  = RING_EXPAND_DP.dp.toPx()
        val circleCenter    = center + Offset(dragX.value, dragY.value)

        // Draw ripple rings (clamped 0..1 for alpha)
        drawRippleRing(center, baseRadiusPx, expandRadiusPx, ring1.coerceIn(0f, 1f), accentColor)
        drawRippleRing(center, baseRadiusPx, expandRadiusPx, ring2.coerceIn(0f, 1f), accentColor)
        drawRippleRing(center, baseRadiusPx, expandRadiusPx, ring3.coerceIn(0f, 1f), accentColor)

        // Draw glow halo
        drawCircle(
            color  = accentColor.copy(alpha = 0.18f),
            radius = baseRadiusPx + 12.dp.toPx(),
            center = circleCenter
        )

        // Draw the draggable inner circle
        drawCircle(
            color  = accentColor,
            radius = baseRadiusPx,
            center = circleCenter
        )

        // Draw double-chevron hint (up + down arrows)
        val arrowColor = Color.Black.copy(alpha = 0.8f)
        val cx = circleCenter.x
        val cy = circleCenter.y
        val arrowHalf = baseRadiusPx * 0.3f
        // Up chevron
        drawLine(arrowColor, Offset(cx - arrowHalf, cy + arrowHalf * 0.4f), Offset(cx, cy - arrowHalf * 0.4f), 3.dp.toPx())
        drawLine(arrowColor, Offset(cx, cy - arrowHalf * 0.4f), Offset(cx + arrowHalf, cy + arrowHalf * 0.4f), 3.dp.toPx())
        // Down chevron
        drawLine(arrowColor, Offset(cx - arrowHalf, cy - arrowHalf * 0.4f + arrowHalf * 0.7f), Offset(cx, cy + arrowHalf * 0.4f + arrowHalf * 0.7f), 3.dp.toPx())
        drawLine(arrowColor, Offset(cx, cy + arrowHalf * 0.4f + arrowHalf * 0.7f), Offset(cx + arrowHalf, cy - arrowHalf * 0.4f + arrowHalf * 0.7f), 3.dp.toPx())
    }
}

private fun DrawScope.drawRippleRing(
    center: Offset,
    baseRadius: Float,
    expandRadius: Float,
    progress: Float,   // 0f = at base radius, 1f = fully expanded + invisible
    color: Color
) {
    val radius = baseRadius + expandRadius * progress
    val alpha  = (1f - progress).coerceIn(0f, 1f) * 0.5f
    drawCircle(
        color  = color.copy(alpha = alpha),
        radius = radius,
        center = center,
        style  = Stroke(width = 2.dp.toPx())
    )
}
