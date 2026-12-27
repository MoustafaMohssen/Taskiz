package com.moustafa.routinetracker.domain

import com.moustafa.routinetracker.domain.model.DayEntry
import com.moustafa.routinetracker.domain.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RoutineCalculatorTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 27)

    private fun complete(date: LocalDate): DayEntry =
        DayEntry(date = date, done = Habit.entries.toSet())

    private fun partial(date: LocalDate, habits: Set<Habit>): DayEntry =
        DayEntry(date = date, done = habits)

    @Test
    fun `a missing day is at zero percent`() {
        assertEquals(0, RoutineCalculator.progressPercent(null))
    }

    @Test
    fun `two of seven habits is twenty nine percent`() {
        val entry = partial(today, setOf(Habit.EXERCISE, Habit.STUDY))
        assertEquals(29, RoutineCalculator.progressPercent(entry))
    }

    @Test
    fun `all seven habits is one hundred percent`() {
        assertEquals(100, RoutineCalculator.progressPercent(complete(today)))
        assertTrue(RoutineCalculator.isComplete(complete(today)))
        assertFalse(RoutineCalculator.isComplete(partial(today, setOf(Habit.EXERCISE))))
        assertFalse(RoutineCalculator.isComplete(null))
    }

    @Test
    fun `streak counts consecutive complete days ending today`() {
        val entries = listOf(
            complete(today),
            complete(today.minusDays(1)),
            complete(today.minusDays(2)),
        )
        assertEquals(3, RoutineCalculator.streak(entries, today))
    }

    @Test
    fun `an unfinished today keeps the streak alive from yesterday`() {
        val entries = listOf(
            partial(today, setOf(Habit.EXERCISE)),
            complete(today.minusDays(1)),
            complete(today.minusDays(2)),
        )
        assertEquals(2, RoutineCalculator.streak(entries, today))
    }

    @Test
    fun `a missed day breaks the streak`() {
        val entries = listOf(
            complete(today),
            complete(today.minusDays(2)),
            complete(today.minusDays(3)),
        )
        assertEquals(1, RoutineCalculator.streak(entries, today))
    }

    @Test
    fun `no entries means no streak`() {
        assertEquals(0, RoutineCalculator.streak(emptyList(), today))
    }

    @Test
    fun `future days never count towards the streak`() {
        val entries = listOf(complete(today), complete(today.plusDays(1)))
        assertEquals(1, RoutineCalculator.streak(entries, today))
    }

    @Test
    fun `a habit can be checked and unchecked`() {
        val entry = DayEntry(date = today)
        val checked = entry.withHabit(Habit.EXERCISE, true)
        assertTrue(checked.isDone(Habit.EXERCISE))
        assertEquals(1, checked.completedCount)

        val unchecked = checked.withHabit(Habit.EXERCISE, false)
        assertFalse(unchecked.isDone(Habit.EXERCISE))
        assertEquals(0, unchecked.completedCount)
    }
}
