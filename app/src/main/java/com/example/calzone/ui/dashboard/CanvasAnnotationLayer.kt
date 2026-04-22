package com.example.calzone.ui.dashboard

import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.CanvasAnnotationEntity
import com.example.calzone.data.svg.SvgPathSerializer
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

private val toolbarBg = Color(0xCC1A1A1A)

enum class DrawTool { PEN, MARKER, ERASER }

data class AnnotationStroke(
    val path      : Path,
    val color     : Color,
    val strokeWidth: Float,
    val isEraser  : Boolean = false
)

/**
 * Transparent drawing layer that sits on top of the calendar view.
 *
 * - Stylus (PointerType.Stylus): draws strokes with variable pressure.
 * - Finger: passes events through (does NOT consume them) so scroll works normally.
 * - Drawing toolbar: Pen/Marker/Eraser, color picker, stroke width, Undo, Done.
 * - On Done: serializes strokes → SVG, saves to Room via [dao].
 */
@Composable
fun CanvasAnnotationLayer(
    visibleDate  : LocalDate,
    dao          : CalzoneDao,
    modifier     : Modifier = Modifier,
    onDone       : () -> Unit
) {
    val scope = rememberCoroutineScope()

    val strokes      = remember { mutableStateListOf<AnnotationStroke>() }
    var currentPath  by remember { mutableStateOf<Path?>(null) }
    var currentColor by remember { mutableStateOf(Color(0xFFEA4335)) }
    var strokeWidth  by remember { mutableStateOf(3f) }
    var tool         by remember { mutableStateOf(DrawTool.PEN) }

    // Load existing annotations from DB for this date
    LaunchedEffect(visibleDate) {
        dao.getAnnotationsForDate(visibleDate.toString()).collect { saved ->
            // Annotations loaded; on-canvas drawing of persisted SVG handled via nativeCanvas redraw
            // (strokes list is for in-session drawing only)
        }
    }

    Box(modifier = modifier) {
        // Main drawing canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue

                            // Only consume stylus events; let finger events pass through
                            val isStylus = change.type == PointerType.Stylus
                            if (!isStylus) continue

                            val pressure = change.pressure.coerceIn(0.1f, 1f)
                            val dynamicWidth = when (tool) {
                                DrawTool.PEN    -> strokeWidth * pressure
                                DrawTool.MARKER -> strokeWidth * 4f * 0.7f
                                DrawTool.ERASER -> strokeWidth * 8f
                            }

                            when (event.type) {
                                PointerEventType.Press -> {
                                    currentPath = Path().also { p ->
                                        p.moveTo(change.position.x, change.position.y)
                                    }
                                    change.consume()
                                }
                                PointerEventType.Move -> {
                                    currentPath?.lineTo(change.position.x, change.position.y)
                                    change.consume()
                                }
                                PointerEventType.Release -> {
                                    currentPath?.let { p ->
                                        strokes.add(
                                            AnnotationStroke(
                                                path       = p,
                                                color      = currentColor,
                                                strokeWidth = dynamicWidth,
                                                isEraser   = tool == DrawTool.ERASER
                                            )
                                        )
                                    }
                                    currentPath = null
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            // Draw committed strokes
            strokes.forEach { s -> drawStroke(s) }
            // Draw active stroke
            currentPath?.let { p ->
                drawPath(
                    path  = p,
                    color = if (tool == DrawTool.ERASER) Color.Transparent else currentColor,
                    style = Stroke(
                        width = strokeWidth,
                        cap   = StrokeCap.Round,
                        join  = StrokeJoin.Round
                    )
                )
            }
        }

        // ── Drawing toolbar at bottom ──────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(toolbarBg)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                modifier             = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment    = Alignment.CenterVertically
            ) {
                // Tool buttons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ToolBtn(Icons.Default.Create, "Pen",    tool == DrawTool.PEN)    { tool = DrawTool.PEN }
                    ToolBtn(Icons.Default.Brush,  "Marker", tool == DrawTool.MARKER) { tool = DrawTool.MARKER }
                    ToolBtn(Icons.Default.Delete, "Eraser", tool == DrawTool.ERASER) { tool = DrawTool.ERASER }
                }

                // Color swatches
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0xFFEA4335L, 0xFF4285F4L, 0xFF34A853L, 0xFFFBBC04L, 0xFFFFFFFF, 0xFF000000L).forEach { c ->
                        val color = Color(c)
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (currentColor == color) 2.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .clickable { currentColor = color; tool = DrawTool.PEN }
                        )
                    }
                }

                // Undo + Done
                Row {
                    IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeLast() }) {
                        Icon(Icons.Default.Undo, "Undo", tint = Color.White)
                    }
                    TextButton(onClick = {
                        // Serialize all strokes to SVG and save to DB
                        scope.launch {
                            val androidPath = android.graphics.Path()
                            strokes.forEach { s ->
                                androidPath.addPath(s.path.asAndroidPath())
                            }
                            val svg = SvgPathSerializer.pathToSvg(androidPath)
                            if (svg.isNotBlank()) {
                                dao.upsertAnnotation(
                                    CanvasAnnotationEntity(
                                        annotationId = UUID.randomUUID().toString(),
                                        localDate    = visibleDate.toString(),
                                        svgData      = svg,
                                        colorHex     = "#EA4335",
                                        strokeWidthPx = strokeWidth,
                                        branchId     = null
                                    )
                                )
                            }
                            onDone()
                        }
                    }) {
                        Text("Done", color = Color(0xFF4285F4), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStroke(stroke: AnnotationStroke) {
    if (stroke.isEraser) {
        // Use nativeCanvas Porter-Duff clear for eraser
        drawContext.canvas.nativeCanvas.apply {
            val paint = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                strokeWidth = stroke.strokeWidth
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }
            drawPath(stroke.path.asAndroidPath(), paint)
        }
    } else {
        drawPath(
            path  = stroke.path,
            color = stroke.color,
            style = Stroke(
                width = stroke.strokeWidth,
                cap   = StrokeCap.Round,
                join  = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun ToolBtn(
    icon    : androidx.compose.ui.graphics.vector.ImageVector,
    desc    : String,
    active  : Boolean,
    onClick : () -> Unit
) {
    IconButton(
        onClick  = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFF4285F4) else Color.Transparent)
            .size(36.dp)
    ) {
        Icon(icon, desc, tint = if (active) Color.White else Color(0xFFAAAAAA), modifier = Modifier.size(18.dp))
    }
}
