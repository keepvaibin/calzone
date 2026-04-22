package com.example.calzone.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Full Calzone Payload v4 — God Mode JSON schema */
@Serializable
data class CalzonePayload(
    @SerialName("payload_id") val payloadId: String,
    val metadata: MetadataPayload? = null,
    val event: EventPayload,
    val schedule: SchedulePayload,
    val recurrence: RecurrencePayload = RecurrencePayload(),
    val alerts: List<AlertPayload> = emptyList()
)

@Serializable
data class MetadataPayload(
    @SerialName("target_calendar") val targetCalendar: String = "primary",
    @SerialName("lock_time_zone") val lockTimeZone: Boolean = false
)

@Serializable
data class EventPayload(
    val title: String,
    val description: String = "",
    val location: LocationPayload? = null,
    val visuals: VisualsPayload = VisualsPayload()
)

@Serializable
data class LocationPayload(
    val name: String = "",
    @SerialName("hide_place_name_in_ui") val hidePlaceName: Boolean = false
)

@Serializable
data class VisualsPayload(
    @SerialName("ui_color_hex") val uiColorHex: String = "#4285F4",
    @SerialName("icon_tag") val iconTag: String = "",
    @SerialName("sticker_id") val stickerId: String = "",
    @SerialName("canvas_overlay_svg") val canvasOverlaySvg: String = ""
)

@Serializable
data class SchedulePayload(
    val timezone: String = "UTC",
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    @SerialName("is_all_day") val isAllDay: Boolean = false
)

@Serializable
data class RecurrencePayload(
    @SerialName("is_recurring") val isRecurring: Boolean = false,
    @SerialName("rrule_string") val rruleString: String = "",
    @SerialName("exceptions_dates") val exceptionsDates: List<String> = emptyList()
)

@Serializable
data class AlertPayload(
    @SerialName("offset_unit") val offsetUnit: String = "minutes",
    @SerialName("offset_value") val offsetValue: Int = 0,
    @SerialName("alert_style") val alertStyle: String = "heads_up_notification",
    @SerialName("background_override") val backgroundOverride: String = "blur_dark",
    val message: String = "",
    @SerialName("vibrate_pattern") val vibratePattern: List<Long>? = null,
    @SerialName("bypass_dnd") val bypassDnd: Boolean = false
)

