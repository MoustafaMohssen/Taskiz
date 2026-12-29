package com.moustafa.taskiz.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.moustafa.taskiz.R
import com.moustafa.taskiz.domain.ArabicPlural
import com.moustafa.taskiz.domain.ArabicPlurals

/**
 * The Arabic wordings that change with a number, chosen by the app's own rule
 * instead of the phone's locale.
 */
@Composable
fun streakDaysLabel(days: Int): String = when (ArabicPlurals.of(days)) {
    ArabicPlural.ONE -> stringResource(R.string.streak_one, days)
    ArabicPlural.TWO -> stringResource(R.string.streak_two)
    ArabicPlural.FEW -> stringResource(R.string.streak_few, days)
    else -> stringResource(R.string.streak_many, days)
}

@Composable
fun consistencyLabel(completed: Int, considered: Int): String =
    when (ArabicPlurals.of(considered)) {
        ArabicPlural.ONE -> stringResource(R.string.consistency_one, completed)
        ArabicPlural.TWO -> stringResource(R.string.consistency_two, completed)
        ArabicPlural.FEW -> stringResource(R.string.consistency_few, completed, considered)
        else -> stringResource(R.string.consistency_many, completed, considered)
    }

/**
 * The unit under the month's completed-days figure, in the plural the number
 * asks for: 3 أيام كاملة, 14 يوم كامل.
 */
@Composable
fun daysCompletedLabel(days: Int): String = when (ArabicPlurals.of(days)) {
    ArabicPlural.ONE -> stringResource(R.string.history_days_one)
    ArabicPlural.TWO -> stringResource(R.string.history_days_two)
    ArabicPlural.FEW -> stringResource(R.string.history_days_few)
    else -> stringResource(R.string.history_days_many)
}

@Composable
fun scheduleTimesLabel(times: Int): String = when (ArabicPlurals.of(times)) {
    ArabicPlural.ONE -> stringResource(R.string.schedule_times_one)
    ArabicPlural.TWO -> stringResource(R.string.schedule_times_two)
    ArabicPlural.FEW -> stringResource(R.string.schedule_times_few, times)
    else -> stringResource(R.string.schedule_times_many, times)
}
