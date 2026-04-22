package com.example.calzone.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores S Pen / stylus drawing strokes serialised as an SVG path string.
 * One row per drawing session (lift of stylus). Linked to a calendar date and optionally a branch.
 */
@Entity(tableName = "canvas_annotations")
data class CanvasAnnotationEntity(
    @PrimaryKey val annotationId: String,        // UUID
    /** ISO date string "yyyy-MM-dd" of the calendar day this drawing is pinned to */
    val localDate: String,
    /** Serialised SVG path, e.g. "M10 10 L 90 50 Q 80 90 40 70" */
    val svgData: String,
    val colorHex: String = "#FFFFFF",
    val strokeWidthPx: Float = 6f,
    /** null = main calendar, non-null = belongs to a specific branch */
    val branchId: String? = null
)
