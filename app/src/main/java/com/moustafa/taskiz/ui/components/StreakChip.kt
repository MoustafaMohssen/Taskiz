package com.moustafa.taskiz.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moustafa.taskiz.R
import com.moustafa.taskiz.ui.streakDaysLabel
import com.moustafa.taskiz.ui.theme.Flame

/** The streak, as a small pill with a flame. Reads as a badge, not a button. */
@Composable
fun StreakChip(
    streak: Int,
    modifier: Modifier = Modifier,
) {
    val hasStreak = streak > 0
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (hasStreak) {
            Flame.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_flame),
                contentDescription = null,
                tint = if (hasStreak) Flame else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (hasStreak) {
                    streakDaysLabel(streak)
                } else {
                    stringResource(R.string.streak_none_short)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (hasStreak) Flame else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
