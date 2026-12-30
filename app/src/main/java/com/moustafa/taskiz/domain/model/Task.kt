package com.moustafa.taskiz.domain.model

import com.moustafa.taskiz.domain.TaskColors
import com.moustafa.taskiz.domain.TaskIcons
import java.time.LocalTime

/**
 * One thing the user tracks. Nothing about the list is fixed any more: the seven
 * starter habits are written into the database on first run and can be renamed,
 * recoloured, reordered or deleted like any other task.
 *
 * [position] is the only ordering the app uses, so a reorder is a rewrite of a
 * few integers and never a re-sort of the list by name.
 */
data class Task(
    val id: Long = NEW,
    val name: String,
    val iconKey: String = TaskIcons.DEFAULT,
    val colorArgb: Int = TaskColors.DEFAULT_ARGB,
    val note: String = "",
    val position: Int = 0,
    val schedule: Schedule = Schedule.Daily,
    /**
     * The time the user wants to be reminded, or null for no reminder. Only a
     * time of day is stored: which day it fires on comes from the schedule, so
     * the two can never disagree.
     */
    val reminder: LocalTime? = null,
    val createdAt: Long = 0L,
    val deletedAt: Long? = null,
) {
    /** Deleted tasks are kept so the days they were part of still read correctly. */
    val isActive: Boolean get() = deletedAt == null

    companion object {
        const val NEW: Long = 0L
    }
}
