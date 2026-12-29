package com.moustafa.taskiz.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.moustafa.taskiz.TaskizApp
import com.moustafa.taskiz.ui.history.HistoryViewModel
import com.moustafa.taskiz.ui.onboarding.StarterViewModel
import com.moustafa.taskiz.ui.today.TodayViewModel

/**
 * Hand-rolled factories. Small enough to be obvious, and the first thing to
 * delete when a dependency injection framework arrives.
 */
object AppViewModelProvider {

    val Factory = viewModelFactory {
        initializer {
            TodayViewModel(repository = taskizApp().repository)
        }
        initializer {
            HistoryViewModel(repository = taskizApp().repository)
        }
        initializer {
            StarterViewModel(repository = taskizApp().repository)
        }
    }
}

private fun CreationExtras.taskizApp(): TaskizApp =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TaskizApp)
