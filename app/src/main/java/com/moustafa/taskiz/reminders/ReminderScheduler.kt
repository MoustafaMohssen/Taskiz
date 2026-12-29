package com.moustafa.taskiz.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.moustafa.taskiz.domain.ReminderRules
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Task
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Turns "this task reminds at 7:00 on the days it is due" into work.
 *
 * One unique piece of work per task, named after it, so scheduling the same
 * task twice replaces the pending reminder instead of stacking a second one.
 * WorkManager is used rather than an exact alarm because a reminder does not
 * need the second, and an inexact alarm needs no special permission and
 * survives the phone being off.
 *
 * [sync] is the only entry point and always schedules from the whole list, so
 * the scheduled reminders cannot drift away from what the database says.
 */
class ReminderScheduler(private val context: Context) {

    suspend fun sync(
        tasks: List<Task>,
        entries: List<DayEntry>,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        val workManager = WorkManager.getInstance(context)
        val entriesByDate = entries.associateBy { it.date }
        val wanted = mutableSetOf<String>()

        tasks.forEach { task ->
            val next = ReminderRules.nextReminder(task, entriesByDate, now) ?: return@forEach
            val name = workName(task.id)
            wanted += name

            val delay = Duration.between(now, next).toMillis().coerceAtLeast(0L)
            val request = OneTimeWorkRequestBuilder<TaskReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        TaskReminderWorker.KEY_TASK_ID to task.id,
                        TaskReminderWorker.KEY_EPOCH_DAY to next.toLocalDate().toEpochDay(),
                    ),
                )
                .addTag(TAG)
                .build()

            workManager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
        }

        // A task whose reminder was removed, or that was deleted, keeps no work.
        runCatching {
            workManager.getWorkInfosByTag(TAG).await().forEach { info ->
                if (info.state.isFinished) return@forEach
                val name = info.tags.firstOrNull { it.startsWith(NAME_PREFIX) } ?: return@forEach
                if (name !in wanted) workManager.cancelUniqueWork(name)
            }
        }
    }

    companion object {
        const val TAG = "task-reminder"
        private const val NAME_PREFIX = "reminder-"

        fun workName(taskId: Long): String = "$NAME_PREFIX$taskId"
    }
}
