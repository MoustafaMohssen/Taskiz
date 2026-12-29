package com.moustafa.taskiz.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moustafa.taskiz.R
import com.moustafa.taskiz.domain.StarterTasks
import com.moustafa.taskiz.domain.model.DayEntry
import com.moustafa.taskiz.domain.model.Greeting
import com.moustafa.taskiz.domain.model.Task
import com.moustafa.taskiz.ui.AppViewModelProvider
import com.moustafa.taskiz.ui.components.ProgressBar
import com.moustafa.taskiz.ui.consistencyLabel
import com.moustafa.taskiz.ui.streakDaysLabel
import com.moustafa.taskiz.ui.components.ProgressRing
import com.moustafa.taskiz.ui.components.StreakChip
import com.moustafa.taskiz.ui.components.TaskCard
import com.moustafa.taskiz.ui.components.TaskCardHeight
import com.moustafa.taskiz.ui.components.TaskCardSpacing
import com.moustafa.taskiz.ui.task.TaskEditorSheet
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val ArabicDate: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.forLanguageTag("ar"))

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    onOpenStarter: () -> Unit = {},
    viewModel: TodayViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayContent(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenStarter = onOpenStarter,
        modifier = modifier,
    )
}

@Composable
fun TodayContent(
    state: TodayUiState,
    onEvent: (TodayEvent) -> Unit,
    onOpenStarter: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showTargetDialog by rememberSaveable { mutableStateOf(false) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteTarget by remember { mutableStateOf<Task?>(null) }
    val haptics = LocalHapticFeedback.current
    val ringPulse = remember { Animatable(1f) }
    var wasComplete by remember { mutableStateOf<Boolean?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // The finished-day moment: one stronger haptic and the ring breathing once.
    LaunchedEffect(state.isComplete, state.isLoading) {
        if (state.isLoading) return@LaunchedEffect
        if (wasComplete == false && state.isComplete) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            ringPulse.animateTo(
                targetValue = 1.07f,
                animationSpec = spring(dampingRatio = 0.28f, stiffness = Spring.StiffnessMedium),
            )
            ringPulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow),
            )
        }
        wasComplete = state.isComplete
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // The scroll state is hoisted so a drag can move the list itself:
            // without it a card could never be carried past the screen.
            val scrollState = rememberScrollState()
            var viewport by remember { mutableStateOf(Rect.Zero) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .onGloballyPositioned { viewport = it.boundsInWindow() }
                    .padding(horizontal = 18.dp)
                    .padding(top = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.isComplete) {
                    CompletedHeader(state = state, pulse = ringPulse.value)
                } else {
                    CompactHeader(state = state)
                }

                ConsistencyRow(
                    state = state,
                    onSkip = { onEvent(TodayEvent.SetSkipped(!state.isSkipped)) },
                )

                AnimatedVisibility(visible = state.isSkipped) {
                    SkippedBanner()
                }

                when {
                    state.hasNoTasks -> EmptyTasks(
                        onStartWithSeven = onOpenStarter,
                        onAddTask = {
                            editingId = null
                            editorOpen = true
                        },
                        onQuickAdd = { onEvent(TodayEvent.QuickAdd(it)) },
                    )

                    state.nothingDueToday -> NothingDueToday()

                    else -> TaskList(
                        state = state,
                        scrollState = scrollState,
                        viewport = { viewport },
                        onToggle = { onEvent(TodayEvent.ToggleTask(it.id)) },
                        onEdit = {
                            editingId = it.id
                            editorOpen = true
                        },
                        onReorder = { onEvent(TodayEvent.Reorder(it)) },
                    )
                }

                if (state.isComplete) {
                    DaySummaryRow(state = state)
                }

                StepsCard(
                    steps = state.steps,
                    target = state.stepTarget,
                    fraction = state.stepsFraction,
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

            // The add button gets its own lane under the list instead of
            // floating on top of it, so no card is ever half-covered by it.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.Start,
            ) {
                FloatingActionButton(
                    onClick = {
                        editingId = null
                        editorOpen = true
                    },
                    modifier = Modifier.size(56.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.task_add))
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 92.dp),
        )
    }

    if (editorOpen) {
        TaskEditorSheet(
            task = state.tasks.firstOrNull { it.id == editingId },
            onDismiss = { editorOpen = false },
            onSave = {
                onEvent(TodayEvent.SaveTask(it))
                editorOpen = false
            },
            onDelete = { task ->
                editorOpen = false
                onEvent(TodayEvent.DeleteTask(task.id))
                deleteTarget = task
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "اتمسح ${task.name}",
                        actionLabel = "رجّعه",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onEvent(TodayEvent.UndoDelete(task.id))
                    }
                    deleteTarget = null
                }
            },
        )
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

