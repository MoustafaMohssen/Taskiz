package com.moustafa.routinetracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [DayEntryEntity::class, SettingsEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class RoutineDatabase : RoomDatabase() {

    abstract fun dayEntryDao(): DayEntryDao

    abstract fun settingsDao(): SettingsDao

    companion object {
        private const val NAME = "routine-tracker.db"

        @Volatile
        private var instance: RoutineDatabase? = null

        fun get(context: Context): RoutineDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoutineDatabase::class.java,
                    NAME,
                ).build().also { instance = it }
            }
    }
}
