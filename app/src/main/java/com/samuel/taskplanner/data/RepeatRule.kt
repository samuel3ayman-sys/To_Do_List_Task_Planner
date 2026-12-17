package com.samuel.taskplanner.data

import java.time.LocalDate

object RepeatRule {
    // Next date after the task's due date, never in the past.
    fun nextDate(task: TaskEntity, today: LocalDate = LocalDate.now()): LocalDate {
        val base = try {
            if (task.dueDate != null) LocalDate.parse(task.dueDate) else today
        } catch (e: Exception) {
            today
        }

        fun step(d: LocalDate): LocalDate = when (task.repeatType) {
            1 -> d.plusDays(1)
            5 -> d.plusDays(task.repeatInterval.coerceAtLeast(1).toLong())
            2 -> {
                val mask = if (task.repeatDays == 0) 1 shl (d.dayOfWeek.value - 1) else task.repeatDays
                var n = d.plusDays(1)
                var guard = 0
                while (((mask shr (n.dayOfWeek.value - 1)) and 1) == 0 && guard < 14) {
                    n = n.plusDays(1)
                    guard++
                }
                n
            }
            3 -> d.plusMonths(1)
            4 -> d.plusYears(1)
            else -> d.plusDays(1)
        }

        var next = step(base)
        var guard = 0
        while (next.isBefore(today) && guard < 1000) {
            next = step(next)
            guard++
        }
        return next
    }
}
