package com.moustafa.routinetracker.ui

import androidx.annotation.StringRes
import com.moustafa.routinetracker.R
import com.moustafa.routinetracker.domain.model.Habit

/** Maps a habit to the Arabic label shown in the list. */
@StringRes
fun Habit.labelRes(): Int = when (this) {
    Habit.EXERCISE -> R.string.habit_exercise
    Habit.PROJECT -> R.string.habit_project
    Habit.STUDY -> R.string.habit_study
    Habit.JOB_APPLICATIONS -> R.string.habit_job_applications
    Habit.NO_UNHEALTHY_FOOD -> R.string.habit_healthy_food
    Habit.SUGAR_IN_WINDOW -> R.string.habit_sugar_window
    Habit.FAJR_WAKE -> R.string.habit_fajr_wake
}
