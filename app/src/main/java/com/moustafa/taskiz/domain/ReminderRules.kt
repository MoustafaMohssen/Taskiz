package com.moustafa.taskiz.domain

import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * When a reminder is worth posting, as pure functions.
 *
 * The rule the user asked for: a reminder fires only on a day the task is
 * actually due, and only while the task is still unchecked. A task scheduled for
 * Mondays never reminds on a Tuesday, and a task done at breakfast does not
 * remind at noon. Nothing here touches Android, the database or the clock, so
 * the whole rule is tested on the JVM; the worker only feeds it a date.
 */
object ReminderRules {

    /**
     * How many days ahead a single scheduled reminder looks for the next day the
     * task is due. Eight covers a weekly schedule plus today, so a Monday task
     * found on a Tuesday still gets its next reminder.
     */
    const val LOOKAHEAD_DAYS: Int = 8

    /** Whether [task] should notify on [date], given what the day already holds. */
    fun isReminderDue(
        task: Task,
        date: LocalDate,
        entriesByDate: Map<LocalDate, DayEntry>,
    ): Boolean {
        if (task.reminder == null) return false
        if (!task.isActive) return false
        val entry = entriesByDate[date]
        if (entry?.isDone(task.id) == true) return false
        // A skipped day is a day off, not a day to nag about.
        if (entry?.skipped == true) return false

        val doneInWeek = RoutineCalculator.doneInWeek(task.id, date, entriesByDate)
        return task.schedule.isDueOn(date, doneInWeek)
    }

    /**
     * The next moment [task] should remind, at or after [now], or null when the
     * task has no reminder or is never due again in the look-ahead window.
     */
    fun nextReminder(
        task: Task,
        entriesByDate: Map<LocalDate, DayEntry>,
        now: LocalDateTime,
    ): LocalDateTime? {
        val reminder = task.reminder ?: return null
        if (!task.isActive) return null
        for (offset in 0..LOOKAHEAD_DAYS) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val at = date.atTime(reminder)
            if (at.isBefore(now)) continue
            if (isReminderDue(task, date, entriesByDate)) return at
        }
        return null
    }
}
