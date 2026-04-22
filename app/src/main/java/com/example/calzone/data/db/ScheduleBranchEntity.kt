package com.example.calzone.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Git-style schedule branch. Events cloned into a branch carry a matching [branchId]
 * in EventEntity. Only one branch is active at a time (isActive = true).
 * The main calendar has branchId = null in EventEntity.
 */
@Entity(tableName = "schedule_branches")
data class ScheduleBranchEntity(
    @PrimaryKey val branchId: String,          // UUID
    val name: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isActive: Boolean = false,
    /** ISO dates of the range this branch covers, JSON: {"start":"2026-04-21","end":"2026-04-28"} */
    val dateRangeJson: String = ""
)
