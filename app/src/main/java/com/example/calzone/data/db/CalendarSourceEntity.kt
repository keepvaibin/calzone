package com.example.calzone.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Named calendar source (analogous to Google Calendar "calendars").
 * EventEntity.calendarId references this.
 */
@Entity(tableName = "calendar_sources")
data class CalendarSourceEntity(
    @PrimaryKey val calendarId: String,   // UUID
    val name: String,
    val colorHex: String = "#4285F4",
    val isVisible: Boolean = true,
    val isDefault: Boolean = false
)
