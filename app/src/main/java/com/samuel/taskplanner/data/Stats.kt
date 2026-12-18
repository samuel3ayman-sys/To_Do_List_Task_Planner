package com.samuel.taskplanner.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DayStat(val date: LocalDate, val completed: Int, val total: Int) {
    val percent: Int get() = if (total == 0) 0 else completed * 100 / total
}

// "Total" for a day means the tasks due that day. A task without a date counts on the day it was
// completed, or on today while it is still open.
class StatsIndex(
    tasks: List<TaskEntity>,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now()
) {
    private val totals = HashMap<String, Int>()
    private val dones = HashMap<String, Int>()

    init {
        for (t in tasks) {
            val done = t.completedAt
            val key: String? = when {
                t.dueDate != null -> t.dueDate
                done != null -> Instant.ofEpochMilli(done).atZone(zone).toLocalDate().toString()
                else -> today.toString() // an open task without a date counts as today
            }
            if (key != null) {
                totals[key] = (totals[key] ?: 0) + 1
                if (done != null) dones[key] = (dones[key] ?: 0) + 1
            }
        }
    }

    fun day(date: LocalDate): DayStat {
        val key = date.toString()
        return DayStat(date, dones[key] ?: 0, totals[key] ?: 0)
    }

    // Oldest day first, ending on `end`.
    fun range(end: LocalDate, days: Int): List<DayStat> =
        (days - 1 downTo 0).map { day(end.minusDays(it.toLong())) }

    // Days in a row where every task due that day was completed.
    // Days without tasks are skipped, and an unfinished today does not break the streak.
    fun streak(today: LocalDate): Int {
        var count = 0
        var d = today
        for (i in 0 until 400) {
            val s = day(d)
            if (s.total > 0) {
                if (s.completed == s.total) {
                    count++
                } else if (i > 0) {
                    break
                }
            }
            d = d.minusDays(1)
        }
        return count
    }
}
