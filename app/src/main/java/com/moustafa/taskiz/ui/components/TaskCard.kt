package com.moustafa.taskiz.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moustafa.taskiz.R
import com.moustafa.taskiz.domain.model.Task
import com.moustafa.taskiz.ui.colorFor
import com.moustafa.taskiz.ui.iconResFor

/** The height the list lays out against, so a drag can be turned into an index. */
val TaskCardHeight = 76.dp
val TaskCardSpacing = 8.dp

/**
 * One task: a 44dp icon tile in the task's own colour, its name, one meta line,
 * and a check at the end.
 *
 * Tapping the card ticks it, tapping the icon opens the editor, the ⋮ menu on
 * the card edits or deletes it, and holding the card lifts it for a reorder.
 * The menu exists because a delete that only lives inside the editor is a delete
 * the user cannot find: he said there was no way to remove a task at all. Colour is identity, so the card itself stays
 * neutral and only the icon carries the task's colour; the done state then reads
 * as one clear change instead of competing with six other tints.
 */
@Composable
fun TaskCard(
    task: Task,
    checked: Boolean,
    meta: String,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    offsetY: Float = 0f,
    isDragging: Boolean = false,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked) {
            scale.animateTo(
                targetValue = 1.04f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
            )
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val container by animateColorAsState(
        targetValue = if (checked) accent.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(durationMillis = 180),
        label = "taskContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) accent.copy(alpha = 0.26f) else accent.copy(alpha = 0.14f),
        animationSpec = tween(durationMillis = 180),
        label = "taskBorder",
    )
    val titleColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 180),
        label = "taskTitle",
    )
    val taskColor = colorFor(task.colorArgb)
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(TaskCardHeight)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                translationY = offsetY
                shadowElevation = if (isDragging) 12f else 0f
            }
            .clip(shape)
            .background(container)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
                onClickLabel = stringResource(R.string.task_toggle_label, task.name),
                onClick = onToggle,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(taskColor.copy(alpha = 0.14f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = stringResource(R.string.task_edit_label, task.name),
                    onClick = onEdit,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconResFor(task.iconKey)),
                contentDescription = null,
                tint = taskColor,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = task.name,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        CheckBadge(checked = checked)

        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.task_menu),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.task_menu_edit)) },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.task_menu_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun CheckBadge(checked: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    // Started at its current value rather than at zero, so an already-ticked
    // task draws its check on the first frame instead of animating in from
    // nothing every time the list is re-created.
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked) {
        progress.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = tween(durationMillis = 140),
        )
    }
    val fill by animateColorAsState(
        targetValue = if (checked) accent else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "checkFill",
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .drawWithContent {
                drawCircle(color = fill)
                drawCircle(
                    color = if (checked) accent else accent.copy(alpha = 0.25f),
                    style = Stroke(width = 2.dp.toPx()),
                )
                if (progress.value > 0f) {
                    val w = size.width
                    val start = androidx.compose.ui.geometry.Offset(w * 0.30f, w * 0.52f)
                    val mid = androidx.compose.ui.geometry.Offset(w * 0.44f, w * 0.66f)
                    val end = androidx.compose.ui.geometry.Offset(w * 0.72f, w * 0.36f)
                    val firstLeg = 0.45f
                    if (progress.value <= firstLeg) {
                        val t = progress.value / firstLeg
                        drawLine(
                            color = Color.White,
                            start = start,
                            end = androidx.compose.ui.geometry.Offset(
                                start.x + (mid.x - start.x) * t,
                                start.y + (mid.y - start.y) * t,
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    } else {
                        val t = (progress.value - firstLeg) / (1f - firstLeg)
                        drawLine(Color.White, start, mid, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(
                            color = Color.White,
                            start = mid,
                            end = androidx.compose.ui.geometry.Offset(
                                mid.x + (end.x - mid.x) * t,
                                mid.y + (end.y - mid.y) * t,
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                drawContent()
            },
        contentAlignment = Alignment.Center,
    ) {
    }
}

/** A quiet placeholder used while the first list is still loading. */
@Composable
fun TaskCardSkeleton(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TaskCardHeight)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
            .fillMaxSize(),
    )
}
