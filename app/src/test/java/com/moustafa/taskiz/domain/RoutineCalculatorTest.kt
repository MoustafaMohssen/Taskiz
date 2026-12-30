package com.moustafa.taskiz.domain

import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Greeting
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RoutineCalculatorTest {

    // A Monday, so weekday arithmetic in the tests stays readable.
    private val today: LocalDate = LocalDate.of(2026, 12, 28)

    private fun task(
        id: Long,
        schedule: Schedule = Schedule.Daily,
        deletedAt: Long? = null,
    ) = Task(id = id, name = "task $id", schedule = schedule, deletedAt = deletedAt)

    private fun entry(date: LocalDate, done: Set<Long> = emptySet(), skipped: Boolean = false) =
        DayEntry(date = date, doneTaskIds = done, skipped = skipped)

    private fun snapshots(
        tasks: List<Task>,
        entries: List<DayEntry>,
        days: Int = 30,
    ) = RoutineCalculator.snapshots(tasks, entries, today, days)

    // ---- which tasks are due -------------------------------------------------

    @Test
    fun `a daily task is due every day`() {
        val tasks = listOf(task(1))
        assertTrue(RoutineCalculator.dueTasks(tasks, null, today, emptyMap()).isNotEmpty())
        assertTrue(
            RoutineCalculator.dueTasks(tasks, null, today.minusDays(3), emptyMap()).isNotEmpty(),
        )
    }

    @Test
    fun `a weekday task is only due on its days`() {
        val mondayOnly = listOf(task(1, Schedule.Weekdays(setOf(DayOfWeek.MONDAY))))
        assertTrue(RoutineCalculator.dueTasks(mondayOnly, null, today, emptyMap()).isNotEmpty())
        assertTrue(
            RoutineCalculator.dueTasks(mondayOnly, null, today.plusDays(1), emptyMap()).isEmpty(),
        )
    }

    @Test
    fun `a weekday task with no days selected falls back to every day`() {
        val tasks = listOf(task(1, Schedule.Weekdays(emptySet())))
        assertTrue(RoutineCalculator.dueTasks(tasks, null, today, emptyMap()).isNotEmpty())
        assertTrue(
            RoutineCalculator.dueTasks(tasks, null, today.plusDays(4), emptyMap()).isNotEmpty(),
        )
    }

    @Test
    fun `a flexible task is due until its weekly target is met`() {
        val tasks = listOf(task(1, Schedule.TimesPerWeek(3)))
        val entries = mapOf(
            today to entry(today, setOf(1L)),
            today.plusDays(1) to entry(today.plusDays(1), setOf(1L)),
        )
        assertEquals(
            "two of three done, still due",
            1,
            RoutineCalculator.dueTasks(tasks, null, today.plusDays(2), entries).size,
        )
        val full = entries + (today.plusDays(2) to entry(today.plusDays(2), setOf(1L)))
        assertEquals(
            "three of three done, no longer due",
            0,
            RoutineCalculator.dueTasks(tasks, null, today.plusDays(3), full).size,
        )
    }

    @Test
    fun `a flexible task stays due on a day it is already done`() {
        val tasks = listOf(task(1, Schedule.TimesPerWeek(1)))
        val monday = entry(today, setOf(1L))
        val entries = mapOf(today to monday)
        assertEquals(
            "the card must not vanish from under the finger that ticked it",
            1,
            RoutineCalculator.dueTasks(tasks, monday, today, entries).size,
        )
    }

    @Test
    fun `done in week only counts the same monday to sunday week`() {
        val yesterday = today.minusDays(1)
        assertTrue("sunday is the previous week", yesterday.dayOfWeek == DayOfWeek.SUNDAY)
        val entries = mapOf(yesterday to entry(yesterday, setOf(1L)))
        assertEquals(0, RoutineCalculator.doneInWeek(1L, today, entries))
        assertEquals(1, RoutineCalculator.doneInWeek(1L, yesterday, entries))
    }

    @Test
    fun `a deleted task drops out of the day`() {
        val tasks = listOf(task(1), task(2, deletedAt = 5L))
        assertEquals(1, RoutineCalculator.dueTasks(tasks, null, today, emptyMap()).size)
    }

    // ---- how a day is scored -------------------------------------------------

    @Test
    fun `a day is scored against the tasks due that day`() {
        val mondayOnly = listOf(task(1, Schedule.Weekdays(setOf(DayOfWeek.MONDAY))))
        val tuesday = today.plusDays(1)
        val monday = RoutineCalculator.snapshot(mondayOnly, emptyMap(), today)
        val next = RoutineCalculator.snapshot(mondayOnly, emptyMap(), tuesday)

        assertEquals(1, monday.dueCount)
        assertEquals(0, next.dueCount)
        assertEquals(0, next.percent)
    }

    @Test
    fun `a day with nothing due is at zero and not complete`() {
        val snapshot = RoutineCalculator.snapshot(emptyList(), emptyMap(), today)
        assertEquals(0, snapshot.dueCount)
        assertEquals(0, snapshot.percent)
        assertFalse(snapshot.isComplete)
    }

    @Test
    fun `a complete day is every due task ticked`() {
        val tasks = listOf(task(1), task(2))
        val byDate = mapOf(today to entry(today, setOf(1L, 2L)))
        val snapshot = RoutineCalculator.snapshot(tasks, byDate, today)
        assertTrue(snapshot.isComplete)
        assertEquals(100, snapshot.percent)
        assertEquals(2, snapshot.doneCount)
    }

    @Test
    fun `progress rounds to the nearest whole percent`() {
        val tasks = (1L..3L).map { task(it) }
        val byDate = mapOf(today to entry(today, setOf(1L)))
        assertEquals(33, RoutineCalculator.snapshot(tasks, byDate, today).percent)

        val two = mapOf(today to entry(today, setOf(1L, 2L)))
        assertEquals(67, RoutineCalculator.snapshot(tasks, two, today).percent)
    }

    // ---- the streak ----------------------------------------------------------

    @Test
    fun `streak counts consecutive complete days`() {
        val tasks = listOf(task(1))
        val entries = (0L..2L).map { offset ->
            val date = today.minusDays(offset)
            entry(date, setOf(1L))
        }
        assertEquals(3, RoutineCalculator.streak(snapshots(tasks, entries), today))
    }

    @Test
    fun `an unfinished today keeps the streak alive from yesterday`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today),
            entry(today.minusDays(1), setOf(1L)),
            entry(today.minusDays(2), setOf(1L)),
        )
        assertEquals(2, RoutineCalculator.streak(snapshots(tasks, entries), today))
    }

    @Test
    fun `a missed day breaks the streak`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, setOf(1L)),
            entry(today.minusDays(2), setOf(1L)),
            entry(today.minusDays(3), setOf(1L)),
        )
        assertEquals(1, RoutineCalculator.streak(snapshots(tasks, entries), today))
    }

    @Test
    fun `a skipped day freezes the streak instead of breaking it`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, setOf(1L)),
            entry(today.minusDays(1), skipped = true),
            entry(today.minusDays(2), setOf(1L)),
            entry(today.minusDays(3), setOf(1L)),
        )
        assertEquals(
            "a day off must not cost the chain",
            3,
            RoutineCalculator.streak(snapshots(tasks, entries), today),
        )
    }

    @Test
    fun `skipping today does not break the streak`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, skipped = true),
            entry(today.minusDays(1), setOf(1L)),
        )
        assertEquals(1, RoutineCalculator.streak(snapshots(tasks, entries), today))
    }

    @Test
    fun `two skipped days in a row still keep the chain`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, setOf(1L)),
            entry(today.minusDays(1), skipped = true),
            entry(today.minusDays(2), skipped = true),
            entry(today.minusDays(3), setOf(1L)),
        )
        assertEquals(2, RoutineCalculator.streak(snapshots(tasks, entries), today))
    }

    @Test
    fun `a skipped day never adds to the streak`() {
        val tasks = listOf(task(1))
        val entries = listOf(entry(today, skipped = true), entry(today.minusDays(1), skipped = true))
        assertEquals(0, RoutineCalculator.streak(snapshots(tasks, entries), today))
    }

    @Test
    fun `no history means no streak`() {
        assertEquals(0, RoutineCalculator.streak(snapshots(listOf(task(1)), emptyList()), today))
    }

    @Test
    fun `a future day never counts towards the streak`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, setOf(1L)),
            entry(today.plusDays(1), setOf(1L)),
        )
        assertEquals(1, RoutineCalculator.streak(snapshots(tasks, entries), today))
    }

    // ---- consistency ---------------------------------------------------------

    @Test
    fun `consistency counts complete days in the last thirty`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, setOf(1L)),
            entry(today.minusDays(1), setOf(1L)),
            entry(today.minusDays(2), setOf(1L)),
        )
        val consistency = RoutineCalculator.consistency(snapshots(tasks, entries), today)
        assertEquals(3, consistency.completed)
        assertEquals(30, consistency.considered)
        assertEquals(10, consistency.percent)
    }

    @Test
    fun `a skipped day is taken out of the consistency window`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, setOf(1L)),
            entry(today.minusDays(1), skipped = true),
        )
        val consistency = RoutineCalculator.consistency(snapshots(tasks, entries), today)
        assertEquals(1, consistency.completed)
        assertEquals(29, consistency.considered)
    }

    @Test
    fun `consistency ignores days older than the window`() {
        val tasks = listOf(task(1))
        val entries = listOf(
            entry(today, setOf(1L)),
            entry(today.minusDays(20), setOf(1L)),
        )
        val consistency = RoutineCalculator.consistency(snapshots(tasks, entries), today, window = 7)
        assertEquals(1, consistency.completed)
        assertEquals(7, consistency.considered)
    }

    @Test
    fun `a window of zero is empty rather than a division by zero`() {
        val consistency = RoutineCalculator.consistency(emptyList(), today, window = 0)
        assertEquals(0, consistency.completed)
        assertEquals(0, consistency.percent)
    }

    // ---- chart, steps, greeting ---------------------------------------------

    @Test
    fun `the week chart is seven days ending today`() {
        val bars = RoutineCalculator.weekBars(snapshots(listOf(task(1)), emptyList()), today)
        assertEquals(7, bars.size)
        assertEquals(today.minusDays(6), bars.first().date)
        assertEquals(today, bars.last().date)
        assertTrue(bars.last().isToday)
        assertEquals(1, bars.count { it.isToday })
    }

    @Test
    fun `a skipped day shows as a gap in the chart`() {
        val tasks = listOf(task(1))
        val entries = listOf(entry(today.minusDays(2), skipped = true))
        val bars = RoutineCalculator.weekBars(snapshots(tasks, entries), today)
        val skipped = bars.first { it.date == today.minusDays(2) }
        assertTrue(skipped.isSkipped)
        assertEquals(0, skipped.percent)
    }

    @Test
    fun `bars use the same percent as the day itself`() {
        val tasks = listOf(task(1), task(2))
        val yesterday = today.minusDays(1)
        val entries = listOf(entry(yesterday, setOf(1L)))
        val bars = RoutineCalculator.weekBars(snapshots(tasks, entries), today)
        assertEquals(50, bars.first { it.date == yesterday }.percent)
    }

    @Test
    fun `a chart with no days is empty`() {
        assertTrue(RoutineCalculator.weekBars(emptyList(), today, days = 0).isEmpty())
    }

    @Test
    fun `steps fraction stops at one hundred percent`() {
        assertEquals(0f, RoutineCalculator.stepsFraction(0, 8000), 0.001f)
        assertEquals(0.5f, RoutineCalculator.stepsFraction(4000, 8000), 0.001f)
        assertEquals(1f, RoutineCalculator.stepsFraction(12000, 8000), 0.001f)
    }

    @Test
    fun `a zero step target never divides by zero`() {
        assertEquals(0f, RoutineCalculator.stepsFraction(5000, 0), 0.001f)
        assertEquals(0f, RoutineCalculator.stepsFraction(5000, -100), 0.001f)
    }

    @Test
    fun `the greeting follows the hour of the day`() {
        assertEquals(Greeting.MORNING, RoutineCalculator.greetingFor(6))
        assertEquals(Greeting.MORNING, RoutineCalculator.greetingFor(11))
        assertEquals(Greeting.AFTERNOON, RoutineCalculator.greetingFor(12))
        assertEquals(Greeting.AFTERNOON, RoutineCalculator.greetingFor(16))
        assertEquals(Greeting.EVENING, RoutineCalculator.greetingFor(17))
        assertEquals(Greeting.EVENING, RoutineCalculator.greetingFor(21))
        assertEquals(Greeting.NIGHT, RoutineCalculator.greetingFor(22))
        assertEquals(Greeting.NIGHT, RoutineCalculator.greetingFor(2))
    }

    // ---- schedules -----------------------------------------------------------

    @Test
    fun `a schedule round trips through its stored form`() {
        val weekdays = Schedule.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        val mask = weekdays.weekdayMask()
        val back = Schedule.from(Schedule.Kind.WEEKDAYS, mask, 7)
        assertEquals(weekdays, back)
    }

    @Test
    fun `the weekday mask uses monday as bit zero`() {
        assertEquals(1, Schedule.Weekdays(setOf(DayOfWeek.MONDAY)).weekdayMask())
        assertEquals(64, Schedule.Weekdays(setOf(DayOfWeek.SUNDAY)).weekdayMask())
        assertEquals(127, Schedule.Weekdays(DayOfWeek.entries.toSet()).weekdayMask())
    }

    @Test
    fun `a weekly target is clamped between one and seven`() {
        val back = Schedule.from(Schedule.Kind.TIMES_PER_WEEK, 0, 42) as Schedule.TimesPerWeek
        assertEquals(7, back.times)
    }
}
