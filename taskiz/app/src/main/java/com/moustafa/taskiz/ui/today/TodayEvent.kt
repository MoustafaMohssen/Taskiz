package com.moustafa.taskiz.ui.today

import com.moustafa.taskiz.domain.model.Task

/** What the today screen can ask the ViewModel to do. */
sealed interface TodayEvent {
    data class ToggleTask(val taskId: Long) : TodayEvent
    data class SetSteps(val steps: Int) : TodayEvent
    data class SetNote(val note: String) : TodayEvent
    data class SetStepTarget(val target: Int) : TodayEvent
    data class SetSkipped(val skipped: Boolean) : TodayEvent
    data class SaveTask(val task: Task) : TodayEvent
    data class DeleteTask(val task: Long) : TodayEvent
    data class UndoDelete(val task: Long) : TodayEvent
    data class Reorder(val orderedIds: List<Long>) : TodayEvent
    data class QuickAdd(val task: Task) : TodayEvent
}
