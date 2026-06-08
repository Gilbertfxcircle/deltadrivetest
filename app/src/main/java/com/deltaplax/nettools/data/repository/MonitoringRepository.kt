package com.deltaplax.nettools.data.repository

import com.deltaplax.nettools.data.db.dao.MonitoringDao
import com.deltaplax.nettools.data.db.entity.MonitoringSampleEntity
import kotlinx.coroutines.flow.Flow

/** Stores and retrieves historical monitoring samples. */
class MonitoringRepository(private val dao: MonitoringDao) {

    fun recent(limit: Int = 120): Flow<List<MonitoringSampleEntity>> = dao.recent(limit)

    suspend fun record(latencyMs: Double?, online: Boolean, rssi: Int?) {
        dao.insert(MonitoringSampleEntity(latencyMs = latencyMs, online = online, rssi = rssi))
    }

    /** Keeps the table bounded by removing samples older than [retentionMs]. */
    suspend fun prune(retentionMs: Long = 24 * 60 * 60 * 1000L) {
        dao.prune(System.currentTimeMillis() - retentionMs)
    }

    suspend fun clear() = dao.clear()
}
