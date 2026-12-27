package com.moustafa.routinetracker.ui.today

import com.moustafa.routinetracker.domain.model.Habit

/** What the today screen can ask the ViewModel to do. */
sealed interface TodayEvent {
    data class ToggleHabit(val habit: Habit) : TodayEvent
    data class SetSteps(val steps: Int) : TodayEvent
    data class SetNote(val note: String) : TodayEvent
    data class SetStepTarget(val target: Int) : TodayEvent
}
