package com.deltaplax.nettools.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A single point sampled by the real-time monitor (stored for history/graphs). */
@Entity(tableName = "monitoring_samples")
data class MonitoringSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val latencyMs: Double?,
    val online: Boolean,
    val rssi: Int?
)
