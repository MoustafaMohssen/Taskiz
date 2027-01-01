package com.moustafa.taskiz.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.moustafa.taskiz.domain.MonthCalendar
import com.moustafa.taskiz.domain.RoutineCalculator
import com.moustafa.taskiz.domain.model.Consistency
import com.moustafa.taskiz.domain.model.DayBar
import com.moustafa.taskiz.domain.model.DaySnapshot
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Greeting
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import com.moustafa.taskiz.ui.backup.ImportConfirmContent
import com.moustafa.taskiz.ui.backup.ImportPreview
import com.moustafa.taskiz.ui.history.HistoryContent
import com.moustafa.taskiz.ui.history.HistoryDay
import com.moustafa.taskiz.ui.history.MonthCalendarCard
import com.moustafa.taskiz.ui.history.HistoryUiState
import com.moustafa.taskiz.ui.onboarding.StarterContent
import com.moustafa.taskiz.ui.onboarding.StarterUiState
import com.moustafa.taskiz.ui.task.TaskEditorContent
import com.moustafa.taskiz.ui.theme.TaskizTheme
import com.moustafa.taskiz.ui.today.TodayContent
import com.moustafa.taskiz.ui.today.TodayUiState
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/**
 * Every screen the app has, rendered off-device in Arabic, right to left, in
 * both palettes. This is how layout, clipping and the Arabic font are checked
 * without an emulator.
 */
