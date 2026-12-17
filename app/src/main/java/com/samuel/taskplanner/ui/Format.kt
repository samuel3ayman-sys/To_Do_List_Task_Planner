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

@Composable
fun offsetLabel(minutes: Int): String = when (minutes) {
    0 -> stringResource(R.string.offset_at_time)
    10 -> stringResource(R.string.offset_10)
    60 -> stringResource(R.string.offset_60)
    1440 -> stringResource(R.string.offset_1440)
    else -> stringResource(R.string.offset_at_time)
}

@Composable
fun weekdayShort(dayOfWeekValue: Int): String =
    java.time.DayOfWeek.of(dayOfWeekValue)
        .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())

@Composable
fun repeatText(task: TaskEntity): String? = when (task.repeatType) {
    1 -> stringResource(R.string.repeat_daily)
    2 -> {
        val days = (1..7).filter { ((task.repeatDays shr (it - 1)) and 1) == 1 }
        if (days.isEmpty()) {
            stringResource(R.string.repeat_weekly)
        } else {
            stringResource(R.string.repeat_weekly) + ": " + days.joinToString(" ") { weekdayShort(it) }
        }
    }
    3 -> stringResource(R.string.repeat_monthly)
    4 -> stringResource(R.string.repeat_yearly)
    5 -> stringResource(R.string.repeat_every_n, task.repeatInterval)
    else -> null
}

@Composable
fun reminderText(task: TaskEntity): String? {
    if (task.reminderMode == 0 || task.dueDate == null) return null
    val kind = if (task.reminderMode == 2) {
        stringResource(R.string.reminder_alarm)
    } else {
        stringResource(R.string.reminder_notification)
    }
    return kind + ", " + offsetLabel(task.reminderOffset)
}
