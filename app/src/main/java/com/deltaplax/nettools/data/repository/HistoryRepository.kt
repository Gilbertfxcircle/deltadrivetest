package com.deltaplax.nettools.data.repository

import com.deltaplax.nettools.data.db.dao.CommandHistoryDao
import com.deltaplax.nettools.data.db.entity.CommandHistoryEntity
import kotlinx.coroutines.flow.Flow

/** CRUD facade over command history / saved commands. */
class HistoryRepository(private val dao: CommandHistoryDao) {

    fun recent() = dao.recent()
    fun saved(): Flow<List<CommandHistoryEntity>> = dao.saved()

    suspend fun record(command: String, output: String): Long =
        dao.insert(CommandHistoryEntity(command = command, output = output))

    suspend fun toggleSaved(id: Long, saved: Boolean) = dao.setSaved(id, saved)

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun clearHistory() = dao.clearHistory()
}
