package com.example.calzone.ui.recurrence

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calzone.data.rrule.RruleBuilder
import com.example.calzone.data.rrule.RruleExpander
import com.example.calzone.data.rrule.RruleFreq
import com.example.calzone.data.rrule.RruleParser
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

// ── Node model ───────────────────────────────────────────────────────────────

enum class NodeType { FREQUENCY, DAY_FILTER, POSITION_FILTER, MONTH_FILTER, BOUNDARY, EXCLUDE_DATES }

data class RuleNode(
    val id     : String = java.util.UUID.randomUUID().toString(),
    val type   : NodeType,
    var posX   : Float = 0f,
    var posY   : Float = 0f,
    var value  : String = ""       // serialised param, e.g. "WEEKLY", "MO,WE,FR", "3", etc.
)

private val nbBg     = Color(0xFF0E0E0E)
private val nbCard   = Color(0xFF1E1E1E)
private val nbBorder = Color(0xFF333333)
private val nbAccent = Color(0xFF4285F4)
private val nbText   = Color(0xFFEEEEEE)
private val nbDim    = Color(0xFF888888)
private val nbGreen  = Color(0xFF34A853)

private val nodeColors = mapOf(
    NodeType.FREQUENCY      to Color(0xFF1565C0),
    NodeType.DAY_FILTER     to Color(0xFF1B5E20),
    NodeType.POSITION_FILTER to Color(0xFF4A148C),
    NodeType.MONTH_FILTER   to Color(0xFF880E4F),
    NodeType.BOUNDARY       to Color(0xFFBF360C),
    NodeType.EXCLUDE_DATES  to Color(0xFF37474F)
)

private val nodeLabels = mapOf(
    NodeType.FREQUENCY      to "Frequency",
    NodeType.DAY_FILTER     to "Day Filter",
    NodeType.POSITION_FILTER to "Position",
    NodeType.MONTH_FILTER   to "Month Filter",
    NodeType.BOUNDARY       to "End Boundary",
    NodeType.EXCLUDE_DATES  to "Exclude Dates"
)

// ── Main composable ──────────────────────────────────────────────────────────

/**
 * A pannable/zoomable canvas where users drag nodes together to build RRULE strings visually.
 * The compiled RRULE is previewed live. "Use This Rule" returns the string to the caller.
 */
