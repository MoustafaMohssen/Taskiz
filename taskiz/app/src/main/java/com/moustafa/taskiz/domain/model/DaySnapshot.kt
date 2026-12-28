package com.moustafa.taskiz.domain.model

import java.time.LocalDate

/**
 * A finished day, already resolved against the schedules, so the streak and the
 * consistency number never have to know about tasks at all.
 */
data class DaySnapshot(
    val date: LocalDate,
    val doneCount: Int,
    val dueCount: Int,
    val isSkipped: Boolean,
) {
    val percent: Int
        get() = if (dueCount <= 0) 0 else Math.round(doneCount.toDouble() / dueCount * 100).toInt()

    val isComplete: Boolean
        get() = dueCount > 0 && doneCount >= dueCount

    val hasProgress: Boolean
        get() = doneCount > 0 || isSkipped
}
