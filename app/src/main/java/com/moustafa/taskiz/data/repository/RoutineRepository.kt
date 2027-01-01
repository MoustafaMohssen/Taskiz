package com.moustafa.taskiz.data.repository

import com.moustafa.taskiz.data.backup.BackupSnapshot
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Task
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * The app's single source of truth. The UI layer only ever talks to this
 * interface, which keeps the ViewModels testable with a fake.
 */
interface RoutineRepository {

    fun observeTasks(): Flow<List<Task>>

    fun observeEntries(): Flow<List<DayEntry>>

    fun observeSettings(): Flow<AppSettings>

    suspend fun saveTask(task: Task): Long

    suspend fun deleteTask(taskId: Long)

    suspend fun restoreTask(taskId: Long)

    suspend fun setOrder(taskIds: List<Long>)

    suspend fun setDone(date: LocalDate, taskId: Long, done: Boolean)

    suspend fun setSteps(date: LocalDate, steps: Int)

    suspend fun setNote(date: LocalDate, note: String)

    suspend fun setSkipped(date: LocalDate, skipped: Boolean)

    suspend fun setStepTarget(target: Int)

    suspend fun addTasks(tasks: List<Task>)

    suspend fun finishOnboarding()

    /** Every task, including the deleted ones a day still refers to. */
    suspend fun loadTasks(): List<Task>

    /** Every recorded day, oldest or newest first; the caller sorts. */
    suspend fun loadEntries(): List<DayEntry>

    /** The whole database as one object, for the backup file. */
    suspend fun backupSnapshot(): BackupSnapshot

    /** Replaces everything with [snapshot], in one transaction. */
    suspend fun restore(snapshot: BackupSnapshot)
}

/** The settings the app reads as one object. */
data class AppSettings(
    val stepTarget: Int = 8000,
    val onboarded: Boolean = false,
)