@Composable
fun NodeRecurrenceBuilder(
    initialRrule : String = "",
    dtStart      : LocalDate = LocalDate.now(),
    onUseRule    : (String) -> Unit,
    onDismiss    : () -> Unit
) {
    val nodes = remember { mutableStateListOf<RuleNode>() }

    // Pre-populate from initialRrule
    remember(initialRrule) {
        if (initialRrule.isNotBlank() && nodes.isEmpty()) {
            seedNodesFromRrule(initialRrule, nodes)
        }
    }

    // Camera transform
    var scale       by remember { mutableFloatStateOf(1f) }
    var panOffset   by remember { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale     = (scale * zoomChange).coerceIn(0.3f, 3f)
        panOffset = panOffset + panChange
    }

    // Compile RRULE from nodes
    val compiledRrule by remember(nodes.toList()) {
        derivedStateOf { compileNodesToRrule(nodes) }
    }

    // Preview dates
    val previewDates by remember(compiledRrule, dtStart) {
        derivedStateOf {
            if (compiledRrule.isBlank()) emptyList()
            else {
                val parsed = RruleParser.parse(compiledRrule, emptyList()) ?: return@derivedStateOf emptyList()
                RruleExpander.expand(parsed, dtStart, dtStart, dtStart.plusYears(1)).take(10)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(nbBg)) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, "Close", tint = nbText)
            }
            Text("Recurrence Builder", color = nbText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Button(
                onClick = { if (compiledRrule.isNotBlank()) onUseRule(compiledRrule) },
                colors  = ButtonDefaults.buttonColors(containerColor = nbAccent),
                enabled = compiledRrule.isNotBlank()
            ) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Use Rule")
            }
        }

        // Palette
        NodePalette(onAdd = { type ->
            nodes.add(RuleNode(type = type, posX = 80f + nodes.size * 40f, posY = 80f + nodes.size * 30f,
                value = defaultValueFor(type)))
        })

        // Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .transformable(transformState)
                .graphicsLayer(scaleX = scale, scaleY = scale,
                    translationX = panOffset.x, translationY = panOffset.y)
        ) {
            nodes.forEachIndexed { idx, node ->
                DraggableNodeCard(
                    node     = node,
                    onMove   = { dx, dy -> nodes[idx] = node.copy(posX = node.posX + dx / scale, posY = node.posY + dy / scale) },
                    onDelete = { nodes.removeAt(idx) }
                )
            }
        }

        // Preview panel
        Column(modifier = Modifier.fillMaxWidth().background(nbCard).padding(12.dp)) {
            Text("RRULE: ${compiledRrule.ifBlank { "—" }}", color = nbDim, fontSize = 11.sp,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (previewDates.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Next occurrences:", color = nbDim, fontSize = 11.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    items(previewDates) { date ->
                        Box(
                            Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E2A3A)).padding(6.dp, 4.dp)
                        ) {
                            Text(date.format(DateTimeFormatter.ofPattern("MMM d")), color = nbAccent, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ── Node card ────────────────────────────────────────────────────────────────

@Composable
private fun DraggableNodeCard(
    node    : RuleNode,
    onMove  : (Float, Float) -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .offset { IntOffset(node.posX.roundToInt(), node.posY.roundToInt()) }
            .size(140.dp, 70.dp)
            .clip(RoundedCornerShape(12.dp))
            .background((nodeColors[node.type] ?: nbCard).copy(alpha = 0.85f))
            .border(1.dp, nbBorder, RoundedCornerShape(12.dp))
            .pointerInput(node.id) {
                var last = Offset.Zero
                detectTransformGestures(panZoomLock = true) { _, pan, _, _ ->
                    onMove(pan.x, pan.y)
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(nodeLabels[node.type] ?: "Node", color = Color.White, fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold)
                Icon(Icons.Default.Close, "Delete", tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp).clickable { onDelete() })
            }
            Text(
                text = node.value.ifBlank { "—" },
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

// ── Palette ──────────────────────────────────────────────────────────────────

@Composable
private fun NodePalette(onAdd: (NodeType) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF161616)).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(NodeType.entries) { type ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background((nodeColors[type] ?: nbCard).copy(alpha = 0.8f))
                    .clickable { onAdd(type) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(nodeLabels[type] ?: type.name, color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

// ── Compiler ─────────────────────────────────────────────────────────────────

private fun compileNodesToRrule(nodes: List<RuleNode>): String {
    val freqNode   = nodes.firstOrNull { it.type == NodeType.FREQUENCY }    ?: return ""
    val dayNode    = nodes.firstOrNull { it.type == NodeType.DAY_FILTER }
    val posNode    = nodes.firstOrNull { it.type == NodeType.POSITION_FILTER }
    val monthNode  = nodes.firstOrNull { it.type == NodeType.MONTH_FILTER }
    val boundNode  = nodes.firstOrNull { it.type == NodeType.BOUNDARY }
    val exclNode   = nodes.firstOrNull { it.type == NodeType.EXCLUDE_DATES }

    val freq = runCatching { RruleFreq.valueOf(freqNode.value) }.getOrNull() ?: return ""

    val byDay = dayNode?.value?.split(",")
        ?.mapNotNull { runCatching { com.example.calzone.data.rrule.DaySpec(DayOfWeek.valueOf(it.trim())) }.getOrNull() }
        ?.takeIf { it.isNotEmpty() } ?: emptyList()

    val bySetPos = posNode?.value?.split(",")
        ?.mapNotNull { it.trim().toIntOrNull() }
        ?.takeIf { it.isNotEmpty() } ?: emptyList()

    val byMonth = monthNode?.value?.split(",")
        ?.mapNotNull { it.trim().toIntOrNull() }
        ?.takeIf { it.isNotEmpty() } ?: emptyList()

    val count = if (boundNode?.value?.startsWith("COUNT=") == true)
        boundNode.value.removePrefix("COUNT=").toIntOrNull() else null

    val until = if (boundNode?.value?.startsWith("UNTIL=") == true)
        runCatching { LocalDate.parse(boundNode.value.removePrefix("UNTIL=")) }.getOrNull() else null

    return RruleBuilder.build(
        freq       = freq,
        interval   = 1,
        byDay      = byDay,
        bySetPos   = bySetPos,
        byMonthDay = emptyList(),
        byMonth    = byMonth,
        count      = count,
        until      = until
    )
}

private fun defaultValueFor(type: NodeType): String = when (type) {
    NodeType.FREQUENCY       -> "WEEKLY"
    NodeType.DAY_FILTER      -> "MONDAY"
    NodeType.POSITION_FILTER -> "1"
    NodeType.MONTH_FILTER    -> "1"
    NodeType.BOUNDARY        -> "COUNT=10"
    NodeType.EXCLUDE_DATES   -> ""
}

private fun seedNodesFromRrule(rrule: String, nodes: MutableList<RuleNode>) {
    val parsed = RruleParser.parse(rrule, emptyList()) ?: return
    nodes.add(RuleNode(type = NodeType.FREQUENCY, posX = 60f, posY = 60f, value = parsed.freq.name))
    if (parsed.byDay.isNotEmpty()) {
        nodes.add(RuleNode(type = NodeType.DAY_FILTER, posX = 240f, posY = 60f,
            value = parsed.byDay.joinToString(",") { it.dayOfWeek.name }))
    }
    if (parsed.count != null) {
        nodes.add(RuleNode(type = NodeType.BOUNDARY, posX = 60f, posY = 200f, value = "COUNT=${parsed.count}"))
    } else if (parsed.until != null) {
        nodes.add(RuleNode(type = NodeType.BOUNDARY, posX = 60f, posY = 200f, value = "UNTIL=${parsed.until}"))
    }
}
