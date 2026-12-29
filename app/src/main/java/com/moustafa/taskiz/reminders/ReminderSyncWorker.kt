package com.moustafa.taskiz.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moustafa.taskiz.data.local.TaskizDatabase
import com.moustafa.taskiz.data.repository.buildEntries
import com.moustafa.taskiz.data.repository.toDomain

/**
 * Re-schedules every reminder from the database.
 *
 * Used after a reboot and after the app is updated, when WorkManager may have
 * lost the pending delays, and after an import has replaced the data.
 */
class ReminderSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val database = TaskizDatabase.get(applicationContext)
        val tasks = database.taskDao().all().map { it.toDomain() }
        val entries = buildEntries(database.dayEntryDao().all(), database.taskCheckDao().all())
        ReminderScheduler(applicationContext).sync(tasks, entries)
        return Result.success()
    }
}
