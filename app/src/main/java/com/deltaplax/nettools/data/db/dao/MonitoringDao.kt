package com.deltaplax.nettools.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.deltaplax.nettools.data.db.entity.MonitoringSampleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonitoringDao {

    @Insert
    suspend fun insert(sample: MonitoringSampleEntity): Long

    @Query("SELECT * FROM monitoring_samples ORDER BY timestamp DESC LIMIT :limit")
    fun recent(limit: Int = 120): Flow<List<MonitoringSampleEntity>>

    @Query("DELETE FROM monitoring_samples WHERE timestamp < :olderThan")
    suspend fun prune(olderThan: Long)

    @Query("DELETE FROM monitoring_samples")
    suspend fun clear()
}
