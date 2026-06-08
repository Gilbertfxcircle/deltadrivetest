package com.deltaplax.nettools.core.calc

import java.math.BigInteger
import java.net.InetAddress

data class Ipv6Result(
    val expanded: String,
    val compressed: String,
    val type: String,
    val prefix: Int?,
    val addressCount: String
)

/** IPv6 expansion/compression and prefix info using the JVM InetAddress parser. */
object Ipv6Util {

    fun analyze(input: String): Ipv6Result {
        val (addr, prefixPart) = if (input.contains("/")) {
            input.substringBefore("/") to input.substringAfter("/")
        } else input to null
        val prefix = prefixPart?.trim()?.toIntOrNull()?.takeIf { it in 0..128 }

        val inet = InetAddress.getByName(addr.trim())
        require(inet.address.size == 16) { "Not an IPv6 address" }
        val bytes = inet.address

        val expanded = bytes.toList().chunked(2).joinToString(":") { pair ->
            "%02x%02x".format(pair[0], pair[1])
        }
        val compressed = compress(expanded)

        val addresses = prefix?.let {
            BigInteger.valueOf(2).pow(128 - it).toString()
        } ?: "1"

        return Ipv6Result(
            expanded = expanded,
            compressed = compressed,
            type = typeOf(bytes),
            prefix = prefix,
            addressCount = addresses
        )
    }

    private fun compress(expanded: String): String {
        // Drop leading zeros in each group, then collapse the longest run of zero groups.
        val groups = expanded.split(":").map { it.trimStart('0').ifEmpty { "0" } }
        var bestStart = -1
        var bestLen = 0
        var i = 0
        while (i < groups.size) {
            if (groups[i] == "0") {
                var j = i
                while (j < groups.size && groups[j] == "0") j++
                if (j - i > bestLen) { bestLen = j - i; bestStart = i }
                i = j
            } else i++
        }
        if (bestLen < 2) return groups.joinToString(":")
        val head = groups.subList(0, bestStart).joinToString(":")
        val tail = groups.subList(bestStart + bestLen, groups.size).joinToString(":")
        return "$head::$tail".let { if (it.startsWith(":") && !it.startsWith("::")) ":$it" else it }
    }

    private fun typeOf(bytes: ByteArray): String {
        val first = bytes[0].toInt() and 0xff
        val second = bytes[1].toInt() and 0xff
        return when {
            first == 0xff -> "Multicast"
            first == 0xfe && (second and 0xc0) == 0x80 -> "Link-local"
            (first and 0xfe) == 0xfc -> "Unique local (ULA)"
            bytes.all { it.toInt() == 0 } -> "Unspecified (::)"
            (first and 0xe0) == 0x20 -> "Global unicast"
            else -> "Unicast"
        }
    }
}
