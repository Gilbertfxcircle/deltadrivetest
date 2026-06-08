package com.deltaplax.nettools.data.repository

import com.deltaplax.nettools.data.db.dao.SavedHostDao
import com.deltaplax.nettools.data.db.entity.SavedHostEntity
import kotlinx.coroutines.flow.Flow

/** Manages saved SSH / MikroTik connection profiles. */
class HostRepository(private val dao: SavedHostDao) {

    fun all(): Flow<List<SavedHostEntity>> = dao.all()
    fun ofKind(kind: String): Flow<List<SavedHostEntity>> = dao.byKind(kind)

    suspend fun save(host: SavedHostEntity): Long = dao.upsert(host)
    suspend fun update(host: SavedHostEntity) = dao.update(host)
    suspend fun delete(id: Long) = dao.delete(id)
}
