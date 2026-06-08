package com.deltaplax.nettools.core.calc

/** Result of an IPv4 subnet calculation. */
data class SubnetResult(
    val cidr: String,
    val netmask: String,
    val wildcard: String,
    val networkAddress: String,
    val broadcastAddress: String,
    val firstHost: String,
    val lastHost: String,
    val usableHosts: Long,
    val totalAddresses: Long,
    val ipClass: String,
    val isPrivate: Boolean,
    val binaryMask: String
)

/**
 * Pure-Kotlin IPv4 subnet / CIDR mathematics. No Android dependencies, so it is
 * trivially unit-testable.
 */
object SubnetCalculator {

    /**
     * Calculates subnet details from an IP and prefix length (0..32).
     * @throws IllegalArgumentException for malformed input.
     */
    fun calculate(ip: String, prefix: Int): SubnetResult {
        require(prefix in 0..32) { "Prefix must be between 0 and 32" }
        val ipLong = ipToLong(ip)
        val mask = if (prefix == 0) 0L else (0xffffffffL shl (32 - prefix)) and 0xffffffffL
        val wildcard = mask.inv() and 0xffffffffL
        val network = ipLong and mask
        val broadcast = network or wildcard

        val total = 1L shl (32 - prefix)
        val usable = when {
            prefix >= 31 -> if (prefix == 32) 1L else 2L // RFC 3021 / single host
            else -> total - 2
        }
        val firstHost = if (prefix >= 31) network else network + 1
        val lastHost = if (prefix >= 31) broadcast else broadcast - 1

        return SubnetResult(
            cidr = "${longToIp(network)}/$prefix",
            netmask = longToIp(mask),
            wildcard = longToIp(wildcard),
            networkAddress = longToIp(network),
            broadcastAddress = longToIp(broadcast),
            firstHost = longToIp(firstHost),
            lastHost = longToIp(lastHost),
            usableHosts = usable.coerceAtLeast(0),
            totalAddresses = total,
            ipClass = ipClassOf(ipLong),
            isPrivate = isPrivate(ipLong),
            binaryMask = toBinary(mask)
        )
    }

    /** Parses "a.b.c.d/p" or "a.b.c.d" (defaults /32) plus an explicit prefix. */
    fun parse(input: String): SubnetResult {
        val (addr, prefixPart) = if (input.contains("/")) {
            input.substringBefore("/") to input.substringAfter("/")
        } else input to "32"
        val prefix = prefixPart.trim().toIntOrNull() ?: error("Invalid prefix")
        return calculate(addr.trim(), prefix)
    }

    fun ipToLong(ip: String): Long {
        val parts = ip.trim().split(".")
        require(parts.size == 4) { "Invalid IPv4 address" }
        return parts.fold(0L) { acc, part ->
            val octet = part.toIntOrNull() ?: error("Invalid octet: $part")
            require(octet in 0..255) { "Octet out of range: $octet" }
            (acc shl 8) or octet.toLong()
        }
    }

    fun longToIp(value: Long): String =
        "${(value shr 24) and 0xff}.${(value shr 16) and 0xff}.${(value shr 8) and 0xff}.${value and 0xff}"

    /** Converts a dotted-decimal netmask to its prefix length. */
    fun maskToPrefix(mask: String): Int = java.lang.Long.bitCount(ipToLong(mask)).toInt()

    private fun ipClassOf(ip: Long): String {
        val firstOctet = ((ip shr 24) and 0xff).toInt()
        return when (firstOctet) {
            in 0..127 -> "A"
            in 128..191 -> "B"
            in 192..223 -> "C"
            in 224..239 -> "D (Multicast)"
            else -> "E (Reserved)"
        }
    }

    private fun isPrivate(ip: Long): Boolean {
        val a = ((ip shr 24) and 0xff).toInt()
        val b = ((ip shr 16) and 0xff).toInt()
        return when {
            a == 10 -> true
            a == 172 && b in 16..31 -> true
            a == 192 && b == 168 -> true
            a == 127 -> true
            else -> false
        }
    }

    private fun toBinary(mask: Long): String {
        val s = mask.toString(2).padStart(32, '0')
        return s.chunked(8).joinToString(".")
    }
}
