package com.moustafa.taskiz.domain

/**
 * The icon set offered in the task editor. Keys are stored in the database as
 * strings, so a key never changes once shipped; a missing key falls back to the
 * star rather than crashing on a row written by an older build.
 */
object TaskIcons {

    const val DEFAULT: String = "star"

    val keys: List<String> = listOf(
        "star",
        "fitness",
        "run",
        "water",
        "food",
        "sugar",
        "no_food",
        "sleep",
        "sunrise",
        "sun",
        "prayer",
        "book",
        "pen",
        "code",
        "work",
        "money",
        "target",
        "heart",
        "music",
        "phone",
    )

    fun normalize(key: String?): String = if (key in keys) key!! else DEFAULT
}
