package com.moustafa.taskiz.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.moustafa.taskiz.R
import com.moustafa.taskiz.domain.TaskIcons

/** Maps a stored icon key to the drawable that draws it. */
@DrawableRes
fun iconResFor(key: String): Int = when (TaskIcons.normalize(key)) {
    "fitness" -> R.drawable.ic_habit_fitness
    "run" -> R.drawable.ic_habit_run
    "water" -> R.drawable.ic_habit_water
    "food" -> R.drawable.ic_habit_food
    "sugar" -> R.drawable.ic_habit_sugar
    "no_food" -> R.drawable.ic_habit_no_food
    "sleep" -> R.drawable.ic_habit_sleep
    "sunrise" -> R.drawable.ic_habit_sunrise
    "sun" -> R.drawable.ic_habit_sun
    "prayer" -> R.drawable.ic_habit_prayer
    "book" -> R.drawable.ic_habit_book
    "pen" -> R.drawable.ic_habit_pen
    "code" -> R.drawable.ic_habit_code
    "work" -> R.drawable.ic_habit_work
    "money" -> R.drawable.ic_habit_money
    "target" -> R.drawable.ic_habit_target
    "heart" -> R.drawable.ic_habit_heart
    "music" -> R.drawable.ic_habit_music
    "phone" -> R.drawable.ic_habit_phone
    else -> R.drawable.ic_habit_star
}

fun colorFor(argb: Int): Color = Color(argb)
