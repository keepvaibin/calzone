package com.example.calzone.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User-defined automation rule: if an event title/description matches [regexPattern],
 * automatically apply color, icon, and alert style. Rules are applied in ascending [priority] order;
 * first match wins.
 */
@Entity(tableName = "auto_tag_rules")
data class AutoTagRuleEntity(
    @PrimaryKey val ruleId: String,         // UUID
    /** Java regex pattern applied against title + description */
    val regexPattern: String,
    val colorHex: String,
    val iconTag: String,
    val alertStyle: String = "heads_up_notification",
    /** Lower number = higher priority (applied first) */
    val priority: Int = 0,
    val isEnabled: Boolean = true
)
