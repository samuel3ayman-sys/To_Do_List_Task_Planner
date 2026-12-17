package com.samuel.taskplanner.reminders

import com.samuel.taskplanner.settings.AppSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.samuel.taskplanner.data.AppDatabase
import com.samuel.taskplanner.data.TaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Fires when a reminder time arrives.
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L)
        val mode = intent.getIntExtra(ReminderScheduler.EXTRA_MODE, 1)
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task: TaskEntity? = if (taskId < 0) {
                    TaskEntity(id = taskId, title = "Test", emoji = "\u23F0")
                } else {
                    AppDatabase.get(appContext).dao().getTask(taskId)
                }
                if (task != null && task.completedAt == null) {
                    Notifications.ensureChannels(appContext)
                    if (mode == 2) startAlarm(appContext, task) else Notifications.postReminder(appContext, task)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun startAlarm(context: Context, task: TaskEntity) {
        val sound = task.alarmSound ?: AppSettings.get(context).alarmSound.takeIf { it.isNotEmpty() }
        val service = Intent(context, AlarmService::class.java)
            .putExtra(ReminderScheduler.EXTRA_TASK_ID, task.id)
            .putExtra(Notifications.EXTRA_TITLE, task.title)
            .putExtra(Notifications.EXTRA_EMOJI, task.emoji)
            .putExtra(Notifications.EXTRA_SOUND, sound)
        try {
            ContextCompat.startForegroundService(context, service)
        } catch (e: Exception) {
            // The system refused to start the service: let the notification ring instead.
            Notifications.postAlarmFallback(context, task.id, task.title, task.emoji, sound)
        }
    }
}

// Buttons on the reminder and alarm notifications and on the alarm screen.
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L)
        val mode = intent.getIntExtra(ReminderScheduler.EXTRA_MODE, 1)
        val minutes = intent.getIntExtra(Notifications.EXTRA_MINUTES, 10)
        val action = intent.action
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appContext.stopService(Intent(appContext, AlarmService::class.java))
                Notifications.cancel(appContext, taskId)
                when (action) {
                    Notifications.ACTION_DONE -> {
                        if (taskId > 0) {
                            com.samuel.taskplanner.data.TaskActions.complete(appContext, taskId)
                            com.samuel.taskplanner.widget.TaskWidgetProvider.refresh(appContext)
                        }
                    }
                    Notifications.ACTION_SNOOZE -> ReminderScheduler.scheduleSnooze(appContext, taskId, mode, minutes)
                    else -> {}
                }
            } finally {
                pending.finish()
            }
        }
    }
}

// Puts the alarms back after a restart, an app update or a time change.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.rescheduleAll(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
