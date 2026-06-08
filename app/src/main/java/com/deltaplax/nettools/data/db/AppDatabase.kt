package com.deltaplax.nettools.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.deltaplax.nettools.data.db.dao.CommandHistoryDao
import com.deltaplax.nettools.data.db.dao.MonitoringDao
import com.deltaplax.nettools.data.db.dao.SavedHostDao
import com.deltaplax.nettools.data.db.entity.CommandHistoryEntity
import com.deltaplax.nettools.data.db.entity.MonitoringSampleEntity
import com.deltaplax.nettools.data.db.entity.SavedHostEntity

@Database(
    entities = [
        CommandHistoryEntity::class,
        SavedHostEntity::class,
        MonitoringSampleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun commandHistoryDao(): CommandHistoryDao
    abstract fun savedHostDao(): SavedHostDao
    abstract fun monitoringDao(): MonitoringDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "delta_nettools.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
