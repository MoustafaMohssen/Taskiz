package com.moustafa.taskiz.domain

import com.moustafa.taskiz.domain.model.Task

/**
 * The seven habits the app was originally built around, kept only as
 * suggestions. They are written to the database once, on first run, if the user
 * accepts them; from then on they are ordinary tasks.
 */
object StarterTasks {

    val all: List<Task> = listOf(
        Task(name = "التمرين", iconKey = "fitness", colorArgb = 0xFF14606F.toInt()),
        Task(name = "القراءة", iconKey = "book", colorArgb = 0xFF6A4C93.toInt()),
        Task(name = "العمل", iconKey = "work", colorArgb = 0xFF2E7D5B.toInt()),
        Task(name = "ممنوع أكل غير صحي", iconKey = "no_food", colorArgb = 0xFFB3453F.toInt()),
        Task(name = "ممنوع سكريات", iconKey = "sugar", colorArgb = 0xFFC67A21.toInt()),
        Task(name = "الاستيقاظ مبكراََ", iconKey = "sunrise", colorArgb = 0xFF4A5568.toInt()),
    )

    /** The three chips offered on the empty state. */
    val quickAdd: List<Task> = listOf(
        Task(name = "تمرين", iconKey = "fitness", colorArgb = 0xFF14606F.toInt()),
        Task(name = "قراءة", iconKey = "book", colorArgb = 0xFF6A4C93.toInt()),
        Task(name = "نوم بدري", iconKey = "sleep", colorArgb = 0xFF2F5DA8.toInt()),
    )
}
