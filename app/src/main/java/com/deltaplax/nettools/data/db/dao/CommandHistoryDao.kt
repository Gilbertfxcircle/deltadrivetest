package com.deltaplax.nettools.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.deltaplax.nettools.data.db.entity.CommandHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommandHistoryDao {

    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT :limit")
    fun recent(limit: Int = 100): Flow<List<CommandHistoryEntity>>

    @Query("SELECT * FROM command_history WHERE saved = 1 ORDER BY timestamp DESC")
    fun saved(): Flow<List<CommandHistoryEntity>>

    @Insert
    suspend fun insert(entity: CommandHistoryEntity): Long

    @Update
    suspend fun update(entity: CommandHistoryEntity)

    @Query("UPDATE command_history SET saved = :saved WHERE id = :id")
    suspend fun setSaved(id: Long, saved: Boolean)

    @Query("DELETE FROM command_history WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM command_history WHERE saved = 0")
    suspend fun clearHistory()
}
