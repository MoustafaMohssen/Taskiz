package com.moustafa.taskiz.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

/** The reminder time as the card writes it: Latin digits, Arabic marker. */
class ReminderTextTest {

    @Test
    fun `morning reads with the morning marker`() {
        assertEquals("7:05 ص", ReminderText.time(LocalTime.of(7, 5)))
    }

    @Test
    fun `midnight is twelve, not zero`() {
        assertEquals("12:00 ص", ReminderText.time(LocalTime.MIDNIGHT))
    }

    @Test
    fun `noon is twelve with the evening marker`() {
        assertEquals("12:00 م", ReminderText.time(LocalTime.NOON))
    }

    @Test
    fun `the last minute of the day reads as eleven fifty-nine`() {
        assertEquals("11:59 م", ReminderText.time(LocalTime.of(23, 59)))
    }

    @Test
    fun `minutes are always two digits`() {
        assertEquals("9:00 ص", ReminderText.time(LocalTime.of(9, 0)))
    }
}
