package com.moustafa.taskiz.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        TaskCheckEntity::class,
        DayEntryEntity::class,
        SettingsEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class TaskizDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    abstract fun taskCheckDao(): TaskCheckDao

    abstract fun dayEntryDao(): DayEntryDao

    abstract fun settingsDao(): SettingsDao

    companion object {
        private const val NAME = "taskiz.db"

        @Volatile
        private var instance: TaskizDatabase? = null

        fun get(context: Context): TaskizDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TaskizDatabase::class.java,
                    NAME,
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }

        /**
         * Version 1 kept the seven habits as seven boolean columns on the day
         * row. Version 2 makes them rows in `tasks` and the ticks rows in
         * `task_checks`, so the seven become ordinary tasks the user owns.
         *
         * The migration is written by hand rather than by destructive fallback
         * because a phone that already has a few weeks of history in it should
         * keep that history, not lose it to a schema change.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        `scheduleKind` TEXT NOT NULL,
                        `weekdayMask` INTEGER NOT NULL,
                        `timesPerWeek` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `deletedAt` INTEGER
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `task_checks` (
                        `taskId` INTEGER NOT NULL,
                        `date` INTEGER NOT NULL,
                        `doneAt` INTEGER NOT NULL,
                        PRIMARY KEY(`taskId`, `date`)
                    )
                    """.trimIndent(),
                )

                // The seven starter habits, in the order version 1 showed them.
                val seeds = listOf(
                    Triple("التمرين", "fitness", 0xFF14606F),
                    Triple("المشروع", "code", 0xFF2F5DA8),
                    Triple("المذاكرة", "book", 0xFF6A4C93),
                    Triple("تقديم شغل", "work", 0xFF2E7D5B),
                    Triple("ممنوع أكل غير صحي", "no_food", 0xFFB3453F),
                    Triple("السكر في الوقت المسموح", "sugar", 0xFFC67A21),
                    Triple("صحيان الفجر", "sunrise", 0xFF4A5568),
                )
                seeds.forEachIndexed { index, (name, icon, color) ->
                    db.execSQL(
                        "INSERT INTO tasks (name, iconKey, colorArgb, note, position, scheduleKind, weekdayMask, timesPerWeek, createdAt, deletedAt) VALUES (?, ?, ?, '', ?, 'DAILY', 0, 7, 0, NULL)",
                        arrayOf<Any>(name, icon, color, index),
                    )
                }

                // The old day rows: their seven booleans become seven checks.
                val columns = listOf(
                    "exercise" to 1,
                    "project" to 2,
                    "study" to 3,
                    "jobApplications" to 4,
                    "noUnhealthyFood" to 5,
                    "sugarInWindow" to 6,
                    "fajrWake" to 7,
                )
                columns.forEach { (column, taskId) ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO task_checks (taskId, date, doneAt) SELECT $taskId, date, 0 FROM day_entries WHERE `$column` = 1",
                    )
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `day_entries_new` (
                        `date` INTEGER NOT NULL,
                        `steps` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `skipped` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "INSERT INTO day_entries_new (date, steps, note, skipped) SELECT date, steps, note, 0 FROM day_entries",
                )
                db.execSQL("DROP TABLE day_entries")
                db.execSQL("ALTER TABLE day_entries_new RENAME TO day_entries")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `settings_new` (
                        `id` INTEGER NOT NULL,
                        `stepTarget` INTEGER NOT NULL,
                        `onboarded` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "INSERT INTO settings_new (id, stepTarget, onboarded) SELECT id, stepTarget, 1 FROM settings",
                )
                db.execSQL("DROP TABLE settings")
                db.execSQL("ALTER TABLE settings_new RENAME TO settings")
            }
        }

        /**
         * Version 3 gives a task one optional reminder time, stored as minutes
         * after midnight so the row stays one row and a time is never a string
         * that has to be parsed back. Null is "no reminder", which is what
         * every existing task gets.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderMinutes INTEGER")
            }
        }
    }
}
