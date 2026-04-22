package com.example.calzone.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded

/**
 * Projection used by [CalzoneDao.observeEventsWithAlertCount] —
 * combines [EventEntity] columns with a computed count of PENDING alerts.
 */
data class EventWithAlertCount(
    @Embedded val event: EventEntity,
    @ColumnInfo(name = "alertCount") val alertCount: Int
)

