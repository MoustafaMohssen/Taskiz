package com.moustafa.taskiz.ui

import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The words the month grid needs: its title and the single letters over the
 * columns.
 *
 * The year is written by hand so it stays in Latin digits, the way the rest of
 * the app writes numbers; the month name comes from the Arabic locale data.
 */
object MonthText {

    private val monthName: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("ar"))

    fun title(month: YearMonth): String = "${month.format(monthName)} ${month.year}"

    /**
     * One letter per weekday, in the order the grid draws them, starting on
     * Monday. Arabic weekday initials: ن ث ر خ ج س ح.
     */
    fun weekdayLetters(): List<String> = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY,
    ).map { letterOf(it) }

    fun letterOf(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "ن"
        DayOfWeek.TUESDAY -> "ث"
        DayOfWeek.WEDNESDAY -> "ر"
        DayOfWeek.THURSDAY -> "خ"
        DayOfWeek.FRIDAY -> "ج"
        DayOfWeek.SATURDAY -> "س"
        DayOfWeek.SUNDAY -> "ح"
    }
}
