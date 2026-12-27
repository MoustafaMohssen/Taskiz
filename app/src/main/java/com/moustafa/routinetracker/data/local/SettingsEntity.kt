package com.moustafa.routinetracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Single-row table for the few settings the app has. */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val stepTarget: Int,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
