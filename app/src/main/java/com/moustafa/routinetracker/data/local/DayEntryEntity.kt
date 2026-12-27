package com.moustafa.routinetracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One row per day. Booleans are stored as separate columns instead of a joined
 * string so a habit can be queried or counted directly in SQL later on.
 */
@Entity(tableName = "day_entries")
data class DayEntryEntity(
    @PrimaryKey val date: LocalDate,
    val exercise: Boolean = false,
    val project: Boolean = false,
    val study: Boolean = false,
    val jobApplications: Boolean = false,
    val noUnhealthyFood: Boolean = false,
    val sugarInWindow: Boolean = false,
    val fajrWake: Boolean = false,
    val steps: Int = 0,
    val note: String = "",
)
