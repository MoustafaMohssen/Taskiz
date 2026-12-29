package com.moustafa.taskiz.data.repository

import com.moustafa.taskiz.data.local.DayEntryEntity
import com.moustafa.taskiz.data.local.TaskCheckEntity
import com.moustafa.taskiz.data.local.TaskEntity
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import java.time.LocalTime

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    name = name,
    iconKey = iconKey,
    colorArgb = colorArgb,
    note = note,
    position = position,
    schedule = Schedule.from(
        kind = runCatching { Schedule.Kind.valueOf(scheduleKind) }.getOrDefault(Schedule.Kind.DAILY),
        weekdayMask = weekdayMask,
        timesPerWeek = timesPerWeek,
    ),
    reminder = reminderMinutes?.let { LocalTime.of((it / 60) % 24, it % 60) },
    createdAt = createdAt,
    deletedAt = deletedAt,
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    colorArgb = colorArgb,
    note = note,
    position = position,
    scheduleKind = schedule.kind.name,
    weekdayMask = schedule.weekdayMask(),
    timesPerWeek = (schedule as? Schedule.TimesPerWeek)?.times ?: 7,
    reminderMinutes = reminder?.let { it.hour * 60 + it.minute },
    createdAt = createdAt,
    deletedAt = deletedAt,
)

fun TaskCheckEntity.toDomain(): Pair<Long, java.time.LocalDate> = taskId to date

/** Folds the day rows and the check rows into one [DayEntry] per date. */
fun buildEntries(
    days: List<DayEntryEntity>,
    checks: List<TaskCheckEntity>,
): List<DayEntry> {
    val checksByDate = checks.groupBy { it.date }
    val dates = days.map { it.date }.toSet() + checksByDate.keys
    return dates.map { date ->
        val row = days.firstOrNull { it.date == date }
        DayEntry(
            date = date,
            doneTaskIds = checksByDate[date].orEmpty().mapTo(mutableSetOf()) { it.taskId },
            steps = row?.steps ?: 0,
            note = row?.note.orEmpty(),
            skipped = row?.skipped ?: false,
        )
    }
}
