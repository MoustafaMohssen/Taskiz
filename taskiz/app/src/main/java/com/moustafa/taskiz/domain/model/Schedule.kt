package com.moustafa.taskiz.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * When a task is expected. Stored as three columns (kind, weekday mask, weekly
 * target) so the schema does not have to change when reminders arrive in phase
 * two and ask the same question: is this task due on that day.
 */
sealed interface Schedule {

    /** Every day, the common case. */
    data object Daily : Schedule

    /** Only on the chosen weekdays. An empty set is treated as every day. */
    data class Weekdays(val days: Set<DayOfWeek>) : Schedule

    /** Flexible: due until it has been done [times] times in the current week. */
    data class TimesPerWeek(val times: Int) : Schedule

    val kind: Kind
        get() = when (this) {
            Daily -> Kind.DAILY
            is Weekdays -> Kind.WEEKDAYS
            is TimesPerWeek -> Kind.TIMES_PER_WEEK
        }

    /** Bit 0 is Monday, bit 6 is Sunday. Stored in one integer. */
    fun weekdayMask(): Int =
        if (this is Weekdays) days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) } else 0

    /**
     * Whether the task should appear on [date], given how many times it has
     * already been done in that week. A flexible task stays due until its weekly
     * target is met, and a day it is already done on is always due, so ticking it
     * never makes the card disappear from under the finger.
     */
    fun isDueOn(date: LocalDate, doneInWeek: Int): Boolean = when (this) {
        Daily -> true
        is Weekdays -> days.isEmpty() || date.dayOfWeek in days
        is TimesPerWeek -> doneInWeek < times.coerceIn(1, 7)
    }

    enum class Kind { DAILY, WEEKDAYS, TIMES_PER_WEEK }

    companion object {
        fun from(kind: Kind, weekdayMask: Int, timesPerWeek: Int): Schedule = when (kind) {
            Kind.DAILY -> Daily
            Kind.WEEKDAYS -> Weekdays(
                DayOfWeek.entries.filter { weekdayMask and (1 shl (it.value - 1)) != 0 }.toSet(),
            )
            Kind.TIMES_PER_WEEK -> TimesPerWeek(timesPerWeek.coerceIn(1, 7))
        }
    }
}
