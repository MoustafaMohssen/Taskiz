package com.moustafa.taskiz.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moustafa.taskiz.data.repository.RoutineRepository
import com.moustafa.taskiz.domain.DateProvider
import com.moustafa.taskiz.domain.RoutineCalculator
import com.moustafa.taskiz.domain.SystemDateProvider
import com.moustafa.taskiz.domain.model.Consistency
import com.moustafa.taskiz.domain.model.DayBar
import com.moustafa.taskiz.domain.model.DaySnapshot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HistoryDay(
    val date: LocalDate,
    val doneCount: Int,
    val dueCount: Int,
    val percent: Int,
    val isComplete: Boolean,
    val isSkipped: Boolean,
)

data class HistoryUiState(
    val days: List<HistoryDay> = emptyList(),
    val week: List<DayBar> = emptyList(),
    val consistency: Consistency = Consistency(0, RoutineCalculator.CONSISTENCY_WINDOW),
    val isLoading: Boolean = true,
) {
    /** Mean completion across the charted week, rounded to a whole percent. */
    val weekAverage: Int
        get() = if (week.isEmpty()) 0 else week.sumOf { it.percent } / week.size
}

class HistoryViewModel(
    repository: RoutineRepository,
    private val dateProvider: DateProvider = SystemDateProvider(),
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeTasks(),
        repository.observeEntries(),
    ) { tasks, entries ->
        val today = dateProvider.today()
        val snapshots = RoutineCalculator.snapshots(tasks, entries, today)
        HistoryUiState(
            days = snapshots
                .asReversed()
                .filter { it.hasProgress }
                .take(MAX_ROWS)
                .map { it.toHistoryDay() },
            week = RoutineCalculator.weekBars(snapshots, today),
            consistency = RoutineCalculator.consistency(snapshots, today),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    private fun DaySnapshot.toHistoryDay(): HistoryDay = HistoryDay(
        date = date,
        doneCount = doneCount,
        dueCount = dueCount,
        percent = percent,
        isComplete = isComplete,
        isSkipped = isSkipped,
    )

    private companion object {
        const val MAX_ROWS = 120
    }
}
