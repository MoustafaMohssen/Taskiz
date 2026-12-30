package com.moustafa.taskiz.fake

import com.moustafa.taskiz.data.backup.BackupSnapshot
import com.moustafa.taskiz.data.local.DayEntryEntity
import com.moustafa.taskiz.data.local.SettingsEntity
import com.moustafa.taskiz.data.local.TaskCheckEntity
import com.moustafa.taskiz.data.repository.AppSettings
import com.moustafa.taskiz.data.repository.buildEntries
import com.moustafa.taskiz.data.repository.toDomain
import com.moustafa.taskiz.data.repository.toEntity
import com.moustafa.taskiz.data.repository.RoutineRepository
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** In-memory repository so the ViewModels can be tested without Room or Android. */
class FakeRoutineRepository(
    initialTasks: List<Task> = emptyList(),
    initialDays: List<DayEntry> = emptyList(),
    initialSettings: AppSettings = AppSettings(),
) : RoutineRepository {

    val tasks = MutableStateFlow(initialTasks)
    val days = MutableStateFlow(initialDays.associateBy { it.date })
    val settings = MutableStateFlow(initialSettings)

    private var nextId: Long = (initialTasks.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeTasks(): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.deletedAt == null }.sortedBy { task -> task.position } }

    override fun observeEntries(): Flow<List<DayEntry>> = days.map { it.values.toList() }

    override fun observeSettings(): Flow<AppSettings> = settings.map { it }

    override suspend fun saveTask(task: Task): Long {
        val id = if (task.id == Task.NEW) nextId++ else task.id
        val saved = task.copy(id = id, position = if (task.id == Task.NEW) tasks.value.size else task.position)
        tasks.update { list ->
            val index = list.indexOfFirst { it.id == id }
            if (index >= 0) list.toMutableList().apply { set(index, saved) } else list + saved
        }
        return id
    }

    override suspend fun deleteTask(taskId: Long) {
        tasks.update { list -> list.map { if (it.id == taskId) it.copy(deletedAt = 1L) else it } }
    }

    override suspend fun restoreTask(taskId: Long) {
        tasks.update { list -> list.map { if (it.id == taskId) it.copy(deletedAt = null) else it } }
    }

    override suspend fun setOrder(taskIds: List<Long>) {
        tasks.update { list ->
            list.map { task ->
                val index = taskIds.indexOf(task.id)
                if (index >= 0) task.copy(position = index) else task
            }.sortedBy { it.position }
        }
    }

    override suspend fun setDone(date: LocalDate, taskId: Long, done: Boolean) {
        days.update { map ->
            val entry = map[date] ?: DayEntry(date = date)
            map + (date to entry.withTask(taskId, done))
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
        settings.update { it.copy(stepTarget = target.coerceAtLeast(0)) }
    }

    override suspend fun addTasks(newTasks: List<Task>) {
        newTasks.forEach { saveTask(it.copy(id = Task.NEW)) }
    }

    override suspend fun finishOnboarding() {
        settings.update { it.copy(onboarded = true) }
    }

    override suspend fun loadTasks(): List<Task> = tasks.value

    override suspend fun loadEntries(): List<DayEntry> = days.value.values.toList()

    override suspend fun backupSnapshot(): BackupSnapshot = BackupSnapshot(
        tasks = tasks.value.map { it.toEntity() },
        checks = days.value.values.flatMap { entry ->
            entry.doneTaskIds.map { taskId -> TaskCheckEntity(taskId = taskId, date = entry.date) }
        },
        days = days.value.values.map {
            DayEntryEntity(date = it.date, steps = it.steps, note = it.note, skipped = it.skipped)
        },
        settings = SettingsEntity(
            stepTarget = settings.value.stepTarget,
            onboarded = settings.value.onboarded,
        ),
    )

    override suspend fun restore(snapshot: BackupSnapshot) {
        tasks.value = snapshot.tasks.map { it.toDomain() }
        days.value = buildEntries(snapshot.days, snapshot.checks).associateBy { it.date }
        settings.value = AppSettings(
            stepTarget = snapshot.settings.stepTarget,
            onboarded = snapshot.settings.onboarded,
        )
    }

    private suspend fun updateDay(date: LocalDate, transform: (DayEntry) -> DayEntry) {
        days.update { map -> map + (date to transform(map[date] ?: DayEntry(date = date))) }
    }
}
