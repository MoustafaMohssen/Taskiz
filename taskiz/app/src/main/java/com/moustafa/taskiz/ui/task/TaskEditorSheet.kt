package com.moustafa.taskiz.ui.task

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moustafa.taskiz.R
import com.moustafa.taskiz.domain.TaskColors
import com.moustafa.taskiz.domain.TaskIcons
import com.moustafa.taskiz.domain.model.Schedule
import com.moustafa.taskiz.domain.model.Task
import com.moustafa.taskiz.ui.colorFor
import com.moustafa.taskiz.ui.scheduleTimesLabel
import com.moustafa.taskiz.ui.iconResFor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * The task editor, as one sheet rather than a wizard: name first with the
 * keyboard up, then the icon row, the six colour dots, the schedule and the
 * note. Deleting is a text button at the bottom that the caller turns into an
 * undo snackbar, because an undo is cheaper than a confirmation dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    task: Task?,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        TaskEditorContent(
            task = task,
            onDismiss = onDismiss,
            onSave = onSave,
            onDelete = onDelete,
        )
    }
}

/**
 * The editor without the sheet around it, so it can be rendered off-device and
 * tested without a window.
 */
@Composable
fun TaskEditorContent(
    task: Task?,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable(task?.id) { mutableStateOf(task?.name.orEmpty()) }
    var iconKey by rememberSaveable(task?.id) { mutableStateOf(TaskIcons.normalize(task?.iconKey)) }
    var colorArgb by rememberSaveable(task?.id) { mutableStateOf(TaskColors.normalize(task?.colorArgb ?: TaskColors.DEFAULT_ARGB)) }
    var note by rememberSaveable(task?.id) { mutableStateOf(task?.note.orEmpty()) }
    var scheduleKind by rememberSaveable(task?.id) {
        mutableStateOf(task?.schedule?.kind ?: Schedule.Kind.DAILY)
    }
    var weekdays by rememberSaveable(task?.id) {
        mutableStateOf(
            ((task?.schedule as? Schedule.Weekdays)?.days ?: DayOfWeek.entries.toSet())
                .map { it.value }
                .toSet(),
        )
    }
    var timesPerWeek by rememberSaveable(task?.id) {
        mutableStateOf((task?.schedule as? Schedule.TimesPerWeek)?.times ?: 3)
    }

    val focusRequester = remember { FocusRequester() }
    val isNew = task == null

    LaunchedEffect(task?.id) {
        if (isNew) runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(
                if (isNew) R.string.task_editor_title_new else R.string.task_editor_title_edit,
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(40) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            label = { Text(stringResource(R.string.task_name_hint)) },
        )

        SectionLabel(stringResource(R.string.task_icons))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskIcons.keys.forEach { key ->
                val selected = key == iconKey
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (selected) {
                                colorFor(colorArgb).copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                            },
                        )
                        .border(
                            width = if (selected) 1.5.dp else 0.dp,
                            color = if (selected) colorFor(colorArgb) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(13.dp),
                        )
                        .clickable { iconKey = key },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconResFor(key)),
                        contentDescription = null,
                        tint = if (selected) {
                            colorFor(colorArgb)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        SectionLabel(stringResource(R.string.task_color))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TaskColors.presets.forEach { preset ->
                val selected = preset == colorArgb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                    shape = CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .padding(if (selected) 4.dp else 2.dp)
                        .clip(CircleShape)
                        .background(colorFor(preset))
                        .clickable { colorArgb = preset },
                )
            }
        }

        SectionLabel(stringResource(R.string.task_schedule))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScheduleChip(
                text = stringResource(R.string.schedule_daily),
                selected = scheduleKind == Schedule.Kind.DAILY,
                onClick = { scheduleKind = Schedule.Kind.DAILY },
            )
            ScheduleChip(
                text = stringResource(R.string.schedule_weekdays),
                selected = scheduleKind == Schedule.Kind.WEEKDAYS,
                onClick = { scheduleKind = Schedule.Kind.WEEKDAYS },
            )
            ScheduleChip(
                text = stringResource(R.string.schedule_times),
                selected = scheduleKind == Schedule.Kind.TIMES_PER_WEEK,
                onClick = { scheduleKind = Schedule.Kind.TIMES_PER_WEEK },
            )
        }

        if (scheduleKind == Schedule.Kind.WEEKDAYS) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { day ->
                    val selected = day.value in weekdays
                    Text(
                        text = day.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ar")),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .background(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                },
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable {
                                weekdays = if (selected) weekdays - day.value else weekdays + day.value
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                    )
                }
            }
        }

        if (scheduleKind == Schedule.Kind.TIMES_PER_WEEK) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StepperButton(text = "−") { timesPerWeek = (timesPerWeek - 1).coerceAtLeast(1) }
                Text(
                    text = scheduleTimesLabel(timesPerWeek),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StepperButton(text = "+") { timesPerWeek = (timesPerWeek + 1).coerceAtMost(7) }
            }
        }

        SectionLabel(stringResource(R.string.task_note))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(140) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text(stringResource(R.string.task_note_hint)) },
        )

        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isNew) {
                Text(
                    text = stringResource(R.string.task_delete),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .clickable { task?.let(onDelete) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                )
            } else {
                Spacer(Modifier.size(1.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                )
                Text(
                    text = stringResource(R.string.action_save),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50),
                        )
                        .clickable(enabled = name.isNotBlank()) {
                            onSave(
                                buildTask(
                                    task = task,
                                    name = name.trim(),
                                    iconKey = iconKey,
                                    colorArgb = colorArgb,
                                    note = note.trim(),
                                    schedule = buildSchedule(scheduleKind, weekdays, timesPerWeek),
                                ),
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }
    }
}

private fun buildTask(
    task: Task?,
    name: String,
    iconKey: String,
    colorArgb: Int,
    note: String,
    schedule: Schedule,
): Task = (task ?: Task(name = name, createdAt = LocalDate.now().toEpochDay())).copy(
    name = name,
    iconKey = iconKey,
    colorArgb = colorArgb,
    note = note,
    schedule = schedule,
)

private fun buildSchedule(kind: Schedule.Kind, weekdays: Set<Int>, times: Int): Schedule = when (kind) {
    Schedule.Kind.DAILY -> Schedule.Daily
    Schedule.Kind.WEEKDAYS -> Schedule.Weekdays(
        DayOfWeek.entries.filter { it.value in weekdays }.toSet(),
    )
    Schedule.Kind.TIMES_PER_WEEK -> Schedule.TimesPerWeek(times)
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ScheduleChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier
            .background(
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                },
                shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun StepperButton(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .size(32.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), CircleShape)
            .clickable(onClick = onClick)
            .padding(top = 4.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}
