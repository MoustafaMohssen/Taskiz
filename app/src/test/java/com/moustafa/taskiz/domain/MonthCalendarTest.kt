package com.moustafa.taskiz.domain

import com.moustafa.taskiz.domain.model.DaySnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * The month grid is a mapping, so it is tested as one: where the first of the
 * month lands, how many cells a month needs, and which state each day reads as.
 */
class MonthCalendarTest {

    private val december: YearMonth = YearMonth.of(2026, 12)

    // December 1 2026 is a Tuesday, so a Monday-first grid starts with one blank.
    private val today: LocalDate = LocalDate.of(2026, 12, 28)

    private fun complete(date: LocalDate) = DaySnapshot(date, doneCount = 7, dueCount = 7, isSkipped = false)
    private fun partial(date: LocalDate) = DaySnapshot(date, doneCount = 3, dueCount = 7, isSkipped = false)
    private fun missed(date: LocalDate) = DaySnapshot(date, doneCount = 0, dueCount = 7, isSkipped = false)
    private fun skipped(date: LocalDate) = DaySnapshot(date, doneCount = 0, dueCount = 7, isSkipped = true)

    private fun snapshots(vararg days: DaySnapshot): Map<LocalDate, DaySnapshot> =
        days.associateBy { it.date }

    @Test
    fun `the first of December 2026 lands after one blank cell`() {
        val grid = MonthCalendar.grid(december, today, emptyMap())

        assertEquals(MonthDayState.BLANK, grid.cells.first().state)
        assertNull(grid.cells.first().date)
        assertEquals(1, grid.cells[1].dayOfMonth)
        assertEquals(LocalDate.of(2026, 12, 1), grid.cells[1].date)
    }

    @Test
    fun `a month is padded out to whole weeks`() {
        val grid = MonthCalendar.grid(december, today, emptyMap())

        assertEquals(35, grid.cells.size)
        assertEquals(5, grid.weeks.size)
        assertTrue(grid.cells.all { it.state != MonthDayState.BLANK || it.date == null })
        assertEquals(31, grid.cells.count { it.dayOfMonth > 0 })
    }

    @Test
    fun `every week holds seven cells`() {
        val grid = MonthCalendar.grid(december, today, emptyMap())

        assertTrue(grid.weeks.all { it.size == 7 })
    }

    @Test
    fun `a complete day is complete, a partial day is partial`() {
        val grid = MonthCalendar.grid(
            december,
            today,
            snapshots(complete(december.atDay(1)), partial(december.atDay(2))),
        )

        assertEquals(MonthDayState.COMPLETE, cellAt(grid, 1).state)
        assertEquals(MonthDayState.PARTIAL, cellAt(grid, 2).state)
    }

    @Test
    fun `a day with nothing on it is empty, and a skipped day is skipped`() {
        val grid = MonthCalendar.grid(
            december,
            today,
            snapshots(missed(december.atDay(3)), skipped(december.atDay(4))),
        )

        assertEquals(MonthDayState.EMPTY, cellAt(grid, 3).state)
        assertEquals(MonthDayState.SKIPPED, cellAt(grid, 4).state)
    }

    @Test
    fun `days after today stay blank even when they have data`() {
        val grid = MonthCalendar.grid(
            december,
            today,
            snapshots(complete(december.atDay(30))),
        )

        assertEquals(MonthDayState.FUTURE, cellAt(grid, 30).state)
        assertEquals(MonthDayState.FUTURE, cellAt(grid, 31).state)
    }

    @Test
    fun `today is ringed and keeps its own state`() {
        val grid = MonthCalendar.grid(december, today, snapshots(complete(today)))

        val cell = cellAt(grid, 28)
        assertTrue(cell.isToday)
        assertEquals(MonthDayState.COMPLETE, cell.state)
        assertFalse(cellAt(grid, 27).isToday)
    }

    @Test
    fun `the best streak lets a skipped day pass through`() {
        val days = listOf(
            complete(december.atDay(1)),
            complete(december.atDay(2)),
            complete(december.atDay(3)),
            skipped(december.atDay(4)),
            complete(december.atDay(5)),
            complete(december.atDay(6)),
            missed(december.atDay(7)),
            complete(december.atDay(8)),
        )

        assertEquals(5, MonthCalendar.bestStreak(days))
    }

    @Test
    fun `a missing day ends the run`() {
        val days = listOf(
            complete(december.atDay(1)),
            complete(december.atDay(3)),
        )

        assertEquals(1, MonthCalendar.bestStreak(days))
    }

    @Test
    fun `the summary counts only the days that have happened`() {
        val grid = MonthCalendar.grid(
            december,
            today,
            snapshots(
                complete(december.atDay(1)),
                complete(december.atDay(2)),
                skipped(december.atDay(3)),
                partial(december.atDay(4)),
                complete(december.atDay(30)),
            ),
        )

        assertEquals(2, grid.summary.completedDays)
        assertEquals(2, grid.summary.periodCompleted)
        assertEquals(3, grid.summary.periodConsidered)
        assertEquals(2, grid.summary.bestStreak)
    }

    private fun cellAt(grid: MonthGrid, day: Int) =
        grid.cells.first { it.dayOfMonth == day && it.date != null }
}
