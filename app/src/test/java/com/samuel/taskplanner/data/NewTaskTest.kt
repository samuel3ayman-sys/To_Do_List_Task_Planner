package com.samuel.taskplanner.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class NewTaskTest {
    private val today = LocalDate.parse("2026-12-17")

    @Test
    fun aTaskWithoutADateGetsToday() {
        assertEquals("2026-12-17", NewTask.dueDate(null, today))
    }

    @Test
    fun aChosenDateIsKept() {
        assertEquals("2026-12-25", NewTask.dueDate("2026-12-25", today))
    }
}
