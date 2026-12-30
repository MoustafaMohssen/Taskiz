package com.moustafa.taskiz.domain

/**
 * The six colours a task can take. They only ever tint the task's own icon, so
 * the list stays calm and the single app accent keeps meaning "done".
 */
object TaskColors {

    /** The teal the app is built on. */
    const val DEFAULT_ARGB: Int = 0xFF14606F.toInt()

    val presets: List<Int> = listOf(
        0xFF14606F.toInt(),
        0xFF2F5DA8.toInt(),
        0xFF6A4C93.toInt(),
        0xFF2E7D5B.toInt(),
        0xFFC67A21.toInt(),
        0xFFB3453F.toInt(),
    )

    fun normalize(argb: Int): Int = if (argb in presets) argb else DEFAULT_ARGB
}
