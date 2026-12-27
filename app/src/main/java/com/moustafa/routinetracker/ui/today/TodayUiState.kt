package com.moustafa.routinetracker.ui.today

import com.moustafa.routinetracker.domain.Defaults
import com.moustafa.routinetracker.domain.RoutineCalculator
import com.moustafa.routinetracker.domain.model.DayEntry
import com.moustafa.routinetracker.domain.model.Habit
import java.time.LocalDate

/**
 * Everything the today screen draws, in one immutable object. The screen never
 * reads the database or the clock itself.
 */
data class TodayUiState(
    val date: LocalDate,
    val entry: DayEntry? = null,
    val stepTarget: Int = Defaults.STEP_TARGET,
    val streak: Int = 0,
    val isLoading: Boolean = true,
) {
    val completedCount: Int get() = entry?.completedCount ?: 0
    val progressPercent: Int get() = RoutineCalculator.progressPercent(entry)
    val isComplete: Boolean get() = RoutineCalculator.isComplete(entry)
    val steps: Int get() = entry?.steps ?: 0
    val note: String get() = entry?.note.orEmpty()
    val targetReached: Boolean get() = steps >= stepTarget && stepTarget > 0

    fun isDone(habit: Habit): Boolean = entry?.isDone(habit) == true
}
