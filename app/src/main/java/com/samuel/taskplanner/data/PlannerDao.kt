package com.samuel.taskplanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannerDao {
    @Query("SELECT * FROM tasks")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTask(id: Long): TaskEntity?

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY position, id")
    suspend fun getSubtasks(taskId: Long): List<SubtaskEntity>

    @Query("SELECT * FROM tasks WHERE completedAt IS NULL ORDER BY dueDate IS NULL, dueDate, dueMinutes, createdAt")
    suspend fun getOpenTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE completedAt IS NULL AND reminderMode > 0")
    suspend fun getOpenReminderTasks(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE completedAt IS NULL AND title = :title AND repeatType = :type AND dueDate = :date")
    suspend fun countOpenDuplicates(title: String, type: Int, date: String): Int

    @Query("SELECT * FROM subtasks ORDER BY position, id")
    fun observeSubtasks(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM categories ORDER BY id")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    // Subtasks go too (foreign key cascade).
    @Query("DELETE FROM tasks WHERE completedAt IS NOT NULL")
    suspend fun deleteAllDone()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtasks(list: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteSubtasksOf(taskId: Long)

    @Query("UPDATE tasks SET completedAt = :at, progress = :progress WHERE id = :id")
    suspend fun setCompletion(id: Long, at: Long?, progress: Int)

    @Query("UPDATE subtasks SET done = :done WHERE id = :id")
    suspend fun setSubtaskDone(id: Long, done: Boolean)

    @Query("UPDATE tasks SET dueDate = :date WHERE id = :id")
    suspend fun setDueDate(id: Long, date: String?)

    @Query("UPDATE tasks SET dueDate = :today WHERE dueDate IS NULL AND completedAt IS NULL")
    suspend fun giveUndatedTasksADate(today: String)

    @Query("UPDATE tasks SET starred = :starred WHERE id = :id")
    suspend fun setStar(id: Long, starred: Boolean)

    @Insert
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("UPDATE tasks SET categoryId = NULL WHERE categoryId = :id")
    suspend fun clearCategory(id: Long)
}
