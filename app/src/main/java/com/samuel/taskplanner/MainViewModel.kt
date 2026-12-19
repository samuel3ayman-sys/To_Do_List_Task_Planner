package com.samuel.taskplanner

import com.samuel.taskplanner.data.NewTask
import com.samuel.taskplanner.widget.TaskWidgetProvider
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.samuel.taskplanner.data.AppDatabase
import com.samuel.taskplanner.data.CategoryEntity
import com.samuel.taskplanner.data.SubtaskEntity
import com.samuel.taskplanner.data.TaskEntity
import com.samuel.taskplanner.data.TaskActions
import com.samuel.taskplanner.data.TaskItem
import com.samuel.taskplanner.reminders.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.dao()

    val categories: StateFlow<List<CategoryEntity>> =
        dao.observeCategories().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val items: StateFlow<List<TaskItem>> =
        combine(dao.observeTasks(), dao.observeSubtasks()) { tasks, subs ->
            val byTask = subs.groupBy { it.taskId }
            tasks.map { TaskItem(it, byTask[it.id] ?: emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var lastDeleted: TaskItem? = null
    private var lastClearedDone: List<TaskItem> = emptyList()
    private val spawned = mutableMapOf<Long, Long>()
    private val appContext = app.applicationContext

    init {
        viewModelScope.launch {
            items.collect { TaskWidgetProvider.refresh(appContext) }
        }
    }

    fun addQuickTask(title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty()) saveTask(TaskEntity(title = clean, dueDate = NewTask.dueDate(null)), emptyList())
    }

    fun saveTask(task: TaskEntity, subtasks: List<SubtaskEntity>) {
        viewModelScope.launch {
            val savedId = db.withTransaction {
                val id = if (task.id == 0L) {
                    dao.insertTask(task)
                } else {
                    dao.updateTask(task)
                    task.id
                }
                dao.deleteSubtasksOf(id)
                if (subtasks.isNotEmpty()) {
                    dao.insertSubtasks(
                        subtasks.mapIndexed { index, s ->
                            SubtaskEntity(taskId = id, title = s.title, done = s.done, position = index)
                        }
                    )
                }
                id
            }
            dao.getTask(savedId)?.let { ReminderScheduler.schedule(appContext, it) }
        }
    }

    fun setDone(id: Long, done: Boolean) {
        viewModelScope.launch {
            if (done) {
                TaskActions.complete(appContext, id)?.let { spawned[id] = it }
            } else {
                TaskActions.uncomplete(appContext, id, spawned.remove(id))
            }
        }
    }

    fun setSubtaskDone(id: Long, done: Boolean) {
        viewModelScope.launch { dao.setSubtaskDone(id, done) }
    }

    fun moveTask(id: Long, date: String?) {
        viewModelScope.launch {
            dao.setDueDate(id, date)
            dao.getTask(id)?.let { ReminderScheduler.schedule(appContext, it) }
        }
    }

    fun setStar(id: Long, starred: Boolean) {
        viewModelScope.launch { dao.setStar(id, starred) }
    }

    fun deleteTask(item: TaskItem) {
        viewModelScope.launch {
            lastDeleted = item
            ReminderScheduler.cancel(appContext, item.task.id)
            dao.deleteTask(item.task.id)
        }
    }

    fun undoDelete() {
        viewModelScope.launch {
            val deleted = lastDeleted ?: return@launch
            db.withTransaction {
                dao.insertTask(deleted.task)
                if (deleted.subtasks.isNotEmpty()) dao.insertSubtasks(deleted.subtasks)
            }
            ReminderScheduler.schedule(appContext, deleted.task)
            lastDeleted = null
        }
    }

    // Removes every completed task. Kept in memory so the Undo button can bring them back.
    fun clearDone() {
        val doneItems = items.value.filter { it.isDone }
        if (doneItems.isEmpty()) return
        lastClearedDone = doneItems
        viewModelScope.launch {
            doneItems.forEach { ReminderScheduler.cancel(appContext, it.task.id) }
            dao.deleteAllDone()
        }
    }

    fun undoClearDone() {
        val cleared = lastClearedDone
        if (cleared.isEmpty()) return
        lastClearedDone = emptyList()
        viewModelScope.launch {
            db.withTransaction {
                cleared.forEach { item ->
                    dao.insertTask(item.task)
                    if (item.subtasks.isNotEmpty()) dao.insertSubtasks(item.subtasks)
                }
            }
        }
    }

    fun addCategory(category: CategoryEntity) {
        viewModelScope.launch { dao.insertCategory(category) }
    }

    fun updateCategory(category: CategoryEntity) {
        viewModelScope.launch { dao.updateCategory(category) }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch {
            db.withTransaction {
                dao.clearCategory(id)
                dao.deleteCategory(id)
            }
        }
    }
}
