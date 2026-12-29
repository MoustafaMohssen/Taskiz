package com.moustafa.taskiz.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moustafa.taskiz.domain.model.DayBar

/**
 * Seven columns, one per day, oldest on the leading edge. Today is the only
 * column in full accent, and a skipped day is drawn as an empty outline rather
 * than a zero bar, so a day off never reads as a failure on the chart.
 */
@Composable
fun WeekChart(
    bars: List<DayBar>,
    description: String,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = accent.copy(alpha = 0.22f)
    val skippedLine = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                val height = if (bar.isSkipped) {
                    104.dp
                } else {
                    (104.dp * (bar.percent.coerceIn(0, 100) / 100f)).coerceAtLeast(5.dp)
                }
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(height)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (bar.isSkipped) {
                                Modifier
                                    .background(skippedLine.copy(alpha = 0.08f))
                                    .border(1.dp, skippedLine, RoundedCornerShape(8.dp))
                            } else {
                                Modifier.background(if (bar.isToday) accent else muted)
                            },
                        ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = bar.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (bar.isToday) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
