package com.moustafa.routinetracker.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moustafa.routinetracker.data.repository.RoutineRepository
import com.moustafa.routinetracker.domain.RoutineCalculator
import com.moustafa.routinetracker.domain.model.DayEntry
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HistoryDay(
    val entry: DayEntry,
    val percent: Int,
)

data class HistoryUiState(
    val days: List<HistoryDay> = emptyList(),
    val isLoading: Boolean = true,
)

class HistoryViewModel(
    repository: RoutineRepository,
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = repository.observeAllDays()
        .map { days ->
            HistoryUiState(
                days = days
                    .sortedByDescending { it.date }
                    .map { HistoryDay(entry = it, percent = RoutineCalculator.progressPercent(it)) },
                isLoading = false,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState(),
        )
}
