package com.moustafa.taskiz.ui

import java.time.LocalTime

/**
 * How a reminder time reads on the card and in the editor.
 *
 * Written by hand instead of through a formatter because the Arabic locale
 * would switch the digits to ٠١٢ and the study is explicit that numbers stay
 * Latin. The marker after the time is Arabic, which is how the time is read
 * aloud anyway.
 */
object ReminderText {

    fun time(time: LocalTime): String {
        val hour = time.hour
        val hour12 = when (val h = hour % 12) {
            0 -> 12
            else -> h
        }
        val minute = time.minute.toString().padStart(2, '0')
        val marker = if (hour < 12) "ص" else "م"
        return "$hour12:$minute $marker"
    }
}
