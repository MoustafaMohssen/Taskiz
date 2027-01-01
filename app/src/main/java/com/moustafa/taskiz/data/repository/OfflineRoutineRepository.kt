package com.moustafa.taskiz.data.repository

import androidx.room.withTransaction
import com.moustafa.taskiz.data.backup.BackupSnapshot
import com.moustafa.taskiz.data.local.DayEntryDao
import com.moustafa.taskiz.data.local.DayEntryEntity
import com.moustafa.taskiz.data.local.SettingsDao
import com.moustafa.taskiz.data.local.SettingsEntity
import com.moustafa.taskiz.data.local.TaskCheckDao
import com.moustafa.taskiz.data.local.TaskCheckEntity
import com.moustafa.taskiz.data.local.TaskDao
import com.moustafa.taskiz.data.local.TaskizDatabase
import com.moustafa.taskiz.domain.Defaults
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Room-backed implementation. Everything the app shows comes from the local
 * database, so the app works with no network at all.
 */
class OfflineRoutineRepository(
    private val database: TaskizDatabase,
    private val taskDao: TaskDao,
    private val taskCheckDao: TaskCheckDao,
    private val dayEntryDao: DayEntryDao,
    private val settingsDao: SettingsDao,
) : RoutineRepository {

    override fun observeTasks(): Flow<List<Task>> =
        taskDao.observeActive().map { rows -> rows.map { it.toDomain() } }

    override fun observeEntries(): Flow<List<DayEntry>> =
        combine(dayEntryDao.observeAll(), taskCheckDao.observeAll()) { days, checks ->
            buildEntries(days, checks)
        }

    override fun observeSettings(): Flow<AppSettings> =
        settingsDao.observe().map { row ->
            AppSettings(
                stepTarget = row?.stepTarget ?: Defaults.STEP_TARGET,
                onboarded = row?.onboarded ?: false,
            )
        }

    override suspend fun saveTask(task: Task): Long {
        if (task.id == Task.NEW) {
            val position = task.position.takeIf { it > 0 } ?: nextPosition()
            return taskDao.insert(task.copy(position = position, createdAt = System.currentTimeMillis()).toEntity())
        }
        taskDao.update(task.toEntity())
        return task.id
    }

    override suspend fun deleteTask(taskId: Long) {
        taskDao.setDeletedAt(taskId, System.currentTimeMillis())
    }

    override suspend fun restoreTask(taskId: Long) {
        taskDao.setDeletedAt(taskId, null)
        taskDao.setPosition(taskId, nextPosition())
    }

    /**
     * Writes positions 0..n-1 in one transaction. Half a reorder applied is a
     * list with two tasks claiming the same slot, which sorts unpredictably.
     */
    override suspend fun setOrder(taskIds: List<Long>) {
        if (taskIds.isEmpty()) return
        database.withTransaction {
            taskIds.forEachIndexed { index, id -> taskDao.setPosition(id, index) }
        }
    }

    override suspend fun setDone(date: LocalDate, taskId: Long, done: Boolean) {
        if (done) {
            taskCheckDao.upsert(TaskCheckEntity(taskId = taskId, date = date, doneAt = System.currentTimeMillis()))
        } else {
            taskCheckDao.delete(taskId, date)
        }
    }

    override suspend fun setSteps(date: LocalDate, steps: Int) {
        updateDay(date) { it.copy(steps = steps.coerceAtLeast(0)) }
    }

    override suspend fun setNote(date: LocalDate, note: String) {
        updateDay(date) { it.copy(note = note) }
    }

    override suspend fun setSkipped(date: LocalDate, skipped: Boolean) {
        updateDay(date) { it.copy(skipped = skipped) }
    }

    override suspend fun setStepTarget(target: Int) {
        val current = settingsDao.get()
        settingsDao.upsert(
            (current ?: SettingsEntity()).copy(stepTarget = target.coerceAtLeast(0)),
        )
    }

    override suspend fun addTasks(tasks: List<Task>) {
        var position = nextPosition()
        taskDao.insertAll(
            tasks.map { task ->
                task.copy(position = position++, createdAt = System.currentTimeMillis()).toEntity()
            },
        )
    }

    override suspend fun finishOnboarding() {
        val current = settingsDao.get()
        settingsDao.upsert((current ?: SettingsEntity()).copy(onboarded = true))
    }

    private suspend fun updateDay(date: LocalDate, transform: (DayEntryEntity) -> DayEntryEntity) {
        val current = dayEntryDao.get(date) ?: DayEntryEntity(date = date)
        dayEntryDao.upsert(transform(current))
    }

    override suspend fun loadTasks(): List<Task> = taskDao.all().map { it.toDomain() }

    override suspend fun loadEntries(): List<DayEntry> =
        buildEntries(dayEntryDao.all(), taskCheckDao.all())

    override suspend fun backupSnapshot(): BackupSnapshot = BackupSnapshot(
        tasks = taskDao.all(),
        checks = taskCheckDao.all(),
        days = dayEntryDao.all(),
        settings = settingsDao.get() ?: SettingsEntity(),
        exportedAt = System.currentTimeMillis(),
    )

    /**
     * An import replaces the data instead of merging it, so it runs in one
     * transaction: a file that fails half-way leaves the old data untouched
     * rather than a mix of the two.
     */
    override suspend fun restore(snapshot: BackupSnapshot) {
        database.withTransaction {
            taskCheckDao.clear()
            dayEntryDao.clear()
            taskDao.clear()
            taskDao.insertAllReplacing(snapshot.tasks)
            taskCheckDao.insertAll(snapshot.checks)
            dayEntryDao.insertAll(snapshot.days)
            settingsDao.upsert(snapshot.settings)
        }
    }

    private suspend fun nextPosition(): Int =
        (taskDao.active().maxOfOrNull { it.position } ?: -1) + 1
}
