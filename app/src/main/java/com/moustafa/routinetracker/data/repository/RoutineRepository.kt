package com.moustafa.routinetracker.data.repository

import com.moustafa.routinetracker.domain.model.DayEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * The app's single source of truth for the routine. The UI layer only ever talks
 * to this interface, which keeps the ViewModels testable with a fake.
 */
interface RoutineRepository {

    fun observeDay(date: LocalDate): Flow<DayEntry?>

    fun observeAllDays(): Flow<List<DayEntry>>

    fun observeStepTarget(): Flow<Int>

    suspend fun save(entry: DayEntry)

    suspend fun setStepTarget(target: Int)
}
