package com.samuel.taskplanner.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Long,
    val emoji: String
)

// Columns marked "reserved" are used by later stages, so the database does not
// have to change when new features arrive.
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val categoryId: Long? = null,
    val emoji: String = "\uD83D\uDCDD",
    val starred: Boolean = false,
    val dueDate: String? = null,
    val dueMinutes: Int? = null,
    val progress: Int = 0,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    // reminderMode: 0 none, 1 quiet notification, 2 ringing alarm
    val reminderMode: Int = 0,
    @ColumnInfo(defaultValue = "0") val reminderOffset: Int = 0,
    // repeatType: 0 none, 1 daily, 2 weekly (repeatDays mask), 3 monthly, 4 yearly, 5 every N days (repeatInterval)
    val repeatType: Int = 0,
    val repeatInterval: Int = 1,
    val repeatDays: Int = 0,
    val alarmSound: String? = null
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val done: Boolean = false,
    val position: Int = 0
)

data class TaskItem(
    val task: TaskEntity,
    val subtasks: List<SubtaskEntity>
) {
    val isDone: Boolean get() = task.completedAt != null

    val percent: Int
        get() = when {
            task.completedAt != null -> 100
            subtasks.isNotEmpty() -> subtasks.count { it.done } * 100 / subtasks.size
            else -> 0
        }
}
