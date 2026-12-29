package com.moustafa.taskiz.data.local

import androidx.room.Entity
import java.time.LocalDate

/** One tick: a task was done on a date. The row existing is the fact. */
@Entity(tableName = "task_checks", primaryKeys = ["taskId", "date"])
data class TaskCheckEntity(
    val taskId: Long,
    val date: LocalDate,
    val doneAt: Long = 0L,
)
