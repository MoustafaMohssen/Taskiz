package com.moustafa.taskiz.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moustafa.taskiz.data.repository.AppSettings
import com.moustafa.taskiz.data.repository.RoutineRepository
import com.moustafa.taskiz.domain.DateProvider
import com.moustafa.taskiz.domain.Reorder
import com.moustafa.taskiz.domain.RoutineCalculator
import com.moustafa.taskiz.domain.SystemDateProvider
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Task
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

/**
 * Drives the today screen: the tasks due today, their ticks, the steps and the
 * note that belong to the day, the streak that follows from the days before it,
 * and the consistency number next to it.
 *
 * Everything the screen shows is derived from the database flows, so a change
 * made anywhere (the editor sheet, a delete, a reorder) lands on the screen
 * without the screen knowing where it came from.
 */
class TodayViewModel(
    private val repository: RoutineRepository,
    dateProvider: DateProvider = SystemDateProvider(),
    hourProvider: () -> Int = { LocalTime.now().hour },
) : ViewModel() {

    private val today = dateProvider.today()

    private val _uiState = MutableStateFlow(
        TodayUiState(
            date = today,
            greeting = RoutineCalculator.greetingFor(hourProvider()),
        ),
    )
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeTasks(),
                repository.observeEntries(),
                repository.observeSettings(),
            ) { tasks, entries, settings -> Triple(tasks, entries, settings) }
                .collect { (tasks, entries, settings) -> render(tasks, entries, settings) }
        }
    }

    private fun render(tasks: List<Task>, entries: List<DayEntry>, settings: AppSettings) {
        val byDate = entries.associateBy { it.date }
        val entry = byDate[today]
        val snapshots = RoutineCalculator.snapshots(tasks, entries, today)
        _uiState.update { state ->
            state.copy(
                tasks = tasks,
                dueTasks = RoutineCalculator.dueTasks(tasks, entry, today, byDate),
                entry = entry,
                stepTarget = settings.stepTarget,
                streak = RoutineCalculator.streak(snapshots, today),
                consistency = RoutineCalculator.consistency(snapshots, today),
                isLoading = false,
            )
        }
    }

    fun onEvent(event: TodayEvent) {
        when (event) {
            is TodayEvent.ToggleTask -> viewModelScope.launch {
                val done = _uiState.value.isDone(event.taskId)
                repository.setDone(today, event.taskId, !done)
            }

            is TodayEvent.SetSteps -> viewModelScope.launch {
                repository.setSteps(today, event.steps.coerceAtLeast(0))
            }

            is TodayEvent.SetNote -> viewModelScope.launch {
                repository.setNote(today, event.note)
            }

            is TodayEvent.SetStepTarget -> viewModelScope.launch {
                repository.setStepTarget(event.target.coerceAtLeast(0))
            }

            is TodayEvent.SetSkipped -> viewModelScope.launch {
                repository.setSkipped(today, event.skipped)
            }

            is TodayEvent.SaveTask -> viewModelScope.launch {
                repository.saveTask(event.task)
            }

            is TodayEvent.DeleteTask -> viewModelScope.launch {
                repository.deleteTask(event.task)
            }

            is TodayEvent.UndoDelete -> viewModelScope.launch {
                repository.restoreTask(event.task)
            }

            is TodayEvent.Reorder -> viewModelScope.launch {
                // The list on screen holds only the tasks due today, but the
                // stored order is one column over every task. The moved tasks go
                // back into the slots they already had, so a task that is not
                // due today keeps its place instead of colliding with a visible
                // one and jumping the next time it is due.
                val current = _uiState.value
                repository.setOrder(
                    Reorder.merge(
                        allIds = current.tasks.map { it.id },
                        movedIds = current.dueTasks.map { it.id },
                        newOrder = event.orderedIds,
                    ),
                )
            }

            is TodayEvent.QuickAdd -> viewModelScope.launch {
                repository.addTasks(listOf(event.task))
            }
        }
    }
}
