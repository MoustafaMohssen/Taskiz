package com.moustafa.taskiz

import android.app.Application
import com.moustafa.taskiz.data.local.TaskizDatabase
import com.moustafa.taskiz.data.repository.OfflineRoutineRepository
import com.moustafa.taskiz.data.repository.RoutineRepository
import com.moustafa.taskiz.reminders.ReminderNotifier
import com.moustafa.taskiz.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Holds the database and the repository. This is the seam where a dependency
 * injection framework would plug in later; the README explains why it is not
 * here yet.
 */
class TaskizApp : Application() {

    private val database: TaskizDatabase by lazy { TaskizDatabase.get(this) }

    val repository: RoutineRepository by lazy {
        OfflineRoutineRepository(
            database = database,
            taskDao = database.taskDao(),
            taskCheckDao = database.taskCheckDao(),
            dayEntryDao = database.dayEntryDao(),
            settingsDao = database.settingsDao(),
        )
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.ensureChannel(this)

        // One place keeps the scheduled alarms equal to the data: whenever a task
        // or a day changes, every reminder is worked out again from the whole
        // list, so adding, ticking, editing or deleting a task can never leave a
        // stale alarm behind. Each sync replaces the pending alarm for the task
        // that still wants one and cancels the alarm of a task that does not.
        appScope.launch {
            combine(
                repository.observeTasks(),
                repository.observeEntries(),
            ) { tasks, entries -> tasks to entries }
                .collectLatest { (tasks, entries) ->
                    ReminderScheduler(this@TaskizApp).sync(tasks, entries)
                }
        }
    }
}
