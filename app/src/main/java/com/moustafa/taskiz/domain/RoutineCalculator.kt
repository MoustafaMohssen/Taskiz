package com.moustafa.taskiz.domain

import com.moustafa.taskiz.domain.model.Consistency
import com.moustafa.taskiz.domain.model.DayBar
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.DaySnapshot
import com.moustafa.taskiz.domain.model.Greeting
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Every rule the app has, as pure functions: which tasks are due, how a day is
 * scored, how a streak survives a skipped day, and what the consistency number
 * is. No Android, no database, no clock, so all of it is tested on the JVM.
 *
 * Two decisions worth knowing:
 *
 * 1. A skipped day is transparent. It does not add to the streak and it does not
 *    break it, and it is taken out of the consistency denominator instead of
 *    counting as a miss. That is the whole point of the feature: one day off
 *    should never cost the user their chain.
 * 2. A day is scored against the tasks that are due that day, not against the
 *    number of tasks that exist, so a task scheduled for Monday does not make
 *    Tuesday look like a failure.
 */
object RoutineCalculator {

    /** How far back a streak is allowed to look. */
    const val STREAK_WINDOW: Int = 400

    /** The window the consistency number reports on. */
    const val CONSISTENCY_WINDOW: Int = 30

    const val DEFAULT_CHART_DAYS: Int = 7

    /** Tasks that should appear on [date], in the user's order. */
    fun dueTasks(
        tasks: List<Task>,
        entry: DayEntry?,
        date: LocalDate,
        entriesByDate: Map<LocalDate, DayEntry>,
    ): List<Task> = tasks
        .filter { it.isActive }
        .filter { task ->
            task.schedule.isDueOn(date, doneInWeek(task.id, date, entriesByDate)) ||
                (task.schedule is Schedule.TimesPerWeek && entry?.isDone(task.id) == true)
        }

    /** How many days of [date]'s week the task has already been ticked on. */
    fun doneInWeek(
        taskId: Long,
        date: LocalDate,
        entriesByDate: Map<LocalDate, DayEntry>,
    ): Int {
        val monday = date.minusDays((date.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        var count = 0
        for (offset in 0..6) {
            if (entriesByDate[monday.plusDays(offset.toLong())]?.isDone(taskId) == true) count++
        }
        return count
    }

    /** One resolved day. */
    fun snapshot(
        tasks: List<Task>,
        entriesByDate: Map<LocalDate, DayEntry>,
        date: LocalDate,
    ): DaySnapshot {
        val entry = entriesByDate[date]
        val due = dueTasks(tasks, entry, date, entriesByDate)
        val done = due.count { entry?.isDone(it.id) == true }
        return DaySnapshot(
            date = date,
            doneCount = done,
            dueCount = due.size,
            isSkipped = entry?.skipped == true,
        )
    }

    /** [days] resolved days ending today, oldest first, gaps filled in. */
    fun snapshots(
        tasks: List<Task>,
        entries: Collection<DayEntry>,
        today: LocalDate,
        days: Int = STREAK_WINDOW,
    ): List<DaySnapshot> {
        if (days <= 0) return emptyList()
        val byDate = entries.associateBy { it.date }
        return (days - 1 downTo 0).map { offset ->
            snapshot(tasks, byDate, today.minusDays(offset.toLong()))
        }
    }

    /**
     * Consecutive complete days ending today, with skipped days passing through
     * untouched. An unfinished today falls back to yesterday, so a morning that
     * has not started yet never reads as a broken streak.
     */
    fun streak(snapshots: List<DaySnapshot>, today: LocalDate): Int {
        val byDate = snapshots.associateBy { it.date }
        val todaySnapshot = byDate[today]
        var cursor = if (todaySnapshot == null || (!todaySnapshot.isComplete && !todaySnapshot.isSkipped)) {
            today.minusDays(1)
        } else {
            today
        }
        var count = 0
        while (true) {
            val day = byDate[cursor] ?: break
            when {
                day.isSkipped -> cursor = cursor.minusDays(1)
                day.isComplete -> {
                    count++
                    cursor = cursor.minusDays(1)
                }
                else -> break
            }
        }
        return count
    }

    /** "22 من آخر 30 يوم", with skipped days left out of the 30. */
    fun consistency(
        snapshots: List<DaySnapshot>,
        today: LocalDate,
        window: Int = CONSISTENCY_WINDOW,
    ): Consistency {
        if (window <= 0) return Consistency(completed = 0, considered = 0)
        val first = today.minusDays((window - 1).toLong())
        val days = snapshots.filter { !it.date.isBefore(first) && !it.date.isAfter(today) }
        val considered = days.count { !it.isSkipped }
        val completed = days.count { it.isComplete }
        return Consistency(completed = completed, considered = considered.coerceAtLeast(0))
    }

    /** One bar per day for the last [days] days, oldest first, today last. */
    fun weekBars(
        snapshots: List<DaySnapshot>,
        today: LocalDate,
        days: Int = DEFAULT_CHART_DAYS,
    ): List<DayBar> {
        if (days <= 0) return emptyList()
        val byDate = snapshots.associateBy { it.date }
        return (days - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val snapshot = byDate[date]
            DayBar(
                date = date,
                percent = snapshot?.percent ?: 0,
                isToday = date == today,
                isSkipped = snapshot?.isSkipped == true,
            )
        }
    }

    /** Steps walked as a share of the target, clamped so the bar never overflows. */
    fun stepsFraction(steps: Int, target: Int): Float {
        if (target <= 0) return 0f
        return (steps.toFloat() / target).coerceIn(0f, 1f)
    }

    /** Which greeting fits the hour of the day. */
    fun greetingFor(hour: Int): Greeting = when (hour.coerceIn(0, 23)) {
        in 4..11 -> Greeting.MORNING
        in 12..16 -> Greeting.AFTERNOON
        in 17..21 -> Greeting.EVENING
        else -> Greeting.NIGHT
    }
}
