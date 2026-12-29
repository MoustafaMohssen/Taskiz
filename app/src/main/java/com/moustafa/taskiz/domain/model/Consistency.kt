package com.moustafa.taskiz.domain.model

/**
 * "22 من آخر 30 يوم": the forgiving number next to the streak. Skipped days are
 * taken out of the window instead of being counted against the user.
 */
data class Consistency(
    val completed: Int,
    val considered: Int,
) {
    val percent: Int
        get() = if (considered <= 0) 0 else Math.round(completed.toDouble() / considered * 100).toInt()
}