/**
 * The compact header: date and greeting at the start, a 72dp ring with "3/7"
 * and the streak at the end. It is what buys back the first screen, five task
 * cards instead of two.
 */
@Composable
private fun CompactHeader(state: TodayUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = state.date.format(ArabicDate),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(state.greeting.textRes()),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.today_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProgressRing(
                percent = state.progressPercent,
                completed = state.completedCount,
                total = state.dueCount,
            )
            StreakChip(streak = state.streak)
        }
    }
}

/** The reward: the big ring only appears once the day is finished. */
@Composable
private fun CompletedHeader(state: TodayUiState, pulse: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = state.date.format(ArabicDate),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ProgressRing(
            percent = state.progressPercent,
            completed = state.completedCount,
            total = state.dueCount,
            diameter = 176.dp,
            strokeWidth = 16.dp,
            pulse = pulse,
            big = true,
        )
        Text(
            text = stringResource(R.string.today_celebrate),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        StreakChip(streak = state.streak)
    }
}

/**
 * The streak's forgiving companion: how many of the last thirty days were kept.
 * Skipped days are already out of the thirty, so a day off never lowers it.
 */
@Composable
private fun ConsistencyRow(state: TodayUiState, onSkip: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = consistencyLabel(
                completed = state.consistency.completed,
                considered = state.consistency.considered,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (state.isSkipped) {
                stringResource(R.string.skip_undo)
            } else {
                stringResource(R.string.skip_today)
            },
            style = MaterialTheme.typography.labelLarge,
            color = if (state.isSkipped) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier
                .clickable(onClick = onSkip)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun SkippedBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.skipped_banner),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The list, with a long-press drag to reorder.
 *
 * The drag never mutates the stored order until the finger lifts, so a
 * half-finished drag cannot leave the list in a state the database disagrees
 * with. Holding a card near the top or bottom edge scrolls the list under it,
 * which is the only way to move a task past what fits on the screen.
 */
@Composable
private fun TaskList(
    state: TodayUiState,
    scrollState: ScrollState,
    viewport: () -> Rect,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onReorder: (List<Long>) -> Unit,
) {
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragAnchorY by remember { mutableFloatStateOf(0f) }
    var scrollAtDragStart by remember { mutableIntStateOf(0) }
    val cardTops = remember { mutableStateMapOf<Long, Float>() }
    val haptics = LocalHapticFeedback.current
    val rowHeightPx = with(LocalDensity.current) { (TaskCardHeight + TaskCardSpacing).toPx() }
    val edgePx = with(LocalDensity.current) { DragEdge.toPx() }
    val maxStepPx = with(LocalDensity.current) { MaxScrollStep.toPx() }

    val tasks = state.dueTasks
    val fromIndex = tasks.indexOfFirst { it.id == draggingId }

    // The drag offset lives in the list's own coordinates, so the part of the
    // list that scrolled under the finger counts too. Without the second term
    // the card would stay on the same row while the list moved beneath it.
    val scrolled = scrollState.value - scrollAtDragStart
    val travelled = dragOffset + scrolled
    val targetIndex = if (fromIndex < 0) {
        fromIndex
    } else {
        (fromIndex + (travelled / rowHeightPx).roundToInt()).coerceIn(0, tasks.lastIndex)
    }
    val displayed = if (fromIndex >= 0 && targetIndex != fromIndex) {
        tasks.toMutableList().apply { add(targetIndex, removeAt(fromIndex)) }
    } else {
        tasks
    }

    // While the finger is held near an edge, keep scrolling: the further into
    // the edge it is, the faster, up to a ceiling that is still easy to control.
    LaunchedEffect(draggingId) {
        if (draggingId == null) return@LaunchedEffect
        while (true) {
            val bounds = viewport()
            val top = bounds.top + edgePx
            val bottom = bounds.bottom - edgePx
            val step = when {
                dragAnchorY < top ->
                    -((top - dragAnchorY).coerceIn(0f, edgePx) / edgePx * maxStepPx) - 1f
                dragAnchorY > bottom ->
                    ((dragAnchorY - bottom).coerceIn(0f, edgePx) / edgePx * maxStepPx) + 1f
                else -> 0f
            }
            if (step != 0f) scrollState.scrollBy(step)
            withFrameNanos { }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(TaskCardSpacing)) {
        displayed.forEach { task ->
            val isDragged = task.id == draggingId
            TaskCard(
                task = task,
                checked = state.isDone(task.id),
                meta = state.metaFor(task),
                onToggle = { onToggle(task) },
                onEdit = { onEdit(task) },
                // The card follows the finger, so it has to give back whatever
                // the auto-scroll took away.
                dragOffset = if (isDragged) dragOffset - scrolled else 0f,
                isDragging = isDragged,
                modifier = Modifier
                    .onGloballyPositioned { cardTops[task.id] = it.boundsInWindow().top }
                    .pointerInput(task.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset ->
                                draggingId = task.id
                                dragOffset = 0f
                                scrollAtDragStart = scrollState.value
                                dragAnchorY = (cardTops[task.id] ?: 0f) + offset.y
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragOffset += amount.y
                                dragAnchorY += amount.y
                            },
                            onDragEnd = {
                                val moved = tasks.toMutableList().apply {
                                    val from = indexOfFirst { it.id == task.id }
                                    if (from >= 0) add(targetIndex, removeAt(from))
                                }
                                draggingId = null
                                dragOffset = 0f
                                if (moved.map { it.id } != tasks.map { it.id }) {
                                    onReorder(moved.map { it.id })
                                }
                            },
                            onDragCancel = {
                                draggingId = null
                                dragOffset = 0f
                            },
                        )
                    },
            )
        }
    }
}

