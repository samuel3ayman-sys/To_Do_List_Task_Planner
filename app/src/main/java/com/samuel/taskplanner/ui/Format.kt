package com.samuel.taskplanner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.TaskEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun parseDate(value: String?): LocalDate? =
    try {
        if (value == null) null else LocalDate.parse(value)
    } catch (e: Exception) {
        null
    }

fun formatTime(minutes: Int): String =
    LocalTime.of(minutes / 60, minutes % 60)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

fun isOverdue(task: TaskEntity): Boolean {
    if (task.completedAt != null) return false
    val date = parseDate(task.dueDate) ?: return false
    return date.isBefore(LocalDate.now())
}

@Composable
fun dueText(task: TaskEntity): String? {
    val date = parseDate(task.dueDate) ?: return null
    val today = LocalDate.now()
    val day = when (date) {
        today -> stringResource(R.string.today)
        today.plusDays(1) -> stringResource(R.string.tomorrow)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> date.format(DateTimeFormatter.ofPattern("d MMM"))
    }
    val minutes = task.dueMinutes
    return if (minutes != null) day + " " + formatTime(minutes) else day
}
