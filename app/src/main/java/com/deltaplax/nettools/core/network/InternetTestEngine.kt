package com.deltaplax.nettools.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import kotlin.math.abs

data class InternetTestResult(
    val host: String,
    val sent: Int,
    val received: Int,
    val packetLossPercent: Double,
    val minMs: Double,
    val avgMs: Double,
    val maxMs: Double,
    val jitterMs: Double,
    val dnsResponseMs: Double?
)

/**
 * Measures latency, jitter, packet loss and DNS response time using
 * [InetAddress.isReachable] (ICMP/echo where permitted). No root required.
 */
object InternetTestEngine {

    suspend fun run(
        host: String = "8.8.8.8",
        count: Int = 10,
        timeoutMs: Int = 1500,
        onProgress: (Int) -> Unit = {}
    ): InternetTestResult = withContext(Dispatchers.IO) {
        val rtts = mutableListOf<Double>()
        val target = InetAddress.getByName(host)

        repeat(count) { i ->
            val start = System.nanoTime()
            val reachable = runCatching { target.isReachable(timeoutMs) }.getOrDefault(false)
            if (reachable) {
                rtts += (System.nanoTime() - start) / 1_000_000.0
            }
            onProgress(i + 1)
        }

        val received = rtts.size
        val loss = ((count - received).toDouble() / count) * 100.0
        val avg = if (rtts.isNotEmpty()) rtts.average() else 0.0
        val min = rtts.minOrNull() ?: 0.0
        val max = rtts.maxOrNull() ?: 0.0
        val jitter = if (rtts.size > 1) {
            rtts.zipWithNext { a, b -> abs(b - a) }.average()
        } else 0.0

        val dnsMs = runCatching {
            val t0 = System.nanoTime()
            InetAddress.getByName("example.com")
            (System.nanoTime() - t0) / 1_000_000.0
        }.getOrNull()

        InternetTestResult(
            host = host,
            sent = count,
            received = received,
            packetLossPercent = loss,
            minMs = min,
            avgMs = avg,
            maxMs = max,
            jitterMs = jitter,
            dnsResponseMs = dnsMs
        )
    }
}
