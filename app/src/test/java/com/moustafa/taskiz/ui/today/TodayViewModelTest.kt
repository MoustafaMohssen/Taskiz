package com.moustafa.taskiz.ui.today

import com.moustafa.taskiz.domain.DateProvider
import com.moustafa.taskiz.domain.Reorder
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Greeting
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import com.moustafa.taskiz.fake.FakeRoutineRepository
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
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    // A Monday.
    private val today: LocalDate = LocalDate.of(2026, 12, 28)

    private val exercise = Task(id = 1, name = "التمرين", position = 0)
    private val study = Task(id = 2, name = "المذاكرة", position = 1)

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

    /**
     * The drop a drag produces: the card travels one row per position it crosses,
     * and the screen hands over the moved ids in their new order.
     */
    private fun drag(viewModel: TodayViewModel, from: Int, to: Int): List<Long> {
        val ids = viewModel.uiState.value.dueTasks.map { it.id }
        val rowHeight = 84f
        val target = Reorder.targetIndex(
            fromIndex = from,
            travelledPx = (to - from) * rowHeight,
            rowHeightPx = rowHeight,
            itemCount = ids.size,
        )
        return Reorder.move(ids, from, target)
    }

    @Test
    fun `starts on today with nothing checked`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeRoutineRepository(initialTasks = listOf(exercise)))

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(today, state.date)
        assertEquals(0, state.completedCount)
        assertEquals(0, state.progressPercent)
        assertFalse(state.isLoading)
    }

    @Test
    fun `the screen lists the tasks that are due today`() = runTest(dispatcher) {
        val mondayOnly = Task(id = 3, name = "اثنين", schedule = Schedule.Weekdays(setOf(DayOfWeek.MONDAY)))
        val sundayOnly = Task(id = 4, name = "حد", schedule = Schedule.Weekdays(setOf(DayOfWeek.SUNDAY)))
        val viewModel = viewModel(FakeRoutineRepository(initialTasks = listOf(mondayOnly, sundayOnly)))

        advanceUntilIdle()

        val due = viewModel.uiState.value.dueTasks.map { it.id }
        assertEquals(listOf(3L), due)
    }

    @Test
    fun `checking a task raises progress and is saved`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise, study))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.ToggleTask(exercise.id))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.completedCount)
        assertEquals(50, viewModel.uiState.value.progressPercent)
        assertTrue(repository.days.value[today]?.isDone(exercise.id) == true)
    }

    @Test
    fun `checking a task twice unchecks it`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.ToggleTask(exercise.id))
        advanceUntilIdle()
        viewModel.onEvent(TodayEvent.ToggleTask(exercise.id))
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.completedCount)
        assertFalse(repository.days.value[today]?.isDone(exercise.id) == true)
    }

    @Test
    fun `steps are never negative`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeRoutineRepository(initialTasks = listOf(exercise)))
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetSteps(-500))
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.steps)
    }

    @Test
    fun `steps above the target mark the target as reached`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeRoutineRepository(initialTasks = listOf(exercise)))
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetSteps(9000))
        advanceUntilIdle()

        assertEquals(9000, viewModel.uiState.value.steps)
        assertTrue(viewModel.uiState.value.targetReached)
    }

    @Test
    fun `the step target can be changed`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetStepTarget(12000))
        advanceUntilIdle()

        assertEquals(12000, viewModel.uiState.value.stepTarget)
        assertEquals(12000, repository.settings.value.stepTarget)
    }

    @Test
    fun `the day note is saved`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise))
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
            initialTasks = listOf(exercise),
            initialDays = listOf(
                DayEntry(today.minusDays(1), setOf(exercise.id)),
                DayEntry(today.minusDays(2), setOf(exercise.id)),
            ),
        )
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.streak)
    }

    @Test
    fun `a skipped day freezes the streak`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(
            initialTasks = listOf(exercise),
            initialDays = listOf(
                DayEntry(today, setOf(exercise.id)),
                DayEntry(today.minusDays(1), skipped = true),
                DayEntry(today.minusDays(2), setOf(exercise.id)),
            ),
        )
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.streak)
    }

    @Test
    fun `the greeting comes from the hour it is opened`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise))
        val viewModel = TodayViewModel(
            repository = repository,
            dateProvider = DateProvider { today },
            hourProvider = { 18 },
        )

        advanceUntilIdle()

        assertEquals(Greeting.EVENING, viewModel.uiState.value.greeting)
    }

    @Test
    fun `a finished day reports complete and full progress`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(
            initialTasks = listOf(exercise),
            initialDays = listOf(DayEntry(today, setOf(exercise.id))),
        )
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isComplete)
        assertEquals(100, viewModel.uiState.value.progressPercent)
    }

    @Test
    fun `skipping the day marks it and keeps the streak`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(
            initialTasks = listOf(exercise),
            initialDays = listOf(DayEntry(today.minusDays(1), setOf(exercise.id))),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SetSkipped(true))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSkipped)
        assertEquals(1, viewModel.uiState.value.streak)
    }

    @Test
    fun `a new task is saved and appears on the screen`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SaveTask(Task(name = "قراءة", iconKey = "book")))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.tasks.any { it.name == "قراءة" })
    }

    @Test
    fun `renaming a task keeps its ticks`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(
            initialTasks = listOf(exercise),
            initialDays = listOf(DayEntry(today, setOf(exercise.id))),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.SaveTask(exercise.copy(name = "جيم")))
        advanceUntilIdle()

        assertEquals("جيم", viewModel.uiState.value.tasks.first().name)
        assertTrue(viewModel.uiState.value.isDone(exercise.id))
    }

    @Test
    fun `deleting a task takes it off the screen and undo brings it back`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise, study))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.DeleteTask(study.id))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.tasks.any { it.id == study.id })

        viewModel.onEvent(TodayEvent.UndoDelete(study.id))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.tasks.any { it.id == study.id })
    }

    @Test
    fun `reordering rewrites the order of the list`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise, study))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.Reorder(listOf(study.id, exercise.id)))
        advanceUntilIdle()

        assertEquals(listOf(study.id, exercise.id), viewModel.uiState.value.dueTasks.map { it.id })
    }

    @Test
    fun `dragging the first task to the bottom and back persists both orders`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise, study))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // The gesture as the list reports it: the finger travelled far enough to
        // pass the last card, and the drop hands over the moved ids.
        val down = drag(viewModel, from = 0, to = 1)
        viewModel.onEvent(TodayEvent.Reorder(down))
        advanceUntilIdle()

        assertEquals(listOf(study.id, exercise.id), viewModel.uiState.value.dueTasks.map { it.id })
        assertEquals(listOf(study.id, exercise.id), repository.tasks.value.sortedBy { it.position }.map { it.id })

        val up = drag(viewModel, from = 1, to = 0)
        viewModel.onEvent(TodayEvent.Reorder(up))
        advanceUntilIdle()

        assertEquals(listOf(exercise.id, study.id), viewModel.uiState.value.dueTasks.map { it.id })
        assertEquals(listOf(exercise.id, study.id), repository.tasks.value.sortedBy { it.position }.map { it.id })
    }

    @Test
    fun `a drag that leaves the list alone writes nothing`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise, study))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.Reorder(listOf(exercise.id, study.id)))
        advanceUntilIdle()

        assertEquals(listOf(exercise.id, study.id), repository.tasks.value.sortedBy { it.position }.map { it.id })
    }

    @Test
    fun `reordering today's tasks leaves a task that is not due today in its place`() = runTest(dispatcher) {
        val sundayOnly = Task(
            id = 3,
            name = "حد",
            position = 1,
            schedule = Schedule.Weekdays(setOf(DayOfWeek.SUNDAY)),
        )
        val work = Task(id = 4, name = "شغل", position = 2)
        val repository = FakeRoutineRepository(initialTasks = listOf(exercise, sundayOnly, work))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        // Today is a Monday, so the Sunday task is stored but not on the screen.
        assertEquals(listOf(exercise.id, work.id), viewModel.uiState.value.dueTasks.map { it.id })

        viewModel.onEvent(TodayEvent.Reorder(listOf(work.id, exercise.id)))
        advanceUntilIdle()

        assertEquals(
            listOf(work.id, sundayOnly.id, exercise.id),
            repository.tasks.value.sortedBy { it.position }.map { it.id },
        )
    }

    @Test
    fun `quick add puts one task on the screen`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository()
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(TodayEvent.QuickAdd(Task(name = "قراءة")))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.tasks.size)
        assertEquals(1, viewModel.uiState.value.dueCount)
    }

    @Test
    fun `a task with a note shows the note on its card`() = runTest(dispatcher) {
        val withNote = exercise.copy(note = "ضغط 80")
        val viewModel = viewModel(FakeRoutineRepository(initialTasks = listOf(withNote)))
        advanceUntilIdle()

        assertEquals("ضغط 80", viewModel.uiState.value.metaFor(withNote))
    }

    @Test
    fun `a task without a note shows its schedule instead`() = runTest(dispatcher) {
        val flexible = exercise.copy(schedule = Schedule.TimesPerWeek(3))
        val viewModel = viewModel(FakeRoutineRepository(initialTasks = listOf(flexible)))
        advanceUntilIdle()

        assertEquals("3 مرات في الأسبوع", viewModel.uiState.value.metaFor(flexible))
    }

    @Test
    fun `the consistency number is in the state`() = runTest(dispatcher) {
        val repository = FakeRoutineRepository(
            initialTasks = listOf(exercise),
            initialDays = listOf(
                DayEntry(today, setOf(exercise.id)),
                DayEntry(today.minusDays(1), setOf(exercise.id)),
            ),
        )
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.consistency.completed)
        assertEquals(30, viewModel.uiState.value.consistency.considered)
    }

    @Test
    fun `an empty database shows the empty state`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeRoutineRepository())

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasNoTasks)
        assertFalse(viewModel.uiState.value.nothingDueToday)
    }
}
