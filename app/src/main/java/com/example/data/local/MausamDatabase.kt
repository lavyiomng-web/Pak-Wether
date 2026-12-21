package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedCityEntity::class,
        CachedForecastEntity::class,
        AppPreferenceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MausamDatabase : RoomDatabase() {
    abstract fun mausamDao(): MausamDao

    companion object {
        @Volatile
        private var INSTANCE: MausamDatabase? = null

        fun getInstance(context: Context): MausamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MausamDatabase::class.java,
                    "mausam_pakistan.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
