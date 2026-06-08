package com.deltaplax.nettools.data.repository

import com.deltaplax.nettools.data.remote.api.DohApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DnsRecord(val type: String, val value: String, val ttl: Int)

/** Resolves DNS record types via DNS-over-HTTPS. */
class DnsRepository(private val api: DohApi) {

    /** Supported query types and their numeric codes (for display ordering). */
    val recordTypes = listOf("A", "AAAA", "CNAME", "MX", "NS", "TXT")

    private val typeNames = mapOf(
        1 to "A", 2 to "NS", 5 to "CNAME", 12 to "PTR", 15 to "MX", 16 to "TXT", 28 to "AAAA"
    )

    suspend fun lookup(name: String, type: String): Result<List<DnsRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.resolve(name = name.trim(), type = type)
                response.answer.orEmpty().map { a ->
                    DnsRecord(
                        type = typeNames[a.type] ?: a.type.toString(),
                        value = a.data?.trim('"') ?: "",
                        ttl = a.ttl
                    )
                }
            }
        }

    /** Reverse DNS (PTR) for an IPv4 address. */
    suspend fun reverse(ip: String): Result<List<DnsRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val arpa = ip.trim().split(".").reversed().joinToString(".") + ".in-addr.arpa"
            val response = api.resolve(name = arpa, type = "PTR")
            response.answer.orEmpty().map { DnsRecord("PTR", it.data?.trim('"') ?: "", it.ttl) }
        }
    }
}
