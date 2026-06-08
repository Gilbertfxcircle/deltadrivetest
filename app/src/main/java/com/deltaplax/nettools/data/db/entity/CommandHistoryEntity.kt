package com.deltaplax.nettools.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A single executed (or saved) terminal command and, optionally, its output. */
@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val output: String = "",
    val saved: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
