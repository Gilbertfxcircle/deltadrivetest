package com.deltaplax.nettools.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A reusable connection profile used by the SSH client and MikroTik tools.
 *
 * NOTE: Passwords are intentionally NOT stored here in plaintext. A production
 * build should persist secrets via the Android Keystore / EncryptedSharedPrefs.
 * This column holds an opaque, optionally-encrypted token reference only.
 */
@Entity(tableName = "saved_hosts")
data class SavedHostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val host: String,
    val port: Int = 22,
    val username: String = "",
    val authType: String = "PASSWORD", // PASSWORD | KEY
    val kind: String = "SSH",          // SSH | MIKROTIK
    val lastUsed: Long = System.currentTimeMillis()
)
