package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedScenarioEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HomeLedgerDatabase : RoomDatabase() {
    abstract fun scenarioDao(): ScenarioDao

    companion object {
        @Volatile
        private var INSTANCE: HomeLedgerDatabase? = null

        fun getInstance(context: Context): HomeLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HomeLedgerDatabase::class.java,
                    "home_ledger_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
