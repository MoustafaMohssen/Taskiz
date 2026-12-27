package com.moustafa.routinetracker.domain.model

import java.time.LocalDate

/**
 * One day of the routine. [done] holds the habits that were kept that day, so a
 * half-finished day is simply a day with fewer entries in the set.
 */
data class DayEntry(
    val date: LocalDate,
    val done: Set<Habit> = emptySet(),
    val steps: Int = 0,
    val note: String = "",
) {
    val completedCount: Int get() = done.size

    val isComplete: Boolean get() = done.size == Habit.entries.size

    fun isDone(habit: Habit): Boolean = habit in done

    fun withHabit(habit: Habit, isDone: Boolean): DayEntry = copy(
        done = if (isDone) done + habit else done - habit,
    )
}
