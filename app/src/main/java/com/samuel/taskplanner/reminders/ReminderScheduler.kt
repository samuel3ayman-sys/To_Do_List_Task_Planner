package com.samuel.taskplanner.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.samuel.taskplanner.MainActivity
import com.samuel.taskplanner.data.AppDatabase
import com.samuel.taskplanner.data.TaskEntity
import java.time.LocalDate
import java.time.ZoneId

object ReminderScheduler {
    const val ACTION_FIRE = "com.samuel.taskplanner.ACTION_FIRE"
    const val EXTRA_TASK_ID = "task_id"
    const val EXTRA_MODE = "mode"

    private const val SNOOZE_CODE_OFFSET = 1_000_000
    private const val TEST_TASK_ID = -1L

    private fun alarmManager(context: Context): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun code(taskId: Long): Int = (taskId % 500_000).toInt()

    private fun fireIntent(context: Context, taskId: Long, mode: Int): Intent =
        Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_TASK_ID, taskId)
            .putExtra(EXTRA_MODE, mode)

    private fun firePending(context: Context, requestCode: Int, taskId: Long, mode: Int, create: Boolean): PendingIntent? {
        val flags = PendingIntent.FLAG_IMMUTABLE or
            (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
        return PendingIntent.getBroadcast(context, requestCode, fireIntent(context, taskId, mode), flags)
    }

    // When the reminder should fire, or null if the task has no date.
    fun triggerTime(task: TaskEntity): Long? {
        val parsed: LocalDate? = try {
            if (task.dueDate != null) LocalDate.parse(task.dueDate) else null
        } catch (e: Exception) {
            null
        }
        val date = parsed ?: return null
        val minutes = task.dueMinutes ?: (9 * 60)
        val moment = date.atTime(minutes / 60, minutes % 60).minusMinutes(task.reminderOffset.toLong())
        return moment.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun schedule(context: Context, task: TaskEntity) {
        cancel(context, task.id)
        if (task.completedAt != null || task.reminderMode == 0) return
        val at = triggerTime(task) ?: return
        if (at <= System.currentTimeMillis()) return
        setAlarm(context, code(task.id), task.id, task.reminderMode, at)
    }

    fun cancel(context: Context, taskId: Long) {
        val am = alarmManager(context)
        listOf(code(taskId), code(taskId) + SNOOZE_CODE_OFFSET).forEach { c ->
            firePending(context, c, taskId, 1, false)?.let {
                am.cancel(it)
                it.cancel()
            }
        }
    }

    fun scheduleSnooze(context: Context, taskId: Long, mode: Int, minutes: Int) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        setAlarm(context, code(taskId) + SNOOZE_CODE_OFFSET, taskId, mode, at)
    }

    fun scheduleTest(context: Context, mode: Int) {
        val at = System.currentTimeMillis() + 10_000L
        setAlarm(context, code(TEST_TASK_ID) + SNOOZE_CODE_OFFSET, TEST_TASK_ID, mode, at)
    }

    suspend fun rescheduleAll(context: Context) {
        val tasks = AppDatabase.get(context).dao().getOpenReminderTasks()
        tasks.forEach { schedule(context, it) }
    }

    private fun setAlarm(context: Context, requestCode: Int, taskId: Long, mode: Int, at: Long) {
        val am = alarmManager(context)
        val pending = firePending(context, requestCode, taskId, mode, true) ?: return
        try {
            if (mode == 2) {
                val show = PendingIntent.getActivity(
                    context,
                    requestCode,
                    Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TASK, taskId),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pending)
            } else if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }
}
