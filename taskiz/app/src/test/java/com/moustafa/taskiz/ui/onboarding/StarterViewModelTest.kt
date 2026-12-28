package com.moustafa.taskiz.ui.onboarding

import com.moustafa.taskiz.data.repository.AppSettings
import com.moustafa.taskiz.domain.StarterTasks
import com.moustafa.taskiz.fake.FakeRoutineRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalCoroutinesApi::class)
class StarterViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the seven starter habits are offered as suggestions`() = runTest(dispatcher) {
        val viewModel = StarterViewModel(FakeRoutineRepository())
        backgroundScope.launch { viewModel.state.collect {} }

        advanceUntilIdle()

        assertEquals(7, viewModel.state.value.suggestions.size)
        assertEquals("التمرين", viewModel.state.value.suggestions.first().name)
    }

    @Test
    fun `accepting writes the chosen tasks and finishes onboarding`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository()
        val viewModel = StarterViewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        viewModel.accept(StarterTasks.all)
        advanceUntilIdle()

        assertEquals(7, repository.tasks.value.count { it.deletedAt == null })
        assertTrue(repository.settings.value.onboarded)
    }

    @Test
    fun `starting empty finishes onboarding without adding anything`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository()
        val viewModel = StarterViewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        viewModel.skip()
        advanceUntilIdle()

        assertEquals(0, repository.tasks.value.size)
        assertTrue(repository.settings.value.onboarded)
    }

    @Test
    fun `a user who already answered is not asked again`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialSettings = AppSettings(onboarded = true))
        val viewModel = StarterViewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        advanceUntilIdle()

        assertTrue(viewModel.state.value.onboarded)
        assertFalse(viewModel.state.value.isLoading)
    }
}
