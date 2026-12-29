package com.moustafa.taskiz.ui.today

import com.moustafa.taskiz.domain.Defaults
import com.moustafa.taskiz.domain.RoutineCalculator
import com.moustafa.taskiz.domain.model.Consistency
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Greeting
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import com.moustafa.taskiz.ui.ReminderText
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Everything the today screen draws, in one immutable object. The screen never
 * reads the database or the clock itself.
 */
data class TodayUiState(
    val date: LocalDate,
    val tasks: List<Task> = emptyList(),
    val dueTasks: List<Task> = emptyList(),
    val entry: DayEntry? = null,
    val stepTarget: Int = Defaults.STEP_TARGET,
    val streak: Int = 0,
    val consistency: Consistency = Consistency(0, RoutineCalculator.CONSISTENCY_WINDOW),
    val greeting: Greeting = Greeting.MORNING,
    val isLoading: Boolean = true,
) {
    val completedCount: Int
        get() = dueTasks.count { entry?.isDone(it.id) == true }

    val dueCount: Int
        get() = dueTasks.size

    val progressPercent: Int
        get() = if (dueCount == 0) 0 else Math.round(completedCount.toDouble() / dueCount * 100).toInt()

    val isComplete: Boolean
        get() = dueCount > 0 && completedCount >= dueCount

    val isSkipped: Boolean get() = entry?.skipped == true

    val steps: Int get() = entry?.steps ?: 0
    val note: String get() = entry?.note.orEmpty()
    val targetReached: Boolean get() = steps >= stepTarget && stepTarget > 0
    val stepsFraction: Float get() = RoutineCalculator.stepsFraction(steps, stepTarget)

    /** True when the user has no tasks at all: the empty state, not an empty day. */
    val hasNoTasks: Boolean get() = !isLoading && tasks.isEmpty()

    /** Tasks exist but none of them is scheduled for today. */
    val nothingDueToday: Boolean get() = !isLoading && tasks.isNotEmpty() && dueTasks.isEmpty()

    fun isDone(taskId: Long): Boolean = entry?.isDone(taskId) == true

    /**
     * The one meta line under a task name: the reminder time when there is one,
     * then the note if the task has one, else its schedule.
     */
    fun metaFor(task: Task): String {
        val parts = ArrayList<String>(2)
        task.reminder?.let { parts += ReminderText.time(it) }
        parts += if (task.note.isNotBlank()) task.note else scheduleLabel(task.schedule, date)
        return parts.joinToString(" · ")
    }
}

internal fun scheduleLabel(schedule: Schedule, today: LocalDate): String = when (schedule) {
    Schedule.Daily -> "كل يوم"
    is Schedule.TimesPerWeek -> "${schedule.times} مرات في الأسبوع"
    is Schedule.Weekdays -> if (schedule.days.size == 7 || schedule.days.isEmpty()) {
        "كل يوم"
    } else {
        val names = schedule.days.sortedBy { it.value }
            .map { it.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ar")) }
        names.joinToString("، ")
    }
}
