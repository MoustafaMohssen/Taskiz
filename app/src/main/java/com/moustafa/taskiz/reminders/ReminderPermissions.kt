package com.moustafa.taskiz.reminders

import android.content.Context
import android.content.Intent

/**
 * What the app needs to be allowed to do for a reminder to land on the minute.
 *
 * Two grants, for two different reasons:
 *  - POST_NOTIFICATIONS, or there is nothing to show. Asked for in the editor at
 *    the moment a reminder is set, which is the only moment it means anything.
 *  - SCHEDULE_EXACT_ALARM, or the alarm is deferred by Doze. Also asked for in
 *    the editor, and the editor keeps a visible warning while it is off.
 */
object ReminderPermissions {

    /** The settings page that grants exact alarms, or null before Android 12. */
    fun exactAlarmRequest(context: Context): Intent? =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            Intent(
                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                android.net.Uri.parse("package:${context.packageName}"),
            )
        } else {
            null
        }

    fun canScheduleExact(context: Context): Boolean = ReminderScheduler.canScheduleExact(context)
}
