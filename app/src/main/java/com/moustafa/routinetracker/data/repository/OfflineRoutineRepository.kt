package com.moustafa.routinetracker.data.repository

import com.moustafa.routinetracker.data.local.DayEntryDao
import com.moustafa.routinetracker.data.local.SettingsDao
import com.moustafa.routinetracker.data.local.SettingsEntity
import com.moustafa.routinetracker.domain.Defaults
import com.moustafa.routinetracker.domain.model.DayEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Room-backed implementation. Everything the app shows comes from the local
 * database, so the app works with no network at all.
 */
class OfflineRoutineRepository(
    private val dayEntryDao: DayEntryDao,
    private val settingsDao: SettingsDao,
) : RoutineRepository {

    override fun observeDay(date: LocalDate): Flow<DayEntry?> =
        dayEntryDao.observeDay(date).map { it?.toDomain() }

    override fun observeAllDays(): Flow<List<DayEntry>> =
        dayEntryDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeStepTarget(): Flow<Int> =
        settingsDao.observe().map { it?.stepTarget ?: Defaults.STEP_TARGET }

    override suspend fun save(entry: DayEntry) {
        dayEntryDao.upsert(entry.toEntity())
    }

    override suspend fun setStepTarget(target: Int) {
        settingsDao.upsert(SettingsEntity(stepTarget = target))
    }
}
