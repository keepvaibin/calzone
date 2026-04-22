package com.example.calzone.data.svg

import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF

/**
 * Serializes Android [Path] objects to a compact SVG path string (M/L/Q/C/Z subset)
 * and parses them back — used to persist S Pen strokes in Room.
 */
object SvgPathSerializer {

    /**
     * Converts an Android [Path] to a compact SVG path string by sampling
     * points along the path using [PathMeasure].
     *
     * The output is a sequence of "M x y L x y L x y ..." commands.
     * For smoothness, we record points every ~4px along the path.
     */
    fun pathToSvg(path: Path, sampleIntervalPx: Float = 4f): String {
        val measure = PathMeasure(path, false)
        val sb = StringBuilder()
        do {
            val length = measure.length
            if (length < 1f) continue
            var distance = 0f
            val pos = FloatArray(2)
            var first = true
            while (distance <= length) {
                measure.getPosTan(distance, pos, null)
                val x = "%.2f".format(pos[0])
                val y = "%.2f".format(pos[1])
                if (first) {
                    sb.append("M$x $y")
                    first = false
                } else {
                    sb.append(" L$x $y")
                }
                distance += sampleIntervalPx
            }
            // Ensure we always capture the end point
            if (distance - sampleIntervalPx < length) {
                measure.getPosTan(length, pos, null)
                sb.append(" L${"%.2f".format(pos[0])} ${"%.2f".format(pos[1])}")
            }
            if (sb.isNotEmpty()) sb.append(" ")
        } while (measure.nextContour())
        return sb.toString().trim()
    }

    /**
     * Parses an SVG path string (M/L/Z commands) back into an Android [Path].
     * Supports M (moveto), L (lineto), Z (closepath) — sufficient for sampled strokes.
     */
    fun svgToPath(svg: String): Path {
        val path  = Path()
        if (svg.isBlank()) return path
        // Tokenize by splitting on command letters, keeping the letter
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        for (ch in svg) {
            if (ch in "MmLlZzCcQqHhVv" && sb.isNotEmpty()) {
                tokens.add(sb.toString().trim())
                sb.clear()
            }
            sb.append(ch)
        }
        if (sb.isNotEmpty()) tokens.add(sb.toString().trim())

        for (token in tokens) {
            if (token.isBlank()) continue
            val cmd = token[0]
            val nums = token.drop(1).trim().split("\\s+".toRegex())
                .mapNotNull { it.toFloatOrNull() }
            when (cmd) {
                'M' -> if (nums.size >= 2) path.moveTo(nums[0], nums[1])
                'm' -> if (nums.size >= 2) path.rMoveTo(nums[0], nums[1])
                'L' -> {
                    var i = 0
                    while (i + 1 < nums.size) {
                        path.lineTo(nums[i], nums[i + 1])
                        i += 2
                    }
                }
                'l' -> {
                    var i = 0
                    while (i + 1 < nums.size) {
                        path.rLineTo(nums[i], nums[i + 1])
                        i += 2
                    }
                }
                'Q' -> if (nums.size >= 4) path.quadTo(nums[0], nums[1], nums[2], nums[3])
                'q' -> if (nums.size >= 4) path.rQuadTo(nums[0], nums[1], nums[2], nums[3])
                'C' -> if (nums.size >= 6) path.cubicTo(nums[0], nums[1], nums[2], nums[3], nums[4], nums[5])
                'Z', 'z' -> path.close()
            }
        }
        return path
    }

    /** Returns the bounding box of an SVG path string, or null if path is empty. */
    fun svgBounds(svg: String): RectF? {
        val path = svgToPath(svg)
        val rect = RectF()
        path.computeBounds(rect, true)
        return if (rect.isEmpty) null else rect
    }
}
