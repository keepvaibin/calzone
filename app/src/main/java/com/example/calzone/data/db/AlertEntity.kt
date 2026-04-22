package com.example.calzone.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Alarm style constants — mirrors JSON "alert_style" values. */
object AlertStyle {
    const val HEADS_UP = "heads_up_notification"
    const val FULL_SCREEN = "full_screen_samsung_alarm"
}

/** Firing state for each alert row. */
enum class AlertStatus { PENDING, FIRED, DISMISSED }

/**
 * One row per alert parsed from a CalzonePayload.alerts array.
 * Foreign-keyed to [EventEntity] so cascading deletes work cleanly.
 */
@Entity(
    tableName = "alerts",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["payloadId"],
            childColumns = ["payloadId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("payloadId"), Index("triggerEpochMillis"), Index("status")]
)
data class AlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    /** Back-reference to the owning event */
    val payloadId: String,

    /** Exact UTC epoch-millis when the alarm should fire */
    val triggerEpochMillis: Long,

    /** "heads_up_notification" or "full_screen_samsung_alarm" */
    val alertStyle: String,

    /** Human-readable message shown in notification / alarm screen */
    val message: String,

    /**
     * Vibration pattern serialised as a comma-separated string, e.g. "0,1000,500,1000".
     * Null when the payload provides no pattern.
     */
    val vibratePatternCsv: String?,

    /** Whether this alert should bypass Do-Not-Disturb */
    val bypassDnd: Boolean,

    /** Background style for the full-screen alarm, e.g. "blur_dark" */
    val backgroundOverride: String = "blur_dark",

    /** Lifecycle state of this alert */
    val status: AlertStatus = AlertStatus.PENDING
)

