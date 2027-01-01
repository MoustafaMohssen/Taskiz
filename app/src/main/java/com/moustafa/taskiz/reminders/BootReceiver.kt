package com.moustafa.taskiz.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.moustafa.taskiz.data.local.TaskizDatabase
import com.moustafa.taskiz.data.repository.buildEntries
import com.moustafa.taskiz.data.repository.toDomain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Puts every alarm back after something the system did to them.
 *
 * A reboot clears every alarm, an app update clears them, and a clock or timezone
 * change makes the absolute times that were stored wrong. All four are answered
 * the same way: read the list and schedule it again from scratch. Without this a
 * phone that restarts overnight simply stops reminding.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> Unit

            else -> return
        }

        val appContext = context.applicationContext
        val wakeLock = wakeLock(appContext)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val database = TaskizDatabase.get(appContext)
                val tasks = database.taskDao().all().map { it.toDomain() }
                val entries = buildEntries(database.dayEntryDao().all(), database.taskCheckDao().all())
                ReminderScheduler(appContext).sync(tasks, entries)
            } catch (error: Throwable) {
                Log.e(TAG, "re-scheduling reminders after ${intent.action} failed", error)
            } finally {
                runCatching { wakeLock?.release() }
                pending.finish()
            }
        }
    }

    private fun wakeLock(context: Context): PowerManager.WakeLock? = runCatching {
        context.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$TAG:boot")
            ?.apply {
                setReferenceCounted(false)
                acquire(WAKE_LOCK_MILLIS)
            }
    }.getOrNull()

    companion object {
        private const val TAG = "TaskizReminders"
        private const val WAKE_LOCK_MILLIS = 20_000L
    }
}
