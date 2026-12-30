package com.moustafa.taskiz.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TaskCheckDao {

    @Query("SELECT * FROM task_checks")
    fun observeAll(): Flow<List<TaskCheckEntity>>

    @Upsert
    suspend fun upsert(check: TaskCheckEntity)

    @Query("DELETE FROM task_checks WHERE taskId = :taskId AND date = :date")
    suspend fun delete(taskId: Long, date: LocalDate)

    @Query("DELETE FROM task_checks WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: Long)

    @Query("SELECT * FROM task_checks")
    suspend fun all(): List<TaskCheckEntity>

    @Query("DELETE FROM task_checks")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checks: List<TaskCheckEntity>)
}
