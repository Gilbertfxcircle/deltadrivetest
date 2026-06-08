package com.deltaplax.nettools.core.network

import com.deltaplax.nettools.core.model.PortResult
import com.deltaplax.nettools.core.model.PortStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Concurrent TCP connect-scanner.
 *
 * A bounded [Semaphore] limits simultaneous sockets so the scan stays fast
 * without exhausting file descriptors. Results stream back as each port
 * resolves. (UDP scanning is unreliable from unprivileged Android apps and is
 * intentionally out of scope.)
 */
object PortScanner {

    /** Well-known TCP ports used by the "fast" preset. */
    val commonPorts = listOf(
        20, 21, 22, 23, 25, 53, 80, 110, 111, 135, 139, 143, 161, 389, 443,
        445, 465, 587, 631, 993, 995, 1080, 1433, 1521, 1723, 2049, 3306,
        3389, 5060, 5432, 5900, 6379, 8080, 8443, 8888, 9000, 9100
    )

    private val serviceNames = mapOf(
        20 to "ftp-data", 21 to "ftp", 22 to "ssh", 23 to "telnet", 25 to "smtp",
        53 to "dns", 80 to "http", 110 to "pop3", 135 to "msrpc", 139 to "netbios",
        143 to "imap", 161 to "snmp", 389 to "ldap", 443 to "https", 445 to "smb",
        465 to "smtps", 587 to "submission", 631 to "ipp", 993 to "imaps", 995 to "pop3s",
        1433 to "mssql", 1521 to "oracle", 1723 to "pptp", 2049 to "nfs", 3306 to "mysql",
        3389 to "rdp", 5432 to "postgres", 5900 to "vnc", 6379 to "redis", 8080 to "http-alt",
        8443 to "https-alt", 9100 to "printer"
    )

    fun serviceFor(port: Int): String = serviceNames[port] ?: "unknown"

    /**
     * Scans [ports] on [host]. Emits a [PortResult] per port as it completes.
     * Only OPEN ports are surfaced by default to keep the UI focused; pass
     * [includeClosed] = true to receive everything.
     */
    fun scan(
        host: String,
        ports: List<Int>,
        timeoutMs: Int = 600,
        concurrency: Int = 64,
        includeClosed: Boolean = false
    ): Flow<PortResult> = channelFlow {
        val semaphore = Semaphore(concurrency)
        coroutineScope {
            ports.forEach { port ->
                launch {
                    semaphore.withPermit {
                        val result = probe(host, port, timeoutMs)
                        if (includeClosed || result.status == PortStatus.OPEN) {
                            send(result)
                        }
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun probe(host: String, port: Int, timeoutMs: Int): PortResult {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                PortResult(port, PortStatus.OPEN, serviceFor(port))
            }
        } catch (e: java.net.SocketTimeoutException) {
            PortResult(port, PortStatus.FILTERED, serviceFor(port))
        } catch (e: Exception) {
            PortResult(port, PortStatus.CLOSED, serviceFor(port))
        }
    }
}
