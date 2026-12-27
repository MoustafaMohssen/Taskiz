package com.moustafa.routinetracker.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moustafa.routinetracker.data.repository.RoutineRepository
import com.moustafa.routinetracker.domain.DateProvider
import com.moustafa.routinetracker.domain.RoutineCalculator
import com.moustafa.routinetracker.domain.SystemDateProvider
import com.moustafa.routinetracker.domain.model.DayEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives the today screen: one day, its seven habits, its steps, its note, and
 * the streak that follows from the days before it.
 */
class TodayViewModel(
    private val repository: RoutineRepository,
    dateProvider: DateProvider = SystemDateProvider(),
) : ViewModel() {

    private val today = dateProvider.today()

    private val _uiState = MutableStateFlow(TodayUiState(date = today))
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeDay(today),
                repository.observeAllDays(),
                repository.observeStepTarget(),
            ) { entry, allDays, target -> Triple(entry, allDays, target) }
                .collect { (entry, allDays, target) ->
                    _uiState.update { state ->
                        state.copy(
                            entry = entry,
                            stepTarget = target,
                            streak = RoutineCalculator.streak(allDays, today),
                            isLoading = false,
                        )
                    }
                }
        }
    }

    fun onEvent(event: TodayEvent) {
        when (event) {
            is TodayEvent.ToggleHabit -> updateEntry { it.withHabit(event.habit, !it.isDone(event.habit)) }
            is TodayEvent.SetSteps -> updateEntry { it.copy(steps = event.steps.coerceAtLeast(0)) }
            is TodayEvent.SetNote -> updateEntry { it.copy(note = event.note) }
            is TodayEvent.SetStepTarget -> viewModelScope.launch {
                repository.setStepTarget(event.target.coerceAtLeast(0))
            }
        }
    }

    /**
     * Applies the change to the screen straight away and writes it in the
     * background, so tapping a habit never waits for the disk.
     */
    private fun updateEntry(transform: (DayEntry) -> DayEntry) {
        val current = _uiState.value.entry ?: DayEntry(date = today)
        val updated = transform(current)
        _uiState.update { it.copy(entry = updated) }
        viewModelScope.launch { repository.save(updated) }
    }
}
