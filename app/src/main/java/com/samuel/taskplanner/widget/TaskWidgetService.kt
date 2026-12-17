package com.samuel.taskplanner.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.samuel.taskplanner.MainActivity
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.AppDatabase
import com.samuel.taskplanner.data.TaskEntity
import com.samuel.taskplanner.settings.AppSettings
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class TaskWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext)

    private class Factory(private val context: Context) : RemoteViewsFactory {
        private var tasks: List<TaskEntity> = emptyList()

        override fun onCreate() {}

        override fun onDataSetChanged() {
            val all = runBlocking { AppDatabase.get(context).dao().getOpenTasksOnce() }
            val today = LocalDate.now().toString()
            tasks = if (AppSettings.get(context).widgetShowAll) {
                all
            } else {
                // today's tasks and anything overdue
                all.filter { it.dueDate != null && it.dueDate <= today }
            }
        }

        override fun onDestroy() {}

        override fun getCount(): Int = tasks.size

        override fun getViewAt(position: Int): RemoteViews {
            val task = tasks[position]
            val views = RemoteViews(context.packageName, R.layout.widget_item)
            views.setTextViewText(R.id.widget_item_emoji, task.emoji)
            views.setTextViewText(R.id.widget_item_title, task.title)
            val minutes = task.dueMinutes
            val time = if (minutes != null) {
                LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
            } else {
                ""
            }
            views.setTextViewText(R.id.widget_item_time, time)
            views.setOnClickFillInIntent(
                R.id.widget_item_root,
                Intent().putExtra(MainActivity.EXTRA_OPEN_TASK, task.id)
            )
            return views
        }

        override fun getLoadingView(): RemoteViews? = null

        override fun getViewTypeCount(): Int = 1

        override fun getItemId(position: Int): Long = tasks[position].id

        override fun hasStableIds(): Boolean = true
    }
}
