package com.samuel.taskplanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TaskEntity::class, SubtaskEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): PlannerDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "planner.db"
                )
                    .addCallback(SeedCallback)
                    .build()
                    .also { instance = it }
            }
    }

    private object SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            val seeds = listOf(
                Triple("Personal", 0xFF2962FF, "\uD83D\uDE42"),
                Triple("Work", 0xFF7C4DFF, "\uD83D\uDCBC"),
                Triple("Study", 0xFF00ACC1, "\uD83D\uDCDA"),
                Triple("Home", 0xFF43A047, "\uD83C\uDFE0"),
                Triple("Shopping", 0xFFFB8C00, "\uD83D\uDED2"),
                Triple("Health", 0xFFE53935, "\uD83D\uDCAA")
            )
            seeds.forEach { (name, color, emoji) ->
                db.execSQL("INSERT INTO categories (name, color, emoji) VALUES ('$name', $color, '$emoji')")
            }
        }
    }
}
