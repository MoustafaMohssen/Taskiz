package com.moustafa.taskiz

import android.app.Application
import com.moustafa.taskiz.data.local.TaskizDatabase
import com.moustafa.taskiz.data.repository.OfflineRoutineRepository
import com.moustafa.taskiz.data.repository.RoutineRepository

/**
 * Holds the database and the repository. This is the seam where a dependency
 * injection framework would plug in later; the README explains why it is not
 * here yet.
 */
class TaskizApp : Application() {

    private val database: TaskizDatabase by lazy { TaskizDatabase.get(this) }

    val repository: RoutineRepository by lazy {
        OfflineRoutineRepository(
            taskDao = database.taskDao(),
            taskCheckDao = database.taskCheckDao(),
            dayEntryDao = database.dayEntryDao(),
            settingsDao = database.settingsDao(),
        )
    }
}
