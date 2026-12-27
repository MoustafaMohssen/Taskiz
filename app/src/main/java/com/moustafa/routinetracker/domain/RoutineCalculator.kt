package com.moustafa.routinetracker.domain

import com.moustafa.routinetracker.domain.model.DayEntry
import com.moustafa.routinetracker.domain.model.Habit
import java.time.LocalDate

/**
 * Pure progress and streak rules, kept free of Android and of the database so they
 * can be tested on the JVM without any test doubles.
 */
object RoutineCalculator {

    /** Total number of habits a complete day has. */
    val habitCount: Int = Habit.entries.size

    /** Share of the seven habits kept that day, rounded to a whole percent. */
    fun progressPercent(entry: DayEntry?): Int {
        if (entry == null) return 0
        val ratio = entry.completedCount.toDouble() / habitCount
        return Math.round(ratio * 100).toInt()
    }

    fun isComplete(entry: DayEntry?): Boolean = entry?.isComplete == true

    /**
     * Number of consecutive complete days ending today.
     *
     * If today is not complete yet the count runs back from yesterday, so an
     * unfinished morning does not wipe out a streak that is still alive.
     */
    fun streak(entries: Collection<DayEntry>, today: LocalDate): Int {
        val completeDays = entries
            .filter { it.isComplete }
            .mapTo(HashSet()) { it.date }

        var cursor = if (today in completeDays) today else today.minusDays(1)
        var count = 0
        while (cursor in completeDays) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }
}
