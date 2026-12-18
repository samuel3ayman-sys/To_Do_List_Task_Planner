package com.samuel.taskplanner.data

import java.time.LocalDate

object NewTask {
    // A new task without a chosen date gets today's date.
    fun dueDate(chosen: String?, today: LocalDate = LocalDate.now()): String = chosen ?: today.toString()
}
