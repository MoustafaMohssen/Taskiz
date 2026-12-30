package com.moustafa.taskiz.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A task as it is stored. The schedule is flattened into three columns so the
 * row stays one row: the kind, a weekday bitmask, and the weekly target.
 *
 * Deleting a task sets [deletedAt] instead of removing the row, so the days it
 * took part in keep their checks and can still be read back.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val colorArgb: Int,
    val note: String = "",
    val position: Int = 0,
    val scheduleKind: String = "DAILY",
    val weekdayMask: Int = 0,
    val timesPerWeek: Int = 7,
    /** Minutes after midnight, or null when the task has no reminder. */
    val reminderMinutes: Int? = null,
    val createdAt: Long = 0L,
    val deletedAt: Long? = null,
)
