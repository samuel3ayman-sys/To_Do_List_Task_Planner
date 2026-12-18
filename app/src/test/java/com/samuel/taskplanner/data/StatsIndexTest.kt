package com.samuel.taskplanner.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsIndexTest {
    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.parse("2026-12-12")

    private fun at(date: String): Long =
        LocalDate.parse(date).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun index(tasks: List<TaskEntity>, now: LocalDate = today) = StatsIndex(tasks, zone, now)

    @Test
    fun totalIsTheTasksDueThatDay() {
        val idx = index(
            listOf(
                TaskEntity(title = "a", dueDate = "2026-12-10", completedAt = at("2026-12-10")),
                TaskEntity(title = "b", dueDate = "2026-12-10", completedAt = at("2026-12-12")),
                TaskEntity(title = "c", dueDate = "2026-12-10")
            )
        )
        val day = idx.day(LocalDate.parse("2026-12-10"))
        assertEquals(2, day.completed)
        assertEquals(3, day.total)
        assertEquals(66, day.percent)
    }

    @Test
    fun taskWithoutDateCountsOnTheDayItWasCompleted() {
        val idx = index(listOf(TaskEntity(title = "d", dueDate = null, completedAt = at("2026-12-11"))))
        val day = idx.day(LocalDate.parse("2026-12-11"))
        assertEquals(1, day.completed)
        assertEquals(1, day.total)
        assertEquals(100, day.percent)
    }

    @Test
    fun openTaskWithoutDateCountsAsTodayAndLowersThePercentage() {
        val idx = index(
            listOf(
                TaskEntity(title = "done", dueDate = "2026-12-12", completedAt = at("2026-12-12")),
                TaskEntity(title = "open, no date", dueDate = null)
            )
        )
        val day = idx.day(today)
        assertEquals(1, day.completed)
        assertEquals(2, day.total)
        assertEquals(50, day.percent)
    }

    @Test
    fun anOpenTaskDueTodayKeepsThePercentageBelowHundred() {
        val idx = index(
            listOf(
                TaskEntity(title = "done", dueDate = "2026-12-12", completedAt = at("2026-12-12")),
                TaskEntity(title = "open", dueDate = "2026-12-12")
            )
        )
        assertTrue(idx.day(today).percent < 100)
    }

    @Test
    fun emptyDayHasZeroPercent() {
        val day = index(emptyList()).day(LocalDate.parse("2026-12-01"))
        assertEquals(0, day.total)
        assertEquals(0, day.percent)
    }

    @Test
    fun rangeIsOldestFirstAndEndsOnTheGivenDay() {
        val r = index(emptyList()).range(today, 7)
        assertEquals(7, r.size)
        assertEquals(LocalDate.parse("2026-12-06"), r.first().date)
        assertEquals(today, r.last().date)
    }

    @Test
    fun streakStopsAtAnUnfinishedPastDay() {
        val idx = index(
            listOf(
                TaskEntity(title = "a", dueDate = "2026-12-10"),
                TaskEntity(title = "f", dueDate = "2026-12-11", completedAt = at("2026-12-11")),
                TaskEntity(title = "g", dueDate = "2026-12-12", completedAt = at("2026-12-12"))
            )
        )
        assertEquals(2, idx.streak(today))
    }

    @Test
    fun unfinishedTodayDoesNotBreakTheStreak() {
        val tomorrow = LocalDate.parse("2026-12-13")
        val idx = index(
            listOf(
                TaskEntity(title = "f", dueDate = "2026-12-11", completedAt = at("2026-12-11")),
                TaskEntity(title = "g", dueDate = "2026-12-12", completedAt = at("2026-12-12")),
                TaskEntity(title = "h", dueDate = "2026-12-13")
            ),
            tomorrow
        )
        assertEquals(2, idx.streak(tomorrow))
    }
}
