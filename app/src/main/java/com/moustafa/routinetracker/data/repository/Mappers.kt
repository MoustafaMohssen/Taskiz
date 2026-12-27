package com.moustafa.routinetracker.data.repository

import com.moustafa.routinetracker.data.local.DayEntryEntity
import com.moustafa.routinetracker.domain.model.DayEntry
import com.moustafa.routinetracker.domain.model.Habit

fun DayEntryEntity.toDomain(): DayEntry = DayEntry(
    date = date,
    done = buildSet {
        if (exercise) add(Habit.EXERCISE)
        if (project) add(Habit.PROJECT)
        if (study) add(Habit.STUDY)
        if (jobApplications) add(Habit.JOB_APPLICATIONS)
        if (noUnhealthyFood) add(Habit.NO_UNHEALTHY_FOOD)
        if (sugarInWindow) add(Habit.SUGAR_IN_WINDOW)
        if (fajrWake) add(Habit.FAJR_WAKE)
    },
    steps = steps,
    note = note,
)

fun DayEntry.toEntity(): DayEntryEntity = DayEntryEntity(
    date = date,
    exercise = isDone(Habit.EXERCISE),
    project = isDone(Habit.PROJECT),
    study = isDone(Habit.STUDY),
    jobApplications = isDone(Habit.JOB_APPLICATIONS),
    noUnhealthyFood = isDone(Habit.NO_UNHEALTHY_FOOD),
    sugarInWindow = isDone(Habit.SUGAR_IN_WINDOW),
    fajrWake = isDone(Habit.FAJR_WAKE),
    steps = steps,
    note = note,
)
