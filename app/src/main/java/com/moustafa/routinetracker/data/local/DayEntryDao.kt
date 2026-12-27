package com.moustafa.routinetracker.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DayEntryDao {

    @Query("SELECT * FROM day_entries WHERE date = :date LIMIT 1")
    fun observeDay(date: LocalDate): Flow<DayEntryEntity?>

    @Query("SELECT * FROM day_entries ORDER BY date DESC")
    fun observeAll(): Flow<List<DayEntryEntity>>

    @Upsert
    suspend fun upsert(entry: DayEntryEntity)

    @Query("DELETE FROM day_entries WHERE date = :date")
    suspend fun delete(date: LocalDate)
}
