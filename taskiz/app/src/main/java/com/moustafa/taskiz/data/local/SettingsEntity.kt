package com.moustafa.taskiz.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Single-row table for the few settings the app has. */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val stepTarget: Int = 8000,
    /** False until the starter suggestions have been answered, once. */
    val onboarded: Boolean = false,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
