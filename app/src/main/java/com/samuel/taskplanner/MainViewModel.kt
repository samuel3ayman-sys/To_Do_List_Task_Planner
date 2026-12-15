package com.samuel.taskplanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.samuel.taskplanner.data.AppDatabase
import com.samuel.taskplanner.data.CategoryEntity
import com.samuel.taskplanner.data.SubtaskEntity
import com.samuel.taskplanner.data.TaskEntity
import com.samuel.taskplanner.data.TaskItem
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

    fun saveTask(task: TaskEntity, subtasks: List<SubtaskEntity>) {
        viewModelScope.launch {
            db.withTransaction {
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
            }
        }
    }

    fun setDone(id: Long, done: Boolean) {
        viewModelScope.launch {
            dao.setCompletion(id, if (done) System.currentTimeMillis() else null, if (done) 100 else 0)
        }
    }

    fun setSubtaskDone(id: Long, done: Boolean) {
        viewModelScope.launch { dao.setSubtaskDone(id, done) }
    }

    fun moveTask(id: Long, date: String?) {
        viewModelScope.launch { dao.setDueDate(id, date) }
    }

    fun setStar(id: Long, starred: Boolean) {
        viewModelScope.launch { dao.setStar(id, starred) }
    }

    fun deleteTask(item: TaskItem) {
        viewModelScope.launch {
            lastDeleted = item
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
            lastDeleted = null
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
