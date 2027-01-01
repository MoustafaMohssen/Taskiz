package com.moustafa.taskiz.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.moustafa.taskiz.domain.ReminderRules
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Task
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Turns "this task reminds at 7:00 on the days it is due" into real alarms.
 *
 * An exact alarm, not a job: [AlarmManager.setExactAndAllowWhileIdle] is the only
 * thing on Android that is promised to run at a chosen minute with the app closed
 * and the phone in Doze. WorkManager was used before and it is a job queue, so on
 * a Samsung it only ran the next time the app was opened, which is exactly the
 * bug the user reported.
 *
 * If the user has not granted SCHEDULE_EXACT_ALARM the alarm is still set, with
 * [AlarmManager.setAndAllowWhileIdle]: Doze may defer it by a few minutes, so a
 * reminder arrives late instead of never.
 *
 * [sync] is the only entry point and always schedules from the whole list, so the
 * pending alarms can never drift away from what the database says. The ids that
 * were scheduled last time are kept in preferences, so an alarm belonging to a
 * task that has since lost its reminder (or was deleted) can be cancelled.
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun sync(
        tasks: List<Task>,
        entries: List<DayEntry>,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        val manager = alarmManager ?: return
        val entriesByDate = entries.associateBy { it.date }
        val wanted = mutableSetOf<Long>()

        tasks.forEach { task ->
            val next = ReminderRules.nextReminder(task, entriesByDate, now) ?: return@forEach
            wanted += task.id
            set(manager, task.id, next)
        }

        // A task whose reminder was removed, or that was deleted, keeps no alarm.
        scheduled().forEach { id ->
            if (id !in wanted) {
                manager.cancel(pendingIntent(id, PendingIntent.FLAG_UPDATE_CURRENT))
                forget(id)
            }
        }
    }

    private fun set(manager: AlarmManager, taskId: Long, at: LocalDateTime) {
        val triggerAtMillis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = pendingIntent(taskId, PendingIntent.FLAG_UPDATE_CURRENT)
        val exact = canScheduleExact(manager)
        val placed = runCatching {
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
            }
        }.onFailure { error ->
            // Some Samsung builds refuse an exact alarm even when the grant is
            // there; a late reminder is still better than a lost one.
            Log.w(TAG, "exact alarm refused for task $taskId, falling back", error)
            runCatching {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
            }
        }
        if (placed.isSuccess) remember(taskId)
    }

    private fun pendingIntent(taskId: Long, flags: Int): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = TaskReminderReceiver.ACTION_REMIND
            // A distinct data URI per task, so two tasks reminding at the same
            // minute are two alarms and not one that replaces the other.
            data = Uri.parse("taskiz://reminder/$taskId")
            putExtra(TaskReminderReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(taskId),
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun scheduled(): Set<Long> = prefs()
        .getStringSet(KEY_IDS, emptySet())
        .orEmpty()
        .mapNotNull { it.toLongOrNull() }
        .toSet()

    private fun remember(taskId: Long) {
        val ids = scheduled() + taskId
        prefs().edit().putStringSet(KEY_IDS, ids.map { it.toString() }.toSet()).apply()
    }

    private fun forget(taskId: Long) {
        val ids = scheduled() - taskId
        prefs().edit().putStringSet(KEY_IDS, ids.map { it.toString() }.toSet()).apply()
    }

    private fun prefs() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    companion object {
        private const val TAG = "TaskizReminders"
        private const val PREFS = "taskiz_reminders"
        private const val KEY_IDS = "scheduled_task_ids"

        /** Stable per task, and small enough for the PendingIntent request code. */
        fun requestCode(taskId: Long): Int = (taskId % Int.MAX_VALUE).toInt()

        fun canScheduleExact(manager: AlarmManager): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                manager.canScheduleExactAlarms()
            } else {
                true
            }

        fun canScheduleExact(context: Context): Boolean {
            val manager = context.getSystemService(AlarmManager::class.java) ?: return false
            return canScheduleExact(manager)
        }
    }
}