/** How close to an edge the card has to be before the list starts moving. */
private val DragEdge = 64.dp

/** The fastest the list scrolls per frame while a card is held at an edge. */
private val MaxScrollStep = 14.dp

@Composable
private fun DaySummaryRow(state: TodayUiState) {
    Text(
        text = stringResource(
            R.string.today_summary_counts,
            state.completedCount,
            state.dueCount,
        ) + " · " + streakDaysLabel(state.streak),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EmptyTasks(
    onStartWithSeven: () -> Unit,
    onAddTask: () -> Unit,
    onQuickAdd: (Task) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryPill(text = stringResource(R.string.empty_start_seven), onClick = onStartWithSeven)
            SecondaryPill(text = stringResource(R.string.empty_add_task), onClick = onAddTask)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 6.dp),
        ) {
            StarterTasks.quickAdd.forEach { task ->
                SuggestionChip(text = task.name, onClick = { onQuickAdd(task) })
            }
        }
    }
}

@Composable
private fun NothingDueToday() {
    Text(
        text = stringResource(R.string.nothing_due_today),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Start,
        modifier = Modifier.padding(vertical = 12.dp),
    )
}

@Composable
private fun PrimaryPill(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}

@Composable
private fun SecondaryPill(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}

@Composable
private fun SuggestionChip(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

private fun Greeting.textRes(): Int = when (this) {
    Greeting.MORNING -> R.string.greeting_morning
    Greeting.AFTERNOON -> R.string.greeting_afternoon
    Greeting.EVENING -> R.string.greeting_evening
    Greeting.NIGHT -> R.string.greeting_night
}

@Composable
private fun StepsCard(
    steps: Int,
    target: Int,
    fraction: Float,
    targetReached: Boolean,
    onStepsChange: (Int) -> Unit,
    onEditTarget: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                Text(
                    text = stringResource(R.string.steps_target, target),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clickable(onClick = onEditTarget)
                        .padding(4.dp),
                )
            }
            ProgressBar(fraction = fraction)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.steps_of_target, steps, target),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (targetReached) {
                    Text(
                        text = stringResource(R.string.steps_reached),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            StepsField(steps = steps, onStepsChange = onStepsChange)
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
        shape = MaterialTheme.shapes.small,
        label = { Text(stringResource(R.string.steps_value, steps)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun NoteCard(note: String, onNoteChange: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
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
                shape = MaterialTheme.shapes.small,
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
