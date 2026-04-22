package com.example.calzone.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CalzoneDao {

    // ─── EventEntity ────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: EventEntity)

    @Query("SELECT * FROM events ORDER BY startEpochMillis ASC")
    fun observeAllEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE payloadId = :payloadId")
    suspend fun getEvent(payloadId: String): EventEntity?

    @Query("DELETE FROM events WHERE payloadId = :payloadId")
    suspend fun deleteEvent(payloadId: String)

    /** Events in a date range (epoch millis), non-deleted only */
    @Query("""
        SELECT * FROM events
        WHERE isDeleted = 0
          AND startEpochMillis >= :startMillis
          AND startEpochMillis < :endMillis
        ORDER BY startEpochMillis ASC
    """)
    suspend fun getEventsInRange(startMillis: Long, endMillis: Long): List<EventEntity>

    /** Events for a specific branch (or main calendar when branchId is empty) */
    @Query("""
        SELECT * FROM events
        WHERE isDeleted = 0 AND branchId = :branchId
        ORDER BY startEpochMillis ASC
    """)
    fun observeEventsForBranch(branchId: String): Flow<List<EventEntity>>

    // ─── AlertEntity ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlerts(alerts: List<AlertEntity>)

    @Query("""
        SELECT * FROM alerts
        WHERE status = 'PENDING' AND triggerEpochMillis > :nowMillis
        ORDER BY triggerEpochMillis ASC
        LIMIT 1
    """)
    suspend fun getNextPendingAlert(nowMillis: Long = System.currentTimeMillis()): AlertEntity?

    @Query("SELECT * FROM alerts WHERE id = :id")
    suspend fun getAlertById(id: Long): AlertEntity?

    @Update
    suspend fun updateAlert(alert: AlertEntity)

    @Query("UPDATE alerts SET status = 'FIRED' WHERE id = :id")
    suspend fun markAlertFired(id: Long)

    @Query("UPDATE alerts SET status = 'DISMISSED' WHERE id = :id")
    suspend fun markAlertDismissed(id: Long)

    @Query("""
        SELECT * FROM alerts
        WHERE payloadId = :payloadId AND status = 'PENDING'
        ORDER BY triggerEpochMillis ASC
    """)
    suspend fun getPendingAlertsForEvent(payloadId: String): List<AlertEntity>

    @Query("SELECT COUNT(*) FROM alerts WHERE status = 'PENDING' AND triggerEpochMillis > :nowMillis")
    fun observePendingCount(nowMillis: Long = System.currentTimeMillis()): Flow<Int>

    // ─── Transactional helpers ───────────────────────────────────────────────────

    @Transaction
    suspend fun upsertEventWithAlerts(event: EventEntity, alerts: List<AlertEntity>) {
        upsertEvent(event)
        insertAlerts(alerts)
    }

    /** Batch upsert — used by batch calendar import */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<EventEntity>)

    @Query("DELETE FROM events WHERE payloadId = :payloadId")
    suspend fun deleteEventCascade(payloadId: String)

    @Query("UPDATE events SET isDeleted = 1, deletedAtMillis = :ts WHERE payloadId = :payloadId")
    suspend fun softDeleteEvent(payloadId: String, ts: Long = System.currentTimeMillis())

    @Query("UPDATE events SET isDeleted = 0, deletedAtMillis = 0 WHERE payloadId = :payloadId")
    suspend fun restoreEvent(payloadId: String)

    @Query("DELETE FROM events WHERE isDeleted = 1")
    suspend fun purgeDeletedEvents()

    @Query("SELECT * FROM events WHERE isDeleted = 1 ORDER BY deletedAtMillis DESC")
    fun observeDeletedEvents(): Flow<List<EventEntity>>

    @Query("""
        SELECT * FROM events
        WHERE isDeleted = 0
          AND (title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%')
        ORDER BY startEpochMillis ASC
    """)
    fun searchEvents(q: String): Flow<List<EventEntity>>

    @Query("""
        SELECT e.*,
               COALESCE(COUNT(CASE WHEN a.status = 'PENDING' THEN 1 ELSE NULL END), 0) AS alertCount
        FROM events e
        LEFT JOIN alerts a ON a.payloadId = e.payloadId
        WHERE e.isDeleted = 0
        GROUP BY e.payloadId
        ORDER BY e.startEpochMillis ASC
    """)
    fun observeEventsWithAlertCount(): Flow<List<EventWithAlertCount>>

    // ─── WeatherCacheEntity ──────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeather(rows: List<WeatherCacheEntity>)

    @Query("SELECT * FROM weather_cache WHERE locationKey = :locationKey AND dateIso = :dateIso LIMIT 1")
    suspend fun getWeatherForDate(locationKey: String, dateIso: String): WeatherCacheEntity?

    @Query("""
        SELECT * FROM weather_cache
        WHERE locationKey = :locationKey AND dateIso >= :startIso AND dateIso <= :endIso
        ORDER BY dateIso ASC
    """)
    fun getWeatherRange(locationKey: String, startIso: String, endIso: String): Flow<List<WeatherCacheEntity>>

    @Query("DELETE FROM weather_cache WHERE fetchedAtMillis < :cutoffMillis")
    suspend fun purgeOldWeather(cutoffMillis: Long)

    // ─── CanvasAnnotationEntity ──────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnotation(annotation: CanvasAnnotationEntity)

    @Query("SELECT * FROM canvas_annotations WHERE localDate = :dateIso AND (branchId IS NULL OR branchId = '')")
    fun getAnnotationsForDate(dateIso: String): Flow<List<CanvasAnnotationEntity>>

    @Query("DELETE FROM canvas_annotations WHERE annotationId = :annotationId")
    suspend fun deleteAnnotation(annotationId: String)

    @Query("SELECT * FROM canvas_annotations WHERE branchId = :branchId ORDER BY localDate ASC")
    fun getAnnotationsForBranch(branchId: String): Flow<List<CanvasAnnotationEntity>>

    // ─── AutoTagRuleEntity ───────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: AutoTagRuleEntity)

    @Update
    suspend fun updateRule(rule: AutoTagRuleEntity)

    @Query("DELETE FROM auto_tag_rules WHERE ruleId = :ruleId")
    suspend fun deleteRule(ruleId: String)

    @Query("SELECT * FROM auto_tag_rules WHERE isEnabled = 1 ORDER BY priority ASC")
    fun observeAllRules(): Flow<List<AutoTagRuleEntity>>

    @Query("SELECT * FROM auto_tag_rules WHERE isEnabled = 1 ORDER BY priority ASC")
    suspend fun getAllRules(): List<AutoTagRuleEntity>

    // ─── ScheduleBranchEntity ────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBranch(branch: ScheduleBranchEntity)

    @Query("SELECT * FROM schedule_branches WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveBranch(): ScheduleBranchEntity?

    @Query("SELECT * FROM schedule_branches ORDER BY createdAtMillis DESC")
    fun observeBranches(): Flow<List<ScheduleBranchEntity>>

    @Query("DELETE FROM schedule_branches WHERE branchId = :branchId")
    suspend fun deleteBranch(branchId: String)

    @Query("UPDATE schedule_branches SET isActive = 0")
    suspend fun deactivateAllBranches()

    @Query("UPDATE schedule_branches SET isActive = 1 WHERE branchId = :branchId")
    suspend fun setActiveBranch(branchId: String)

    @Transaction
    suspend fun switchToBranch(branchId: String) {
        deactivateAllBranches()
        setActiveBranch(branchId)
    }

    @Transaction
    suspend fun switchToMain() {
        deactivateAllBranches()
    }

    // ─── CalendarSourceEntity ────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarSource(source: CalendarSourceEntity)

    @Query("SELECT * FROM calendar_sources ORDER BY isDefault DESC, name ASC")
    fun observeCalendarSources(): Flow<List<CalendarSourceEntity>>

    @Query("UPDATE calendar_sources SET isVisible = :visible WHERE calendarId = :calendarId")
    suspend fun setCalendarVisible(calendarId: String, visible: Boolean)

    @Query("SELECT * FROM calendar_sources WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultCalendar(): CalendarSourceEntity?
}

