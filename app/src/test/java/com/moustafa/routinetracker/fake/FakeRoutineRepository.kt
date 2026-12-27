package com.moustafa.routinetracker.fake

import com.moustafa.routinetracker.data.repository.RoutineRepository
import com.moustafa.routinetracker.domain.Defaults
import com.moustafa.routinetracker.domain.model.DayEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** In-memory repository so the ViewModel can be tested without Room or Android. */
class FakeRoutineRepository(
    initialDays: List<DayEntry> = emptyList(),
    initialTarget: Int = Defaults.STEP_TARGET,
) : RoutineRepository {

    val days = MutableStateFlow(initialDays.associateBy { it.date })
    val target = MutableStateFlow(initialTarget)

    override fun observeDay(date: LocalDate): Flow<DayEntry?> = days.map { it[date] }

    override fun observeAllDays(): Flow<List<DayEntry>> = days.map { it.values.toList() }

    override fun observeStepTarget(): Flow<Int> = target.map { it }

    override suspend fun save(entry: DayEntry) {
        days.update { it + (entry.date to entry) }
    }

    override suspend fun setStepTarget(target: Int) {
        this.target.value = target
    }
}
