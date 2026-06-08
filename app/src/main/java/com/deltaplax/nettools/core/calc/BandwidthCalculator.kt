package com.deltaplax.nettools.core.calc

/** Bandwidth / data-transfer and latency helpers. */
object BandwidthCalculator {

    /** Time (seconds) to transfer [sizeMB] megabytes at [mbps] megabits/sec. */
    fun transferTimeSeconds(sizeMB: Double, mbps: Double): Double {
        if (mbps <= 0) return Double.POSITIVE_INFINITY
        val megabits = sizeMB * 8.0
        return megabits / mbps
    }

    /** Data (MB) transferable in [seconds] at [mbps]. */
    fun dataTransferredMB(mbps: Double, seconds: Double): Double = (mbps * seconds) / 8.0

    /** Formats a duration in seconds into h/m/s. */
    fun formatDuration(seconds: Double): String {
        if (seconds.isInfinite()) return "∞"
        val total = seconds.toLong()
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return buildString {
            if (h > 0) append("${h}h ")
            if (h > 0 || m > 0) append("${m}m ")
            append("${s}s")
        }.trim()
    }

    /**
     * Estimates one-way and round-trip transmission delay (ms) over a link of
     * [distanceKm] assuming propagation at ~2/3 c in fibre (~200,000 km/s).
     */
    fun propagationDelayMs(distanceKm: Double): Double = (distanceKm / 200_000.0) * 1000.0
}
