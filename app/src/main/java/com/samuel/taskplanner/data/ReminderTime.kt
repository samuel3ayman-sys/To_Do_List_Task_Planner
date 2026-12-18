package com.samuel.taskplanner.data

import java.time.LocalDate
import java.time.ZoneId

object ReminderTime {
    private const val DEFAULT_MINUTES = 9 * 60

    // When a task's reminder should fire (milliseconds), or null if the task has no date.
    // A task with a date but no time counts from 9:00 AM.
    fun triggerTime(task: TaskEntity, zone: ZoneId = ZoneId.systemDefault()): Long? {
        val parsed: LocalDate? = try {
            if (task.dueDate != null) LocalDate.parse(task.dueDate) else null
        } catch (e: Exception) {
            null
        }
        val date = parsed ?: return null
        val minutes = task.dueMinutes ?: DEFAULT_MINUTES
        val moment = date.atTime(minutes / 60, minutes % 60).minusMinutes(task.reminderOffset.toLong())
        return moment.atZone(zone).toInstant().toEpochMilli()
    }
}
