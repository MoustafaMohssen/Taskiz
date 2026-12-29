package com.moustafa.taskiz.domain

import com.moustafa.taskiz.domain.model.DaySnapshot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * How one day of the month grid reads.
 *
 * [FUTURE] is a day that has not happened yet, so it stays blank instead of
 * looking like a failure. [EMPTY] is a past day with nothing recorded on it.
 */
enum class MonthDayState { BLANK, EMPTY, PARTIAL, COMPLETE, SKIPPED, FUTURE }

/**
 * One cell of the grid. [date] is null on the padding cells before the first of
 * the month and after its last day, which keep the columns aligned.
 */
data class MonthCell(
    val date: LocalDate?,
    val dayOfMonth: Int,
    val state: MonthDayState,
    val isToday: Boolean = false,
)

/** The three figures under the grid, in the study's order. */
data class MonthSummary(
    val bestStreak: Int = 0,
    val completedDays: Int = 0,
    val periodCompleted: Int = 0,
    val periodConsidered: Int = 0,
)

data class MonthGrid(
    val month: YearMonth,
    val cells: List<MonthCell> = emptyList(),
    val summary: MonthSummary = MonthSummary(),
) {
    /** Cells grouped into weeks of seven, which is what the grid draws. */
    val weeks: List<List<MonthCell>> get() = cells.chunked(MonthCalendar.DAYS_IN_WEEK)
}

/**
 * The month grid, as pure mapping from the snapshots the app already computes.
 *
 * Two rules that keep it readable: a day after today is blank whatever the data
 * says, and a skipped day is drawn as its own state rather than as a zero, so a
 * day off never looks like a missed day.
 */
object MonthCalendar {

    const val DAYS_IN_WEEK = 7

    /** The week starts on Monday, the same week the streak and the chart use. */
    val WEEK_START: DayOfWeek = DayOfWeek.MONDAY

    fun grid(
        month: YearMonth,
        today: LocalDate,
        snapshots: Map<LocalDate, DaySnapshot>,
    ): MonthGrid {
        val first = month.atDay(1)
        val leading = (first.dayOfWeek.value - WEEK_START.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
        val cells = mutableListOf<MonthCell>()

        repeat(leading) {
            cells += MonthCell(date = null, dayOfMonth = 0, state = MonthDayState.BLANK)
        }
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            cells += MonthCell(
                date = date,
                dayOfMonth = day,
                state = stateOf(date, today, snapshots[date]),
                isToday = date == today,
            )
        }
        // Pad the last week so every row is a full seven.
        while (cells.size % DAYS_IN_WEEK != 0) {
            cells += MonthCell(date = null, dayOfMonth = 0, state = MonthDayState.BLANK)
        }

        return MonthGrid(
            month = month,
            cells = cells,
            summary = summary(month, today, snapshots),
        )
    }

    fun stateOf(date: LocalDate, today: LocalDate, snapshot: DaySnapshot?): MonthDayState = when {
        date.isAfter(today) -> MonthDayState.FUTURE
        snapshot == null -> MonthDayState.EMPTY
        snapshot.isSkipped -> MonthDayState.SKIPPED
        snapshot.isComplete -> MonthDayState.COMPLETE
        snapshot.doneCount > 0 -> MonthDayState.PARTIAL
        else -> MonthDayState.EMPTY
    }

    /**
     * Best streak is the longest run of complete days anywhere in the history
     * the app holds, with skipped days passing through: the same rule the
     * current streak uses, so the two numbers agree.
     */
    fun bestStreak(snapshots: Collection<DaySnapshot>): Int {
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in snapshots.sortedBy { it.date }) {
            // A missing day in between is a real gap: the run ends there.
            if (previous != null && day.date != previous.plusDays(1)) run = 0
            when {
                day.isSkipped -> Unit
                day.isComplete -> {
                    run++
                    if (run > best) best = run
                }
                else -> run = 0
            }
            previous = day.date
        }
        return best
    }

    private fun summary(
        month: YearMonth,
        today: LocalDate,
        snapshots: Map<LocalDate, DaySnapshot>,
    ): MonthSummary {
        val days = snapshots.values
            .filter { YearMonth.from(it.date) == month && !it.date.isAfter(today) }
        return MonthSummary(
            bestStreak = bestStreak(snapshots.values),
            completedDays = days.count { it.isComplete },
            periodCompleted = days.count { it.isComplete },
            periodConsidered = days.count { !it.isSkipped },
        )
    }
}
