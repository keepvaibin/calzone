package com.example.calzone.data.branch

import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.EventEntity
import com.example.calzone.data.db.ScheduleBranchEntity
import com.example.calzone.data.preferences.CalzonePreferences
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class BranchDiff(
    val added: List<EventEntity>,
    val modified: List<Pair<EventEntity, EventEntity>>,  // Pair(mainVersion, branchVersion)
    val deleted: List<EventEntity>
)

@Singleton
class BranchManager @Inject constructor(
    private val dao: CalzoneDao,
    private val prefs: CalzonePreferences
) {
    /**
     * Create a new schedule branch by cloning events in [startDate]..[endDate].
     * Returns the new branchId.
     */
    suspend fun createBranch(name: String, startDate: LocalDate, endDate: LocalDate): String {
        val branchId = UUID.randomUUID().toString()
        val startMillis = startDate.toEpochDay() * 86_400_000L
        val endMillis   = endDate.toEpochDay()   * 86_400_000L + 86_399_999L

        // Clone main-calendar events in range into new branch
        val mainEvents = dao.getEventsInRange(startMillis, endMillis)
            .filter { it.branchId.isBlank() }

        val cloned = mainEvents.map { event ->
            event.copy(
                payloadId = UUID.randomUUID().toString(),
                branchId  = branchId
            )
        }
        cloned.forEach { dao.upsertEvent(it) }

        val branch = ScheduleBranchEntity(
            branchId        = branchId,
            name            = name,
            createdAtMillis = System.currentTimeMillis(),
            isActive        = false,
            dateRangeJson   = """{"start":"$startDate","end":"$endDate"}"""
        )
        dao.upsertBranch(branch)
        return branchId
    }

    /** Switch the active branch. Persists choice to DataStore. */
    suspend fun switchBranch(branchId: String) {
        dao.switchToBranch(branchId)
        prefs.setActiveBranchId(branchId)
    }

    /** Switch back to main calendar (branchId = ""). */
    suspend fun switchToMain() {
        dao.switchToMain()
        prefs.setActiveBranchId("")
    }

    /**
     * Merge branch events back into main calendar for the branch's date range.
     * Deletes the branch after successful merge.
     */
    suspend fun mergeBranch(branchId: String) {
        val branchEvents = dao.getEventsInRange(Long.MIN_VALUE, Long.MAX_VALUE)
            .filter { it.branchId == branchId }

        if (branchEvents.isEmpty()) {
            dao.deleteBranch(branchId)
            return
        }

        val startMillis = branchEvents.minOf { it.startEpochMillis }
        val endMillis   = branchEvents.maxOf { endMillisOf(it) }

        // Delete main-calendar events in that range
        val mainEventsInRange = dao.getEventsInRange(startMillis, endMillis)
            .filter { it.branchId.isBlank() }
        mainEventsInRange.forEach { dao.deleteEvent(it.payloadId) }

        // Copy branch events to main (clear branchId)
        branchEvents.map { it.copy(branchId = "") }.forEach { dao.upsertEvent(it) }

        // Remove branch metadata
        dao.deleteBranch(branchId)
        prefs.setActiveBranchId("")
    }

    /** Compute a diff between main calendar and branch for the branch's date range. */
    suspend fun diffBranch(branchId: String): BranchDiff {
        val branchEvents = dao.getEventsInRange(Long.MIN_VALUE, Long.MAX_VALUE)
            .filter { it.branchId == branchId }

        if (branchEvents.isEmpty()) return BranchDiff(emptyList(), emptyList(), emptyList())

        val startMillis = branchEvents.minOf { it.startEpochMillis }
        val endMillis   = branchEvents.maxOf { endMillisOf(it) }

        val mainEvents = dao.getEventsInRange(startMillis, endMillis)
            .filter { it.branchId.isBlank() }

        val mainByKey    = mainEvents.associateBy { "${it.title}|${it.startEpochMillis}" }
        val branchByKey  = branchEvents.associateBy { "${it.title}|${it.startEpochMillis}" }

        val added   = branchEvents.filter { "${it.title}|${it.startEpochMillis}" !in mainByKey }
        val deleted = mainEvents.filter   { "${it.title}|${it.startEpochMillis}" !in branchByKey }
        val modified = branchEvents.mapNotNull { branchEvent ->
            val key       = "${branchEvent.title}|${branchEvent.startEpochMillis}"
            val mainEvent = mainByKey[key] ?: return@mapNotNull null
            if (mainEvent.endTimeIso  != branchEvent.endTimeIso  ||
                mainEvent.description != branchEvent.description ||
                mainEvent.uiColorHex  != branchEvent.uiColorHex) {
                Pair(mainEvent, branchEvent)
            } else null
        }
        return BranchDiff(added, modified, deleted)
    }

    private fun endMillisOf(event: EventEntity): Long =
        runCatching { Instant.parse(event.endTimeIso).toEpochMilli() }
            .getOrDefault(event.startEpochMillis + 3_600_000L)
}
