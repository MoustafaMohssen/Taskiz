package com.moustafa.taskiz.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * After a reboot, and after the app is updated, ask for a full re-schedule.
 *
 * WorkManager already keeps its own queue across a restart; this makes the
 * reminders line up again with the database even if the phone was off through
 * the time one of them should have fired.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> Unit

            else -> return
        }
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<ReminderSyncWorker>()
                .addTag(ReminderScheduler.TAG)
                .build(),
        )
    }
}
