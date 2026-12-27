package com.moustafa.routinetracker.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.moustafa.routinetracker.RoutineTrackerApp
import com.moustafa.routinetracker.ui.history.HistoryViewModel
import com.moustafa.routinetracker.ui.today.TodayViewModel

/**
 * Hand-rolled factories. Small enough to be obvious, and the first thing to
 * delete when Hilt arrives.
 */
object AppViewModelProvider {

    val Factory = viewModelFactory {
        initializer {
            TodayViewModel(repository = routineTrackerApp().repository)
        }
        initializer {
            HistoryViewModel(repository = routineTrackerApp().repository)
        }
    }
}

private fun CreationExtras.routineTrackerApp(): RoutineTrackerApp =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as RoutineTrackerApp)
