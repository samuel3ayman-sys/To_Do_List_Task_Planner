package com.samuel.taskplanner.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ReminderTimeTest {
    private val utc = ZoneId.of("UTC")

    private fun millis(iso: String): Long = Instant.parse(iso).toEpochMilli()

    @Test
    fun usesDateTimeAndOffset() {
        val task = TaskEntity(title = "x", dueDate = "2026-12-20", dueMinutes = 10 * 60, reminderOffset = 10)
        assertEquals(millis("2026-12-20T09:50:00Z"), ReminderTime.triggerTime(task, utc))
    }

    @Test
    fun withoutATimeItCountsFromNineInTheMorning() {
        val task = TaskEntity(title = "x", dueDate = "2026-12-20")
        assertEquals(millis("2026-12-20T09:00:00Z"), ReminderTime.triggerTime(task, utc))
    }

    @Test
    fun oneDayBefore() {
        val task = TaskEntity(title = "x", dueDate = "2026-12-20", dueMinutes = 8 * 60, reminderOffset = 1440)
        assertEquals(millis("2026-12-19T08:00:00Z"), ReminderTime.triggerTime(task, utc))
    }

    @Test
    fun noDateMeansNoReminderTime() {
        assertNull(ReminderTime.triggerTime(TaskEntity(title = "x"), utc))
    }

    @Test
    fun brokenDateMeansNoReminderTime() {
        assertNull(ReminderTime.triggerTime(TaskEntity(title = "x", dueDate = "not a date"), utc))
    }
}
