package com.moustafa.routinetracker.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moustafa.routinetracker.R
import com.moustafa.routinetracker.domain.model.DayEntry
import com.moustafa.routinetracker.domain.model.Habit
import com.moustafa.routinetracker.ui.AppViewModelProvider
import com.moustafa.routinetracker.ui.labelRes
import com.moustafa.routinetracker.ui.theme.RoutineTrackerTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ArabicDate: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.forLanguageTag("ar"))

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@Composable
fun TodayContent(
    state: TodayUiState,
    onEvent: (TodayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showTargetDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProgressCard(state = state)

        Habit.entries.forEach { habit ->
            HabitRow(
                habit = habit,
                checked = state.isDone(habit),
                onCheckedChange = { onEvent(TodayEvent.ToggleHabit(habit)) },
            )
        }

        StepsCard(
            steps = state.steps,
            target = state.stepTarget,
            targetReached = state.targetReached,
            onStepsChange = { onEvent(TodayEvent.SetSteps(it)) },
            onEditTarget = { showTargetDialog = true },
        )

        NoteCard(
            note = state.note,
            onNoteChange = { onEvent(TodayEvent.SetNote(it)) },
        )

        Spacer(Modifier.height(4.dp))
    }

    if (showTargetDialog) {
        StepTargetDialog(
            currentTarget = state.stepTarget,
            onDismiss = { showTargetDialog = false },
            onConfirm = {
                onEvent(TodayEvent.SetStepTarget(it))
                showTargetDialog = false
            },
        )
    }
}

@Composable
private fun ProgressCard(state: TodayUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = state.date.format(ArabicDate),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.today_percent, state.progressPercent),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(
                        R.string.today_progress,
                        state.completedCount,
                        Habit.entries.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LinearProgressIndicator(
                progress = { state.progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.onPrimary,
                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
            )
            Text(
                text = when {
                    state.isComplete -> stringResource(R.string.today_all_done)
                    state.streak > 0 -> stringResource(R.string.today_streak, state.streak)
                    else -> stringResource(R.string.today_streak_none)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun HabitRow(
    habit: Habit,
    checked: Boolean,
    onCheckedChange: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCheckedChange),
        colors = CardDefaults.cardColors(
            containerColor = if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = { onCheckedChange() })
            Text(
                text = stringResource(habit.labelRes()),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun StepsCard(
    steps: Int,
    target: Int,
    targetReached: Boolean,
    onStepsChange: (Int) -> Unit,
    onEditTarget: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.steps_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(onClick = onEditTarget) {
                    Text(stringResource(R.string.steps_target, target))
                }
            }
            StepsField(steps = steps, onStepsChange = onStepsChange)
            LinearProgressIndicator(
                progress = { if (target <= 0) 0f else (steps.toFloat() / target).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            Text(
                text = if (targetReached) {
                    stringResource(R.string.steps_reached)
                } else {
                    stringResource(R.string.steps_value, steps)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (targetReached) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                },
            )
        }
    }
}

@Composable
private fun StepsField(steps: Int, onStepsChange: (Int) -> Unit) {
    var text by rememberSaveable(steps) {
        mutableStateOf(if (steps == 0) "" else steps.toString())
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(6)
            text = digits
            onStepsChange(digits.toIntOrNull() ?: 0)
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(stringResource(R.string.steps_value, steps)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun NoteCard(note: String, onNoteChange: (String) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.note_title),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                placeholder = { Text(stringResource(R.string.note_hint)) },
            )
        }
    }
}

@Composable
private fun StepTargetDialog(
    currentTarget: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(currentTarget.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.steps_target_dialog_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { raw -> text = raw.filter { it.isDigit() }.take(6) },
                singleLine = true,
                label = { Text(stringResource(R.string.steps_target_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text.toIntOrNull() ?: currentTarget) },
                enabled = (text.toIntOrNull() ?: 0) > 0,
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun TodayContentPreview() {
    val today = LocalDate.of(2026, 12, 27)
    RoutineTrackerTheme {
        TodayContent(
            state = TodayUiState(
                date = today,
                entry = DayEntry(
                    date = today,
                    done = setOf(Habit.EXERCISE, Habit.STUDY, Habit.FAJR_WAKE),
                    steps = 6200,
                    note = "خلصت جزء من المشروع",
                ),
                stepTarget = 8000,
                streak = 4,
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}
