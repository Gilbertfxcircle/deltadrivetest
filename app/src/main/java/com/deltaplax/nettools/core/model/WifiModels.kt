package com.deltaplax.nettools.core.model

/** A scanned WiFi access point. */
data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val rssi: Int,
    val frequencyMhz: Int,
    val channel: Int,
    val band: WifiBand,
    val security: String,
    val channelWidthMhz: Int = 20
) {
    /** Signal quality as a 0..100 percentage (RSSI -100..-50 mapped). */
    val signalPercent: Int
        get() = ((rssi + 100) * 2).coerceIn(0, 100)
}

enum class WifiBand(val label: String) { GHZ_2_4("2.4 GHz"), GHZ_5("5 GHz"), GHZ_6("6 GHz"), UNKNOWN("—") }

/** Per-channel congestion summary for the analyzer. */
data class ChannelLoad(
    val channel: Int,
    val band: WifiBand,
    val networkCount: Int,
    val strongestRssi: Int
)
