package com.deltaplax.nettools.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.deltaplax.nettools.data.db.entity.SavedHostEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedHostDao {

    @Query("SELECT * FROM saved_hosts WHERE kind = :kind ORDER BY lastUsed DESC")
    fun byKind(kind: String): Flow<List<SavedHostEntity>>

    @Query("SELECT * FROM saved_hosts ORDER BY lastUsed DESC")
    fun all(): Flow<List<SavedHostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(host: SavedHostEntity): Long

    @Update
    suspend fun update(host: SavedHostEntity)

    @Query("DELETE FROM saved_hosts WHERE id = :id")
    suspend fun delete(id: Long)
}
