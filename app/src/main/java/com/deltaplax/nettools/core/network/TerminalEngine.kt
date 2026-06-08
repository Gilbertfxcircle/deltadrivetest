package com.deltaplax.nettools.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.coroutines.coroutineContext

/**
 * Executes the supported terminal commands.
 *
 * Where a real OS binary exists on the device (ping/traceroute) it is invoked
 * and streamed line-by-line. Pure-network operations (DNS, whois, telnet banner)
 * are implemented directly in Kotlin so they work on every device without a
 * shell binary. Output is emitted as a [Flow] of lines for a live feel.
 */
object TerminalEngine {

    val supportedCommands = listOf(
        "ping", "traceroute", "tracepath", "nslookup", "dig", "host",
        "whois", "arp", "netstat", "route", "rdns", "telnet", "ssh", "help", "clear"
    )

    fun execute(input: String): Flow<String> = flow {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return@flow
        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts.first().lowercase()
        val args = parts.drop(1)

        when (cmd) {
            "help" -> emitHelp()
            "ping" -> streamProcess(listOf("/system/bin/ping", "-c", "4", argOrFail(args, "host")))
            "traceroute" -> streamProcess(listOf("/system/bin/traceroute", argOrFail(args, "host")))
            "tracepath" -> streamProcess(listOf("/system/bin/tracepath", argOrFail(args, "host")))
            "nslookup", "dig", "host", "lookup" -> dnsLookup(argOrFail(args, "host"))
            "rdns" -> reverseDns(argOrFail(args, "ip"))
            "whois" -> whois(argOrFail(args, "domain"))
            "arp" -> readArpTable()
            "netstat" -> netstat()
            "route" -> route()
            "telnet" -> telnetBanner(args)
            "ssh" -> emit("ssh: open the dedicated SSH Client tool for interactive sessions.")
            else -> emit("delta: command not found: $cmd  (type 'help')")
        }
    }.flowOn(Dispatchers.IO)

    private fun argOrFail(args: List<String>, name: String): String =
        args.firstOrNull() ?: error("missing argument: <$name>")

