package com.samuel.taskplanner.data

import android.content.Context
import androidx.room.withTransaction
import com.samuel.taskplanner.reminders.ReminderScheduler

object TaskActions {
    // Completes a task. For a repeating task a new open copy is created for the next date.
    // Returns the id of that new task, or null.
    suspend fun complete(context: Context, id: Long): Long? {
        val db = AppDatabase.get(context)
        val dao = db.dao()
        val task = dao.getTask(id) ?: return null
        dao.setCompletion(id, System.currentTimeMillis(), 100)
        ReminderScheduler.cancel(context, id)
        if (task.repeatType == 0) return null

        val nextDate = RepeatRule.nextDate(task).toString()
        if (dao.countOpenDuplicates(task.title, task.repeatType, nextDate) > 0) return null

        val subtasks = dao.getSubtasks(id)
        val newId = db.withTransaction {
            val created = dao.insertTask(
                task.copy(
                    id = 0,
                    dueDate = nextDate,
                    completedAt = null,
                    progress = 0,
                    createdAt = System.currentTimeMillis()
                )
            )
            if (subtasks.isNotEmpty()) {
                dao.insertSubtasks(
                    subtasks.map {
                        SubtaskEntity(taskId = created, title = it.title, done = false, position = it.position)
                    }
                )
            }
            created
        }
        dao.getTask(newId)?.let { ReminderScheduler.schedule(context, it) }
        return newId
    }

    // Reopens a task. If completing it created a next occurrence, that one is removed.
    suspend fun uncomplete(context: Context, id: Long, spawnedId: Long?) {
        val dao = AppDatabase.get(context).dao()
        if (spawnedId != null) {
            ReminderScheduler.cancel(context, spawnedId)
            dao.deleteTask(spawnedId)
        }
        dao.setCompletion(id, null, 0)
        dao.getTask(id)?.let { ReminderScheduler.schedule(context, it) }
    }
}