class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.Light.NoActionBar",
        showSystemUi = false,
    )

    private val today: LocalDate = LocalDate.of(2026, 12, 28)

    private val tasks = listOf(
        Task(id = 1, name = "التمرين", iconKey = "fitness", colorArgb = 0xFF14606F.toInt(), position = 0, note = "ضغط 80، 3 جلسات", reminder = LocalTime.of(7, 0)),
        Task(id = 2, name = "القراءة", iconKey = "book", colorArgb = 0xFF6A4C93.toInt(), position = 1, reminder = LocalTime.of(19, 30)),
        Task(id = 3, name = "العمل", iconKey = "work", colorArgb = 0xFF2E7D5B.toInt(), position = 2, schedule = Schedule.TimesPerWeek(3)),
        Task(id = 4, name = "ممنوع أكل غير صحي", iconKey = "no_food", colorArgb = 0xFFB3453F.toInt(), position = 3),
        Task(id = 5, name = "ممنوع سكريات", iconKey = "sugar", colorArgb = 0xFFC67A21.toInt(), position = 4),
        Task(id = 6, name = "الاستيقاظ مبكرا", iconKey = "sunrise", colorArgb = 0xFF4A5568.toInt(), position = 5),
    )

    private fun state(
        done: Set<Long>,
        skipped: Boolean = false,
        visibleTasks: List<Task> = tasks,
    ) = TodayUiState(
        date = today,
        tasks = visibleTasks,
        dueTasks = visibleTasks,
        entry = DayEntry(date = today, doneTaskIds = done, steps = 6200, skipped = skipped),
        stepTarget = 8000,
        streak = 4,
        consistency = Consistency(completed = 22, considered = 30),
        greeting = Greeting.MORNING,
        isLoading = false,
    )

    private fun render(name: String, dark: Boolean, content: @Composable () -> Unit) {
        paparazzi.snapshot(name) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                TaskizTheme(darkTheme = dark) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        content()
                    }
                }
            }
        }
    }

    @Test
    fun todayInProgressLight() {
        render("today-in-progress-light", dark = false) {
            TodayContent(state = state(setOf(1L, 2L, 6L)), onEvent = {})
        }
    }

    @Test
    fun todayInProgressDark() {
        render("today-in-progress-dark", dark = true) {
            TodayContent(state = state(setOf(1L, 2L), visibleTasks = tasks.take(3)), onEvent = {})
        }
    }

    @Test
    fun todayCompleteLight() {
        render("today-complete-light", dark = false) {
            TodayContent(state = state(tasks.map { it.id }.toSet()), onEvent = {})
        }
    }

    @Test
    fun todayCompleteDark() {
        render("today-complete-dark", dark = true) {
            TodayContent(state = state(tasks.map { it.id }.toSet()), onEvent = {})
        }
    }

    @Test
    fun todaySkippedLight() {
        render("today-skipped-light", dark = false) {
            TodayContent(state = state(setOf(1L), skipped = true), onEvent = {})
        }
    }

    @Test
    fun todayEmptyLight() {
        render("today-empty-light", dark = false) {
            TodayContent(
                state = TodayUiState(
                    date = today,
                    tasks = emptyList(),
                    dueTasks = emptyList(),
                    greeting = Greeting.MORNING,
                    isLoading = false,
                ),
                onEvent = {},
            )
        }
    }

    /** Arabic counts: 4 takes the plural (أيام), 22 and 30 take the singular (يوم). */
    @Test
    fun todayLongStreakLight() {
        render("today-long-streak-light", dark = false) {
            TodayContent(
                state = state(setOf(1L, 2L, 3L, 4L, 5L)).copy(
                    streak = 22,
                    consistency = Consistency(completed = 28, considered = 30),
                ),
                onEvent = {},
            )
        }
    }

    @Test
    fun taskEditorNewLight() {
        render("editor-new-light", dark = false) {
            TaskEditorContent(task = null, onDismiss = {}, onSave = {}, onDelete = {})
        }
    }

    @Test
    fun taskEditorNewDark() {
        render("editor-new-dark", dark = true) {
            TaskEditorContent(task = null, onDismiss = {}, onSave = {}, onDelete = {})
        }
    }

    @Test
    fun taskEditorEditLight() {
        render("editor-edit-light", dark = false) {
            TaskEditorContent(task = tasks.first(), onDismiss = {}, onSave = {}, onDelete = {})
        }
    }

    /** The editor while exact alarms are not granted: the warning has to fit. */
    @Test
    fun taskEditorExactAlarmLight() {
        render("editor-exact-alarm-light", dark = false) {
            TaskEditorContent(
                task = tasks.first(),
                onDismiss = {},
                onSave = {},
                onDelete = {},
                exactAlarmAllowed = false,
            )
        }
    }

    @Test
    fun starterLight() {
        render("starter-light", dark = false) {
            StarterContent(
                state = StarterUiState(isLoading = false),
                onAccept = {},
                onSkip = {},
            )
        }
    }

    @Test
    fun starterDark() {
        render("starter-dark", dark = true) {
            StarterContent(
                state = StarterUiState(isLoading = false),
                onAccept = {},
                onSkip = {},
            )
        }
    }

    @Test
    fun historyWithSkippedDayLight() {
        render("history-light", dark = false) {
            HistoryContent(state = historyState())
        }
    }

    @Test
    fun historyWithSkippedDayDark() {
        render("history-dark", dark = true) {
            HistoryContent(state = historyState())
        }
    }

    private fun historyState(): HistoryUiState {
        val days = listOf(
            HistoryDay(today, 6, 6, 100, true, false),
            HistoryDay(today.minusDays(1), 0, 6, 0, false, true),
            HistoryDay(today.minusDays(2), 4, 6, 67, false, false),
            HistoryDay(today.minusDays(3), 6, 6, 100, true, false),
            HistoryDay(today.minusDays(4), 5, 6, 83, false, false),
            HistoryDay(today.minusDays(5), 6, 6, 100, true, false),
            HistoryDay(today.minusDays(6), 3, 6, 50, false, false),
            HistoryDay(today.minusDays(7), 6, 6, 100, true, false),
            HistoryDay(today.minusDays(8), 4, 6, 67, false, false),
        )
        val bars = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val day = days.firstOrNull { it.date == date }
            DayBar(
                date = date,
                percent = day?.percent ?: 0,
                isToday = date == today,
                isSkipped = day?.isSkipped ?: false,
            )
        }
        val snapshots = days.map {
            com.moustafa.taskiz.domain.model.DaySnapshot(
                date = it.date,
                doneCount = it.doneCount,
                dueCount = it.dueCount,
                isSkipped = it.isSkipped,
            )
        }
        return HistoryUiState(
            days = days,
            week = bars,
            month = MonthCalendar.grid(
                month = YearMonth.from(today),
                today = today,
                snapshots = snapshots.associateBy { it.date },
            ),
            consistency = RoutineCalculator.consistency(
                days.map {
                    com.moustafa.taskiz.domain.model.DaySnapshot(
                        date = it.date,
                        doneCount = it.doneCount,
                        dueCount = it.dueCount,
                        isSkipped = it.isSkipped,
                    )
                },
                today,
            ),
            isLoading = false,
        )
    }

    @Test
    fun todayWithReminderLight() {
        render("today-reminder-light", dark = false) {
            TodayContent(state = state(setOf(1L, 2L), visibleTasks = tasks.take(3)), onEvent = {})
        }
    }

    @Test
    fun todayWithReminderDark() {
        render("today-reminder-dark", dark = true) {
            TodayContent(state = state(setOf(1L, 2L)), onEvent = {})
        }
    }

    @Test
    fun monthCalendarLight() {
        render("month-calendar-light", dark = false) {
            MonthCalendarContent()
        }
    }

    @Test
    fun monthCalendarDark() {
        render("month-calendar-dark", dark = true) {
            MonthCalendarContent()
        }
    }

    @Test
    fun importConfirmationLight() {
        render("import-confirm-light", dark = false) {
            ImportConfirmation()
        }
    }

    @Test
    fun importConfirmationDark() {
        render("import-confirm-dark", dark = true) {
            ImportConfirmation()
        }
    }

    /**
     * A month with every state on it: whole days, a partial day, a day off, a
     * missed day, today ringed and the rest of the month still to come.
     */
    @Composable
    private fun MonthCalendarContent() {
        val month = YearMonth.from(today)
        val snapshots = buildList {
            for (day in 1..today.dayOfMonth) {
                val date = month.atDay(day)
                val snapshot = when {
                    day == today.dayOfMonth -> DaySnapshot(date, 4, 6, false)
                    day % 7 == 0 -> DaySnapshot(date, 0, 6, true)
                    day % 5 == 0 -> DaySnapshot(date, 3, 6, false)
                    day % 4 == 0 -> DaySnapshot(date, 0, 6, false)
                    else -> DaySnapshot(date, 6, 6, false)
                }
                add(snapshot)
            }
        }
        Column(modifier = Modifier.padding(18.dp)) {
            MonthCalendarCard(
                grid = MonthCalendar.grid(month, today, snapshots.associateBy { it.date }),
                onPreviousMonth = {},
                onNextMonth = {},
            )
        }
    }

    @Composable
    private fun ImportConfirmation() {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ImportConfirmContent(
                preview = ImportPreview(version = 1, tasks = 6, days = 34, checks = 198),
                onConfirm = {},
                onDismiss = {},
            )
        }
    }
}
