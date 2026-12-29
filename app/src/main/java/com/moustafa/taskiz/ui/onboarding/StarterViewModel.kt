package com.moustafa.taskiz.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moustafa.taskiz.data.repository.RoutineRepository
import com.moustafa.taskiz.domain.StarterTasks
import com.moustafa.taskiz.domain.model.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The first run. The seven habits are suggestions here, not content: each one
 * can be renamed or dropped before it is added, and the user can skip the whole
 * screen and start from an empty list.
 */
class StarterViewModel(
    private val repository: RoutineRepository,
) : ViewModel() {

    val state: StateFlow<StarterUiState> = combine(
        repository.observeTasks(),
        repository.observeSettings(),
    ) { tasks, settings ->
        StarterUiState(
            suggestions = StarterTasks.all,
            onboarded = settings.onboarded,
            isLoading = false,
            hasTasks = tasks.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StarterUiState(),
    )

    fun accept(tasks: List<Task>) {
        viewModelScope.launch {
            if (tasks.isNotEmpty()) repository.addTasks(tasks)
            repository.finishOnboarding()
        }
    }

    fun skip() {
        viewModelScope.launch { repository.finishOnboarding() }
    }
}

data class StarterUiState(
    val suggestions: List<Task> = StarterTasks.all,
    val onboarded: Boolean = false,
    val isLoading: Boolean = true,
    val hasTasks: Boolean = false,
)
