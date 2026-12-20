package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TripEntity::class, TripPointEntity::class, SavedContactEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PahunchDatabase : RoomDatabase() {
    abstract fun pahunchDao(): PahunchDao

    companion object {
        @Volatile private var INSTANCE: PahunchDatabase? = null

        fun getInstance(context: Context): PahunchDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PahunchDatabase::class.java,
                    "pahunch_gaye.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
