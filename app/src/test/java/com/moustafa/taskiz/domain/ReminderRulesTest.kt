package com.moustafa.taskiz.domain

import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * The reminder rule, tested on the JVM: it fires on a day the task is due, and
 * only while the task is still unchecked.
 */
class ReminderRulesTest {

    private val monday: LocalDate = LocalDate.of(2026, 12, 28)
    private val tuesday: LocalDate = monday.plusDays(1)
    private val morning = LocalTime.of(7, 0)

    private fun task(
        id: Long = 1,
        schedule: Schedule = Schedule.Daily,
        reminder: LocalTime? = morning,
        deletedAt: Long? = null,
    ) = Task(
        id = id,
        name = "التمرين",
        position = 0,
        schedule = schedule,
        reminder = reminder,
        deletedAt = deletedAt,
    )

    private fun entries(vararg entries: DayEntry): Map<LocalDate, DayEntry> =
        entries.associateBy { it.date }

    @Test
    fun `a daily task with a reminder is due today`() {
        assertTrue(ReminderRules.isReminderDue(task(), monday, emptyMap()))
    }

    @Test
    fun `a task with no reminder never notifies`() {
        assertFalse(ReminderRules.isReminderDue(task(reminder = null), monday, emptyMap()))
    }

    @Test
    fun `a task already ticked today does not notify`() {
        val entry = DayEntry(date = monday, doneTaskIds = setOf(1L))
        assertFalse(ReminderRules.isReminderDue(task(), monday, entries(entry)))
    }

    @Test
    fun `a skipped day does not notify`() {
        val entry = DayEntry(date = monday, skipped = true)
        assertFalse(ReminderRules.isReminderDue(task(), monday, entries(entry)))
    }

    @Test
    fun `a deleted task does not notify`() {
        assertFalse(ReminderRules.isReminderDue(task(deletedAt = 1L), monday, emptyMap()))
    }

    @Test
    fun `a Monday-only task does not notify on Tuesday`() {
        val weekdays = Schedule.Weekdays(setOf(DayOfWeek.MONDAY))
        assertFalse(ReminderRules.isReminderDue(task(schedule = weekdays), tuesday, emptyMap()))
        assertTrue(ReminderRules.isReminderDue(task(schedule = weekdays), monday, emptyMap()))
    }

    @Test
    fun `a three-times-a-week task stops notifying once the week is met`() {
        val flexible = task(schedule = Schedule.TimesPerWeek(3))
        val week = entries(
            DayEntry(date = monday, doneTaskIds = setOf(1L)),
            DayEntry(date = monday.minusDays(1), doneTaskIds = setOf(1L)),
            DayEntry(date = monday.minusDays(2), doneTaskIds = setOf(1L)),
        )
        assertFalse(ReminderRules.isReminderDue(flexible, monday, week))
        assertTrue(ReminderRules.isReminderDue(flexible, monday, emptyMap()))
    }

    @Test
    fun `next reminder skips ahead to the next day the task is due`() {
        val weekdays = task(schedule = Schedule.Weekdays(setOf(DayOfWeek.MONDAY)))
        val now = LocalDateTime.of(tuesday, LocalTime.of(9, 0))

        val next = ReminderRules.nextReminder(weekdays, emptyMap(), now)

        assertEquals(LocalDateTime.of(monday.plusDays(7), morning), next)
    }

    @Test
    fun `next reminder rolls to tomorrow when today's time has passed`() {
        val now = LocalDateTime.of(monday, LocalTime.of(9, 0))

        val next = ReminderRules.nextReminder(task(), emptyMap(), now)

        assertEquals(LocalDateTime.of(tuesday, morning), next)
    }

    @Test
    fun `next reminder is today when the time is still ahead`() {
        val now = LocalDateTime.of(monday, LocalTime.of(6, 0))

        val next = ReminderRules.nextReminder(task(), emptyMap(), now)

        assertEquals(LocalDateTime.of(monday, morning), next)
    }

    @Test
    fun `next reminder is null without a reminder time`() {
        assertNull(
            ReminderRules.nextReminder(
                task(reminder = null),
                emptyMap(),
                LocalDateTime.of(monday, LocalTime.NOON),
            ),
        )
    }
}
