package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [DownloadEntity::class, HistoryEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(RenalinkTypeConverters::class)
abstract class RenalinkDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: RenalinkDatabase? = null

        fun getInstance(context: Context): RenalinkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RenalinkDatabase::class.java,
                    "renalink_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
