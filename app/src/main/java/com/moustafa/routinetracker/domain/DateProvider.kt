package com.moustafa.routinetracker.domain

import java.time.LocalDate

/** Today's date, behind an interface so tests can pin it. */
fun interface DateProvider {
    fun today(): LocalDate
}

class SystemDateProvider : DateProvider {
    override fun today(): LocalDate = LocalDate.now()
}
