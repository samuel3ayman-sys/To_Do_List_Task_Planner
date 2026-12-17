package com.samuel.taskplanner.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.samuel.taskplanner.MainActivity
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.TaskEntity
import com.samuel.taskplanner.settings.LocaleHelper

object Notifications {
    const val CH_REMINDERS = "reminders"
    const val CH_ALARM = "alarm_ringing"
    const val CH_ALARM_FALLBACK = "alarm_fallback"

    const val ACTION_DONE = "com.samuel.taskplanner.ACTION_DONE"
    const val ACTION_SNOOZE = "com.samuel.taskplanner.ACTION_SNOOZE"
    const val ACTION_DISMISS = "com.samuel.taskplanner.ACTION_DISMISS"
    const val ACTION_ALARM_STOPPED = "com.samuel.taskplanner.ACTION_ALARM_STOPPED"

    const val EXTRA_MINUTES = "minutes"
    const val EXTRA_TITLE = "title"
    const val EXTRA_EMOJI = "emoji"
    const val EXTRA_SOUND = "sound"

    const val ALARM_NOTIFICATION_ID = 7001

    fun reminderNotificationId(taskId: Long): Int = 10_000 + (taskId % 100_000).toInt()

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminders = NotificationChannel(
            CH_REMINDERS,
            LocaleHelper.wrap(context).getString(R.string.channel_reminders),
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(reminders)

        val ringing = NotificationChannel(
            CH_ALARM,
            LocaleHelper.wrap(context).getString(R.string.channel_alarm),
            NotificationManager.IMPORTANCE_HIGH
        )
        ringing.setSound(null, null)
        ringing.enableVibration(false)
        ringing.setBypassDnd(true)
        ringing.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        manager.createNotificationChannel(ringing)

        val fallback = NotificationChannel(
            CH_ALARM_FALLBACK,
            LocaleHelper.wrap(context).getString(R.string.channel_alarm_fallback),
            NotificationManager.IMPORTANCE_HIGH
        )
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        fallback.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), attrs)
        fallback.enableVibration(true)
        fallback.setBypassDnd(true)
        fallback.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        manager.createNotificationChannel(fallback)
    }

    private fun flags(): Int = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    private fun openAppIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_TASK, taskId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, (taskId % 100_000).toInt(), intent, flags())
    }

    private fun actionIntent(
        context: Context,
        action: String,
        taskId: Long,
        mode: Int,
        minutes: Int,
        code: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java)
            .setAction(action)
            .putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
            .putExtra(ReminderScheduler.EXTRA_MODE, mode)
            .putExtra(EXTRA_MINUTES, minutes)
        return PendingIntent.getBroadcast(context, code, intent, flags())
    }

    fun title(task: TaskEntity): String = task.emoji + " " + task.title

    fun postReminder(context: Context, task: TaskEntity) {
        val id = task.id
        val base = (id % 100_000).toInt() * 10
        val builder = NotificationCompat.Builder(context, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(title(task))
            .setContentText(LocaleHelper.wrap(context).getString(R.string.reminder_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, id))
            .addAction(0, LocaleHelper.wrap(context).getString(R.string.action_done), actionIntent(context, ACTION_DONE, id, 1, 0, base + 1))
            .addAction(0, LocaleHelper.wrap(context).getString(R.string.action_snooze_10), actionIntent(context, ACTION_SNOOZE, id, 1, 10, base + 2))
        notifySafely(context, reminderNotificationId(id), builder.build())
    }

    fun postMissed(context: Context, title: String) {
        val builder = NotificationCompat.Builder(context, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(title)
            .setContentText(LocaleHelper.wrap(context).getString(R.string.missed_alarm))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        notifySafely(context, ALARM_NOTIFICATION_ID + 1, builder.build())
    }

    // Notification for the ringing alarm. channel = CH_ALARM when the service plays the sound,
    // CH_ALARM_FALLBACK when the notification itself has to make the noise.
    fun buildAlarm(context: Context, channel: String, taskId: Long, title: String, emoji: String, sound: String?): Notification {
        val base = (taskId % 100_000).toInt() * 10
        val full = Intent(context, AlarmActivity::class.java)
            .putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
            .putExtra(EXTRA_TITLE, title)
            .putExtra(EXTRA_EMOJI, emoji)
            .putExtra(EXTRA_SOUND, sound)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        val fullPending = PendingIntent.getActivity(context, base + 3, full, flags())
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(emoji + " " + title)
            .setContentText(LocaleHelper.wrap(context).getString(R.string.alarm_ringing))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullPending)
            .setFullScreenIntent(fullPending, true)
            .addAction(0, LocaleHelper.wrap(context).getString(R.string.action_snooze_10), actionIntent(context, ACTION_SNOOZE, taskId, 2, 10, base + 4))
            .addAction(0, LocaleHelper.wrap(context).getString(R.string.action_dismiss), actionIntent(context, ACTION_DISMISS, taskId, 2, 0, base + 5))
            .build()
    }

    fun postAlarmFallback(context: Context, taskId: Long, title: String, emoji: String, sound: String?) {
        val n = buildAlarm(context, CH_ALARM_FALLBACK, taskId, title, emoji, sound)
        notifySafely(context, ALARM_NOTIFICATION_ID, n)
    }

    private fun notifySafely(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // notifications not allowed
        }
    }

    fun cancel(context: Context, taskId: Long) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(reminderNotificationId(taskId))
        manager.cancel(ALARM_NOTIFICATION_ID)
    }

    fun parseSound(sound: String?): Uri? = if (sound.isNullOrEmpty()) null else Uri.parse(sound)
}
