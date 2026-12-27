package com.moustafa.routinetracker

import android.app.Application
import com.moustafa.routinetracker.data.local.RoutineDatabase
import com.moustafa.routinetracker.data.repository.OfflineRoutineRepository
import com.moustafa.routinetracker.data.repository.RoutineRepository

/**
 * Holds the database and the repository. This is the seam where a dependency
 * injection framework (Hilt) plugs in later; the README explains why it is not
 * here yet.
 */
class RoutineTrackerApp : Application() {

    private val database: RoutineDatabase by lazy { RoutineDatabase.get(this) }

    val repository: RoutineRepository by lazy {
        OfflineRoutineRepository(database.dayEntryDao(), database.settingsDao())
    }
}
