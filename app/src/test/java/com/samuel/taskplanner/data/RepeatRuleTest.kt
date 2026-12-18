package com.samuel.taskplanner.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RepeatRuleTest {
    private val today = LocalDate.parse("2026-12-16") // a Wednesday

    private fun next(task: TaskEntity, now: LocalDate = today): String = RepeatRule.nextDate(task, now).toString()

    @Test
    fun dailyDueTodayGoesToTomorrow() {
        assertEquals("2026-12-17", next(TaskEntity(title = "x", dueDate = "2026-12-16", repeatType = 1)))
    }

    @Test
    fun dailyOverdueCatchesUpInsteadOfCreatingPastTasks() {
        assertEquals("2026-12-16", next(TaskEntity(title = "x", dueDate = "2026-12-11", repeatType = 1)))
    }

    @Test
    fun everyThreeDays() {
        assertEquals(
            "2026-12-19",
            next(TaskEntity(title = "x", dueDate = "2026-12-16", repeatType = 5, repeatInterval = 3))
        )
    }

    @Test
    fun monthlyKeepsTheDayOfMonth() {
        assertEquals("2027-01-16", next(TaskEntity(title = "x", dueDate = "2026-12-16", repeatType = 3)))
    }

    @Test
    fun monthlyClampsToTheEndOfShortMonths() {
        assertEquals("2027-02-28", next(TaskEntity(title = "x", dueDate = "2027-01-31", repeatType = 3), LocalDate.parse("2027-01-31")))
    }

    @Test
    fun yearly() {
        assertEquals("2027-12-16", next(TaskEntity(title = "x", dueDate = "2026-12-16", repeatType = 4)))
    }

    @Test
    fun weeklyOnMondayAndFridayFromWednesdayGoesToFriday() {
        val mask = (1 shl 0) or (1 shl 4)
        assertEquals("2026-12-18", next(TaskEntity(title = "x", dueDate = "2026-12-16", repeatType = 2, repeatDays = mask)))
    }

    @Test
    fun weeklyOnMondayAndFridayFromFridayGoesToMonday() {
        val mask = (1 shl 0) or (1 shl 4)
        val friday = LocalDate.parse("2026-12-18")
        assertEquals(
            "2026-12-21",
            next(TaskEntity(title = "x", dueDate = "2026-12-18", repeatType = 2, repeatDays = mask), friday)
        )
    }

    @Test
    fun weeklyWithoutDaysRepeatsEverySevenDays() {
        assertEquals("2026-12-23", next(TaskEntity(title = "x", dueDate = "2026-12-16", repeatType = 2, repeatDays = 0)))
    }

    @Test
    fun taskWithoutDateStartsFromToday() {
        assertEquals("2026-12-17", next(TaskEntity(title = "x", dueDate = null, repeatType = 1)))
    }
}
