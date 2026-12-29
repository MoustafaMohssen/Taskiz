package com.moustafa.taskiz.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One row per day for the things that belong to the day rather than to a task:
 * the step count, the day's note, and whether the day was skipped.
 */
@Entity(tableName = "day_entries")
data class DayEntryEntity(
    @PrimaryKey val date: LocalDate,
    val steps: Int = 0,
    val note: String = "",
    val skipped: Boolean = false,
)
