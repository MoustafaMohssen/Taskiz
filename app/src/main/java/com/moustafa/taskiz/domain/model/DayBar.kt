package com.moustafa.taskiz.domain.model

import java.time.LocalDate

/** One column of the weekly chart. A skipped day is drawn as a gap, not a zero. */
data class DayBar(
    val date: LocalDate,
    val percent: Int,
    val isToday: Boolean,
    val isSkipped: Boolean = false,
)
