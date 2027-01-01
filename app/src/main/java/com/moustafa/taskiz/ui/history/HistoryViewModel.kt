package com.moustafa.taskiz.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moustafa.taskiz.data.backup.BackupCodec
import com.moustafa.taskiz.data.backup.BackupRead
import com.moustafa.taskiz.data.backup.BackupSnapshot
import com.moustafa.taskiz.data.repository.RoutineRepository
import com.moustafa.taskiz.domain.DateProvider
import com.moustafa.taskiz.domain.MonthCalendar
import com.moustafa.taskiz.domain.MonthGrid
import com.moustafa.taskiz.domain.RoutineCalculator
import com.moustafa.taskiz.domain.SystemDateProvider
import com.moustafa.taskiz.domain.model.Consistency
import com.moustafa.taskiz.domain.model.DayBar
import com.moustafa.taskiz.domain.model.DaySnapshot
import com.moustafa.taskiz.ui.backup.BackupMessage
import com.moustafa.taskiz.ui.backup.ImportPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HistoryDay(
    val date: LocalDate,
    val doneCount: Int,
    val dueCount: Int,
    val percent: Int,
    val isComplete: Boolean,
    val isSkipped: Boolean,
)

data class HistoryUiState(
    val days: List<HistoryDay> = emptyList(),
    val week: List<DayBar> = emptyList(),
    val consistency: Consistency = Consistency(0, RoutineCalculator.CONSISTENCY_WINDOW),
    val month: MonthGrid = MonthGrid(YearMonth.of(2026, 12)),
    val canGoForward: Boolean = false,
    val backupMessage: BackupMessage? = null,
    val importPreview: ImportPreview? = null,
    val isLoading: Boolean = true,
) {
    /** Mean completion across the charted week, rounded to a whole percent. */
    val weekAverage: Int
        get() = if (week.isEmpty()) 0 else week.sumOf { it.percent } / week.size
}

/**
 * History is read-only: it draws what the database already says, and the only
 * things it can change are which month is on screen and what a backup did.
 */
class HistoryViewModel(
    private val repository: RoutineRepository,
    private val dateProvider: DateProvider = SystemDateProvider(),
) : ViewModel() {

    private val visibleMonth = MutableStateFlow(YearMonth.from(dateProvider.today()))
    private val message = MutableStateFlow<BackupMessage?>(null)
    private val preview = MutableStateFlow<ImportPreview?>(null)

    /** The file the preview belongs to, kept until the user confirms or cancels. */
    private var pending: BackupSnapshot? = null

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeTasks(),
        repository.observeEntries(),
        visibleMonth,
        message,
        preview,
    ) { tasks, entries, month, backupMessage, importPreview ->
        val today = dateProvider.today()
        val snapshots = RoutineCalculator.snapshots(tasks, entries, today)
        val byDate = snapshots.associateBy { it.date }
        HistoryUiState(
            days = snapshots
                .asReversed()
                .filter { it.hasProgress }
                .take(MAX_ROWS)
                .map { it.toHistoryDay() },
            week = RoutineCalculator.weekBars(snapshots, today),
            consistency = RoutineCalculator.consistency(snapshots, today),
            month = MonthCalendar.grid(month, today, byDate),
            canGoForward = month.isBefore(YearMonth.from(today)),
            backupMessage = backupMessage,
            importPreview = importPreview,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun showPreviousMonth() {
        visibleMonth.update { it.minusMonths(1) }
    }

    fun showNextMonth() {
        val thisMonth = YearMonth.from(dateProvider.today())
        visibleMonth.update { if (it.isBefore(thisMonth)) it.plusMonths(1) else it }
    }

    /** The JSON for the whole database, ready to be written to the user's file. */
    suspend fun buildExport(): String {
        val snapshot = repository.backupSnapshot().copy(exportedAt = System.currentTimeMillis())
        return BackupCodec.encode(snapshot)
    }

    fun onExportFinished(success: Boolean) {
        message.value = if (success) BackupMessage.EXPORTED else BackupMessage.EXPORT_FAILED
    }

    /**
     * Reads the file without touching the database: the user sees what is in it
     * and confirms before anything is replaced.
     */
    fun inspectImport(text: String) {
        when (val read = BackupCodec.decode(text)) {
            is BackupRead.Ready -> {
                pending = read.snapshot
                preview.value = ImportPreview(
                    version = read.version,
                    tasks = read.snapshot.tasks.count { it.deletedAt == null },
                    days = read.snapshot.days.size,
                    checks = read.snapshot.checks.size,
                )
                message.value = null
            }

            is BackupRead.TooNew -> {
                pending = null
                preview.value = null
                message.value = BackupMessage.TOO_NEW
            }

            BackupRead.NotOurs, BackupRead.Corrupt -> {
                pending = null
                preview.value = null
                message.value = BackupMessage.BROKEN
            }
        }
    }

    fun dismissImport() {
        preview.value = null
        pending = null
    }

    fun confirmImport() {
        val snapshot = pending ?: return
        preview.value = null
        pending = null
        viewModelScope.launch {
            repository.restore(snapshot)
            message.value = BackupMessage.IMPORTED
            visibleMonth.value = YearMonth.from(dateProvider.today())
        }
    }

    private fun DaySnapshot.toHistoryDay(): HistoryDay = HistoryDay(
        date = date,
        doneCount = doneCount,
        dueCount = dueCount,
        percent = percent,
        isComplete = isComplete,
        isSkipped = isSkipped,
    )

    private companion object {
        const val MAX_ROWS = 120
    }
}
