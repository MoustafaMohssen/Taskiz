package com.moustafa.taskiz.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moustafa.taskiz.R
import com.moustafa.taskiz.domain.MonthCell
import com.moustafa.taskiz.domain.MonthDayState
import com.moustafa.taskiz.domain.MonthGrid
import com.moustafa.taskiz.ui.MonthText
import com.moustafa.taskiz.ui.daysCompletedLabel

/**
 * The month at a glance: a grid of days, filled where the day was kept, tinted
 * where it was partly kept, outlined in grey where the user took the day off,
 * and blank where the day has not happened yet.
 *
 * The three figures under the grid are the ones the study asks for: the best
 * streak the app has seen, the completion inside this month, and how many whole
 * days it holds.
 */
@Composable
fun MonthCalendarCard(
    grid: MonthGrid,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    canGoForward: Boolean = true,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MonthHeader(
                title = MonthText.title(grid.month),
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                canGoForward = canGoForward,
            )
            WeekdayHeader()
            MonthCells(grid = grid)
            MonthFigures(grid = grid)
        }
    }
}

@Composable
private fun MonthHeader(
    title: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    canGoForward: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // In a right-to-left layout the start of the row is the right edge, so
        // the arrow that goes back a month sits there and points right.
        MonthArrow(
            icon = Icons.Filled.KeyboardArrowRight,
            description = stringResource(R.string.history_month_previous),
            enabled = true,
            onClick = onPreviousMonth,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        MonthArrow(
            icon = Icons.Filled.KeyboardArrowLeft,
            description = stringResource(R.string.history_month_next),
            enabled = canGoForward,
            onClick = onNextMonth,
        )
    }
}

@Composable
private fun MonthArrow(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun WeekdayHeader() {
    Row(modifier = Modifier.fillMaxWidth()) {
        MonthText.weekdayLetters().forEach { letter ->
            Text(
                text = letter,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthCells(grid: MonthGrid) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        grid.weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    DayCell(cell = cell, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DayCell(cell: MonthCell, modifier: Modifier = Modifier) {
    if (cell.state == MonthDayState.BLANK) {
        Box(modifier = modifier.height(38.dp))
        return
    }

    val accent = MaterialTheme.colorScheme.primary
    val fill = when (cell.state) {
        MonthDayState.COMPLETE -> accent
        MonthDayState.PARTIAL -> accent.copy(alpha = 0.22f)
        else -> Color.Transparent
    }
    val textColor = when (cell.state) {
        MonthDayState.COMPLETE -> MaterialTheme.colorScheme.onPrimary
        MonthDayState.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
        MonthDayState.FUTURE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val ring = when {
        cell.isToday -> Modifier.border(2.dp, accent, CircleShape)
        cell.state == MonthDayState.SKIPPED ->
            Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f), CircleShape)
        else -> Modifier
    }

    Box(
        modifier = modifier.height(38.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(fill, CircleShape)
                .then(ring),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = cell.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor,
            )
        }
    }
}

@Composable
private fun MonthFigures(grid: MonthGrid) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Figure(
            value = grid.summary.bestStreak.toString(),
            label = stringResource(R.string.history_best_streak),
        )
        Figure(
            value = stringResource(
                R.string.history_period_value,
                grid.summary.periodCompleted,
                grid.summary.periodConsidered,
            ),
            label = stringResource(R.string.history_period),
        )
        // The unit follows the number, the way Arabic asks: 3 أيام, 14 يوم.
        Figure(
            value = grid.summary.completedDays.toString(),
            label = daysCompletedLabel(grid.summary.completedDays),
        )
    }
}

@Composable
private fun Figure(value: String, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
