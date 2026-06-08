package com.deltaplax.nettools.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class SpeedResult(val downloadMbps: Double, val bytes: Long, val seconds: Double)

/**
 * Lightweight download-throughput probe using a sized response from
 * Cloudflare's public speed endpoint. Streams and discards the body while
 * timing it; no data is stored.
 */
object SpeedTestEngine {

    suspend fun downloadTest(
        client: OkHttpClient,
        bytes: Long = 10_000_000L
    ): Result<SpeedResult> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://speed.cloudflare.com/__down?bytes=$bytes")
                .build()
            val tuned = client.newBuilder()
                .callTimeout(60, TimeUnit.SECONDS)
                .build()

            val start = System.nanoTime()
            var total = 0L
            tuned.newCall(request).execute().use { response ->
                val body = response.body ?: error("Empty response")
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                    }
                }
            }
            val seconds = (System.nanoTime() - start) / 1_000_000_000.0
            val mbps = if (seconds > 0) (total * 8.0) / (seconds * 1_000_000.0) else 0.0
            SpeedResult(downloadMbps = mbps, bytes = total, seconds = seconds)
        }
    }
}
