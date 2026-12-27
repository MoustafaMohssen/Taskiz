package com.moustafa.routinetracker.domain.model

/**
 * The seven things tracked every day. The order here is the order shown in the UI.
 *
 * The two food items are framed as rules, so checking one means "I stuck to the rule",
 * which keeps "checked" always meaning "did it right" across the whole screen.
 */
enum class Habit {
    EXERCISE,
    PROJECT,
    STUDY,
    JOB_APPLICATIONS,
    NO_UNHEALTHY_FOOD,
    SUGAR_IN_WINDOW,
    FAJR_WAKE,
}
