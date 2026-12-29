package com.moustafa.taskiz.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moustafa.taskiz.data.local.TaskizDatabase
import com.moustafa.taskiz.data.repository.buildEntries
import com.moustafa.taskiz.data.repository.toDomain
import com.moustafa.taskiz.domain.ReminderRules
import java.time.LocalDate

/**
 * One scheduled reminder coming due.
 *
 * The worker does not trust that the reminder is still wanted: it re-reads the
 * task and the day, and posts only if the task is still due and still
 * unchecked. A reminder that was answered before it arrived therefore posts
 * nothing, which is the behaviour the user asked for.
 */
class TaskReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, NO_TASK)
        if (taskId == NO_TASK) return Result.success()

        val date = LocalDate.ofEpochDay(
            inputData.getLong(KEY_EPOCH_DAY, LocalDate.now().toEpochDay()),
        )

        val database = TaskizDatabase.get(applicationContext)
        val task = database.taskDao().all()
            .firstOrNull { it.id == taskId }
            ?.toDomain()
            ?: return Result.success()

        val entries = buildEntries(database.dayEntryDao().all(), database.taskCheckDao().all())
        val entriesByDate = entries.associateBy { it.date }

        if (ReminderRules.isReminderDue(task, date, entriesByDate)) {
            ReminderNotifier.post(applicationContext, task)
        }

        // A reminder is a schedule, not one alarm: line up the next day it is due.
        val tasks = database.taskDao().all().map { it.toDomain() }
        ReminderScheduler(applicationContext).sync(tasks, entries)
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "taskId"
        const val KEY_EPOCH_DAY = "epochDay"
        private const val NO_TASK = -1L
    }
}
