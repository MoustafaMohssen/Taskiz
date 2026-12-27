package com.moustafa.routinetracker.ui.today

import com.moustafa.routinetracker.domain.DateProvider
import com.moustafa.routinetracker.domain.model.DayEntry
import com.moustafa.routinetracker.domain.model.Habit
import com.moustafa.routinetracker.fake.FakeRoutineRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val today: LocalDate = LocalDate.of(2026, 12, 27)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: FakeRoutineRepository) =
        TodayViewModel(repository = repository, dateProvider = DateProvider { today })

    @Test
    fun `starts on today with nothing checked`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeRoutineRepository())

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(today, state.date)
        assertEquals(0, state.completedCount)
        assertEquals(0, state.progressPercent)
        assertFalse(state.isLoading)
    }

    @Test
    fun `checking a habit raises progress and is saved`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository()
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.ToggleHabit(Habit.EXERCISE))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.completedCount)
        assertEquals(14, viewModel.uiState.value.progressPercent)
        assertTrue(repository.days.value[today]?.isDone(Habit.EXERCISE) == true)
    }

    @Test
    fun `checking a habit twice unchecks it`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository()
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.ToggleHabit(Habit.STUDY))
        advanceUntilIdle()
        viewModel.onEvent(TodayEvent.ToggleHabit(Habit.STUDY))
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.completedCount)
        assertFalse(repository.days.value[today]?.isDone(Habit.STUDY) == true)
    }

    @Test
    fun `steps are never negative`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeRoutineRepository())
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetSteps(-500))
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.steps)
    }

    @Test
    fun `steps above the target mark the target as reached`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeRoutineRepository())
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetSteps(9000))
        advanceUntilIdle()

        assertEquals(9000, viewModel.uiState.value.steps)
        assertTrue(viewModel.uiState.value.targetReached)
    }

    @Test
    fun `the step target can be changed`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository()
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetStepTarget(12000))
        advanceUntilIdle()

        assertEquals(12000, viewModel.uiState.value.stepTarget)
        assertEquals(12000, repository.target.value)
    }

    @Test
    fun `the note is saved`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository()
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetNote("خلصت جزء من المشروع"))
        advanceUntilIdle()

        assertEquals("خلصت جزء من المشروع", viewModel.uiState.value.note)
        assertEquals("خلصت جزء من المشروع", repository.days.value[today]?.note)
    }

    @Test
    fun `the streak comes from the days before today`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(
            initialDays = listOf(
                DayEntry(today.minusDays(1), Habit.entries.toSet()),
                DayEntry(today.minusDays(2), Habit.entries.toSet()),
            ),
        )
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.streak)
    }
}