    // ---- DNS ----

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.dnsLookup(host: String) {
        emit("Resolving $host ...")
        runCatching {
            val addresses = withContext(Dispatchers.IO) { InetAddress.getAllByName(host) }
            emit("Name:    $host")
            addresses.forEachIndexed { i, addr ->
                val label = if (addr.address.size == 4) "A" else "AAAA"
                emit("Address ${i + 1}: ${addr.hostAddress}  [$label]")
            }
        }.onFailure { emit("** server can't find $host: ${it.message ?: "NXDOMAIN"}") }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.reverseDns(ip: String) {
        emit("Reverse lookup for $ip ...")
        runCatching {
            val addr = withContext(Dispatchers.IO) { InetAddress.getByName(ip) }
            val name = addr.canonicalHostName
            if (name == ip) emit("** no PTR record for $ip")
            else emit("$ip  ->  $name")
        }.onFailure { emit("** reverse lookup failed: ${it.message}") }
    }

    // ---- WHOIS ----

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.whois(domain: String) {
        emit("WHOIS $domain (via whois.iana.org) ...")
        runCatching {
            // Query IANA, then follow the referred whois server if present.
            val ianaResult = whoisQuery("whois.iana.org", domain)
            val referral = ianaResult.lineSequence()
                .firstOrNull { it.trim().startsWith("whois:", ignoreCase = true) }
                ?.substringAfter(":")?.trim()
            val finalResult = if (!referral.isNullOrBlank()) whoisQuery(referral, domain) else ianaResult
            finalResult.lineSequence()
                .filter { it.isNotBlank() && !it.trimStart().startsWith("%") }
                .take(40)
                .forEach { emit(it.trimEnd()) }
        }.onFailure { emit("** whois failed: ${it.message}") }
    }

    private fun whoisQuery(server: String, query: String): String {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(server, 43), 8000)
            socket.getOutputStream().write("$query\r\n".toByteArray())
            socket.getOutputStream().flush()
            return socket.getInputStream().bufferedReader().readText()
        }
    }

    // ---- telnet banner grab ----

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.telnetBanner(args: List<String>) {
        val host = args.getOrNull(0) ?: error("usage: telnet <host> [port]")
        val port = args.getOrNull(1)?.toIntOrNull() ?: 23
        emit("Trying $host:$port ...")
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 6000)
                emit("Connected to $host.")
                socket.soTimeout = 3000
                val buf = ByteArray(512)
                val read = runCatching { socket.getInputStream().read(buf) }.getOrDefault(-1)
                if (read > 0) emit(String(buf, 0, read).trim())
                else emit("(no banner received)")
            }
        }.onFailure { emit("** connection failed: ${it.message}") }
    }

    // ---- /proc readers ----

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.readArpTable() {
        val arp = File("/proc/net/arp")
        if (!arp.canRead()) { emit("arp: unable to read ARP table on this device"); return }
        emit(String.format("%-16s %-18s %-8s %s", "IP address", "HW address", "Flags", "Device"))
        arp.readLines().drop(1).forEach { line ->
            val c = line.trim().split(Regex("\\s+"))
            if (c.size >= 6) emit(String.format("%-16s %-18s %-8s %s", c[0], c[3], c[2], c[5]))
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.netstat() {
        emit("Active Internet connections (TCP)")
        emit(String.format("%-22s %-22s %s", "Local Address", "Remote Address", "State"))
        listOf("/proc/net/tcp", "/proc/net/tcp6").forEach { path ->
            val f = File(path)
            if (f.canRead()) {
                f.readLines().drop(1).take(60).forEach { line ->
                    val c = line.trim().split(Regex("\\s+"))
                    if (c.size >= 4) {
                        emit(String.format("%-22s %-22s %s", hexToAddr(c[1]), hexToAddr(c[2]), tcpState(c[3])))
                    }
                }
            }
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.route() {
        val f = File("/proc/net/route")
        if (!f.canRead()) { emit("route: unable to read routing table"); return }
        emit(String.format("%-10s %-16s %-16s %s", "Iface", "Destination", "Gateway", "Flags"))
        f.readLines().drop(1).forEach { line ->
            val c = line.trim().split(Regex("\\s+"))
            if (c.size >= 4) {
                emit(String.format("%-10s %-16s %-16s %s", c[0], hexLeToIp(c[1]), hexLeToIp(c[2]), c[3]))
            }
        }
    }

    private fun hexToAddr(hex: String): String {
        val (addrPart, portPart) = hex.split(":").let { it[0] to it.getOrElse(1) { "0" } }
        val port = portPart.toInt(16)
        val ip = if (addrPart.length == 8) hexLeToIp(addrPart) else "[ipv6]"
        return "$ip:$port"
    }

    private fun hexLeToIp(hex: String): String {
        if (hex.length != 8) return hex
        val b = hex.chunked(2).map { it.toInt(16) }
        return "${b[3]}.${b[2]}.${b[1]}.${b[0]}" // little-endian
    }

    private fun tcpState(hex: String): String = when (hex) {
        "01" -> "ESTABLISHED"; "02" -> "SYN_SENT"; "03" -> "SYN_RECV"
        "04" -> "FIN_WAIT1"; "05" -> "FIN_WAIT2"; "06" -> "TIME_WAIT"
        "07" -> "CLOSE"; "0A" -> "LISTEN"; else -> "STATE_$hex"
    }

    // ---- generic process streaming (ping/traceroute) ----

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.streamProcess(command: List<String>) {
        runCatching {
            val process = ProcessBuilder(command).redirectErrorStream(true).start()
            process.inputStream.bufferedReader().use { reader: BufferedReader ->
                while (true) {
                    coroutineContext.ensureActive()
                    val line = reader.readLine() ?: break
                    emit(line)
                }
            }
            process.waitFor()
        }.onFailure {
            emit("** ${command.first().substringAfterLast('/')}: not available on this device (${it.message})")
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.emitHelp() {
        emit("Delta NetTools Pro — Command Terminal")
        emit("Supported commands:")
        emit("  ping <host>            ICMP echo (4 packets)")
        emit("  traceroute <host>      Trace network path")
        emit("  tracepath <host>       Trace path (no root)")
        emit("  nslookup <host>        DNS forward lookup")
        emit("  dig <host>             DNS forward lookup")
        emit("  host <host>            DNS forward lookup")
        emit("  rdns <ip>              Reverse DNS (PTR)")
        emit("  whois <domain>         WHOIS registry lookup")
        emit("  arp                    Show ARP neighbour table")
        emit("  netstat                Active TCP connections")
        emit("  route                  Kernel routing table")
        emit("  telnet <host> [port]   Banner grab")
        emit("  clear                  Clear the screen")
    }
}
