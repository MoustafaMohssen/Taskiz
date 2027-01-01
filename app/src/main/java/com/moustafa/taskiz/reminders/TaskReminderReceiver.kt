package com.moustafa.taskiz.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.moustafa.taskiz.data.local.TaskizDatabase
import com.moustafa.taskiz.data.repository.buildEntries
import com.moustafa.taskiz.data.repository.toDomain
import com.moustafa.taskiz.domain.ReminderRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * One reminder coming due, with the app closed.
 *
 * This runs from a manifest-declared receiver, so the process is started for it:
 * nothing about the app being open, being in recents or having been swiped away
 * matters. The receiver does not trust that the reminder is still wanted, it
 * re-reads the task and the day and posts only if the task is still due and still
 * unchecked, then lines up the next day the task is due.
 */
class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, NO_TASK)
        if (taskId == NO_TASK) return

        val appContext = context.applicationContext
        val wakeLock = wakeLock(appContext)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                remind(appContext, taskId)
            } catch (error: Throwable) {
                Log.e(TAG, "reminder for task $taskId failed", error)
            } finally {
                runCatching { wakeLock?.release() }
                pending.finish()
            }
        }
    }

    private suspend fun remind(context: Context, taskId: Long) {
        val database = TaskizDatabase.get(context)
        val task = database.taskDao().all().firstOrNull { it.id == taskId }?.toDomain() ?: return
        val entries = buildEntries(database.dayEntryDao().all(), database.taskCheckDao().all())

        if (ReminderRules.isReminderDue(task, LocalDate.now(), entries.associateBy { it.date })) {
            ReminderNotifier.post(context, task)
        }

        // A reminder is a schedule, not one alarm: line up the next day it is due.
        val tasks = database.taskDao().all().map { it.toDomain() }
        ReminderScheduler(context).sync(tasks, entries)
    }

    /** The phone can go back to sleep between the alarm and the notification. */
    private fun wakeLock(context: Context): PowerManager.WakeLock? = runCatching {
        context.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$TAG:reminder")
            ?.apply {
                setReferenceCounted(false)
                acquire(WAKE_LOCK_MILLIS)
            }
    }.getOrNull()

    companion object {
        const val ACTION_REMIND = "com.moustafa.taskiz.action.REMIND"
        const val EXTRA_TASK_ID = "taskId"
        private const val NO_TASK = -1L
        private const val TAG = "TaskizReminders"
        private const val WAKE_LOCK_MILLIS = 20_000L
    }
}
