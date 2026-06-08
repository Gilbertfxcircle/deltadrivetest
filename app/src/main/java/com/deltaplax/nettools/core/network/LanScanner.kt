package com.deltaplax.nettools.core.network

import com.deltaplax.nettools.core.model.LanHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.net.InetAddress

/**
 * Discovers live hosts on the local /24 subnet via a concurrent ping sweep,
 * then enriches each reachable host with hostname (reverse DNS) and MAC/vendor
 * information parsed from the kernel ARP table.
 */
class LanScanner(private val networkInfoProvider: NetworkInfoProvider) {

    /**
     * Sweeps [baseSubnet] (e.g. "192.168.1") hosts .1..254. If null, derives the
     * subnet from the device's current IPv4 address. Emits hosts as found.
     */
    fun scan(
        baseSubnet: String? = null,
        timeoutMs: Int = 350,
        concurrency: Int = 48
    ): Flow<LanHost> = channelFlow {
        val subnet = baseSubnet ?: deriveSubnet() ?: return@channelFlow
        val arp = readArpMap()
        val semaphore = Semaphore(concurrency)
        coroutineScope {
            (1..254).forEach { hostByte ->
                launch {
                    semaphore.withPermit {
                        val ip = "$subnet.$hostByte"
                        val start = System.currentTimeMillis()
                        val reachable = runCatching {
                            InetAddress.getByName(ip).isReachable(timeoutMs)
                        }.getOrDefault(false)
                        val mac = arp[ip]
                        if (reachable || mac != null) {
                            val elapsed = System.currentTimeMillis() - start
                            val hostname = runCatching {
                                InetAddress.getByName(ip).canonicalHostName.takeIf { it != ip }
                            }.getOrNull()
                            send(
                                LanHost(
                                    ip = ip,
                                    hostname = hostname,
                                    macAddress = mac,
                                    vendor = mac?.let { OuiLookup.vendorFor(it) },
                                    reachableMs = if (reachable) elapsed else null
                                )
                            )
                        }
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun deriveSubnet(): String? =
        networkInfoProvider.localAddress(ipv4 = true)?.substringBeforeLast('.')

    /** Maps IP -> MAC from /proc/net/arp. */
    private fun readArpMap(): Map<String, String> = runCatching {
        File("/proc/net/arp").readLines().drop(1).mapNotNull { line ->
            val c = line.trim().split(Regex("\\s+"))
            if (c.size >= 4 && c[3] != "00:00:00:00:00:00") c[0] to c[3] else null
        }.toMap()
    }.getOrDefault(emptyMap())
}
