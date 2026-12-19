package com.samuel.taskplanner.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.samuel.taskplanner.MainActivity
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.AppDatabase
import com.samuel.taskplanner.data.TaskEntity
import com.samuel.taskplanner.settings.AppSettings
import com.samuel.taskplanner.settings.LocaleHelper
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.concurrent.thread

// The widget draws its task rows directly (no scrolling list), so the card around them is exactly
// as tall as the tasks. How many rows are shown depends on how tall the widget is on the home screen.
class TaskWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        thread {
            try {
                appWidgetIds.forEach { update(context, manager, it) }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pending = goAsync()
        thread {
            try {
                update(context, manager, appWidgetId)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val MAX_ROWS = 12
        private val ROW_ROOT = intArrayOf(
        R.id.widget_row_0,
        R.id.widget_row_1,
        R.id.widget_row_2,
        R.id.widget_row_3,
        R.id.widget_row_4,
        R.id.widget_row_5,
        R.id.widget_row_6,
        R.id.widget_row_7,
        R.id.widget_row_8,
        R.id.widget_row_9,
        R.id.widget_row_10,
        R.id.widget_row_11
        )
        private val ROW_EMOJI = intArrayOf(
        R.id.widget_emoji_0,
        R.id.widget_emoji_1,
        R.id.widget_emoji_2,
        R.id.widget_emoji_3,
        R.id.widget_emoji_4,
        R.id.widget_emoji_5,
        R.id.widget_emoji_6,
        R.id.widget_emoji_7,
        R.id.widget_emoji_8,
        R.id.widget_emoji_9,
        R.id.widget_emoji_10,
        R.id.widget_emoji_11
        )
        private val ROW_TITLE = intArrayOf(
        R.id.widget_title_0,
        R.id.widget_title_1,
        R.id.widget_title_2,
        R.id.widget_title_3,
        R.id.widget_title_4,
        R.id.widget_title_5,
        R.id.widget_title_6,
        R.id.widget_title_7,
        R.id.widget_title_8,
        R.id.widget_title_9,
        R.id.widget_title_10,
        R.id.widget_title_11
        )
        private val ROW_TIME = intArrayOf(
        R.id.widget_time_0,
        R.id.widget_time_1,
        R.id.widget_time_2,
        R.id.widget_time_3,
        R.id.widget_time_4,
        R.id.widget_time_5,
        R.id.widget_time_6,
        R.id.widget_time_7,
        R.id.widget_time_8,
        R.id.widget_time_9,
        R.id.widget_time_10,
        R.id.widget_time_11
        )

        private fun loadTasks(context: Context): List<TaskEntity> {
            val all = runBlocking { AppDatabase.get(context).dao().getOpenTasksOnce() }
            return if (AppSettings.get(context).widgetShowAll) {
                all
            } else {
                // today's tasks and anything overdue
                val today = LocalDate.now().toString()
                all.filter { it.dueDate != null && it.dueDate <= today }
            }
        }

        // Roughly how many task rows fit in the widget as the user has sized it.
        private fun rowsThatFit(manager: AppWidgetManager, widgetId: Int): Int {
            val heightDp = manager.getAppWidgetOptions(widgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            if (heightDp <= 0) return 5
            // 24dp padding + about 34dp header + room for the "+ more" line, then about 36dp per row
            return ((heightDp - 24 - 34 - 18) / 36).coerceIn(1, MAX_ROWS)
        }

        fun update(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val localized = LocaleHelper.wrap(context)
            val views = RemoteViews(context.packageName, R.layout.widget_tasks)
            val tasks = loadTasks(context)
            val fit = rowsThatFit(manager, widgetId)
            // if only one task would be hidden, use its row for it instead of a "+ 1 more" line
            val shown = if (tasks.size == fit + 1 && fit < MAX_ROWS) fit + 1 else minOf(tasks.size, fit)
            val hidden = tasks.size - shown

            views.setTextViewText(R.id.widget_title, localized.getString(R.string.widget_title))

            val open = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val headerIntent = PendingIntent.getActivity(
                context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_header, headerIntent)
            views.setOnClickPendingIntent(R.id.widget_empty, headerIntent)
            views.setOnClickPendingIntent(R.id.widget_more, headerIntent)

            for (i in 0 until MAX_ROWS) {
                if (i < shown) {
                    val task = tasks[i]
                    views.setViewVisibility(ROW_ROOT[i], View.VISIBLE)
                    views.setTextViewText(ROW_EMOJI[i], task.emoji)
                    views.setTextViewText(ROW_TITLE[i], task.title)
                    val minutes = task.dueMinutes
                    val time = if (minutes != null) {
                        LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
                    } else {
                        ""
                    }
                    views.setTextViewText(ROW_TIME[i], time)
                    // a different data uri per task keeps the pending intents apart
                    val openTask = Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(MainActivity.EXTRA_OPEN_TASK, task.id)
                        .setData(Uri.parse("taskplanner://task/" + task.id))
                    val pending = PendingIntent.getActivity(
                        context, 0, openTask, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    views.setOnClickPendingIntent(ROW_ROOT[i], pending)
                } else {
                    views.setViewVisibility(ROW_ROOT[i], View.GONE)
                }
            }

            if (hidden > 0) {
                views.setViewVisibility(R.id.widget_more, View.VISIBLE)
                views.setTextViewText(R.id.widget_more, localized.getString(R.string.widget_more, hidden))
            } else {
                views.setViewVisibility(R.id.widget_more, View.GONE)
            }

            if (tasks.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                views.setTextViewText(R.id.widget_empty, localized.getString(R.string.widget_empty))
            } else {
                views.setViewVisibility(R.id.widget_empty, View.GONE)
            }

            manager.updateAppWidget(widgetId, views)
        }

        // Call after the task list changes so the widget shows fresh data.
        fun refresh(context: Context) {
            val app = context.applicationContext
            thread {
                try {
                    val manager = AppWidgetManager.getInstance(app)
                    val ids = manager.getAppWidgetIds(ComponentName(app, TaskWidgetProvider::class.java))
                    ids.forEach { update(app, manager, it) }
                } catch (e: Exception) {
                    // the widget will catch up on its next update
                }
            }
        }

        fun requestPin(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(ComponentName(context, TaskWidgetProvider::class.java), null, null)
            } else {
                false
            }
        }
    }
}
