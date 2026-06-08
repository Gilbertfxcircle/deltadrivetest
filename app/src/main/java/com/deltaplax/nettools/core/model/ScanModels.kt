package com.deltaplax.nettools.core.model

enum class PortStatus { OPEN, CLOSED, FILTERED }

data class PortResult(
    val port: Int,
    val status: PortStatus,
    val service: String
)

/** A host discovered on the local network. */
data class LanHost(
    val ip: String,
    val hostname: String? = null,
    val macAddress: String? = null,
    val vendor: String? = null,
    val reachableMs: Long? = null
)
