package com.moustafa.taskiz.domain.model

import java.time.LocalDate

/**
 * One day. [doneTaskIds] holds the ids of the tasks ticked that day, and
 * [skipped] marks a day the user chose to sit out: it freezes the streak instead
 * of breaking it, and it is not counted as a failure anywhere.
 */
data class DayEntry(
    val date: LocalDate,
    val doneTaskIds: Set<Long> = emptySet(),
    val steps: Int = 0,
    val note: String = "",
    val skipped: Boolean = false,
) {
    fun isDone(taskId: Long): Boolean = taskId in doneTaskIds

    fun withTask(taskId: Long, done: Boolean): DayEntry = copy(
        doneTaskIds = if (done) doneTaskIds + taskId else doneTaskIds - taskId,
    )

    /** True when nothing at all was recorded for the day. */
    val isEmpty: Boolean
        get() = doneTaskIds.isEmpty() && steps == 0 && note.isBlank() && !skipped
}
