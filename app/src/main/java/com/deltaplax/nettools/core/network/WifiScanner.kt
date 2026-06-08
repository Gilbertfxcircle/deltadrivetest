package com.deltaplax.nettools.core.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.deltaplax.nettools.core.model.ChannelLoad
import com.deltaplax.nettools.core.model.WifiBand
import com.deltaplax.nettools.core.model.WifiNetwork

/**
 * Wraps [WifiManager] scan results into clean domain models and computes
 * channel/congestion analytics for the WiFi Analyzer.
 *
 * Requires ACCESS_FINE_LOCATION (and location services enabled) on Android 8+.
 */
class WifiScanner(private val context: Context) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun isWifiEnabled(): Boolean = wifiManager?.isWifiEnabled == true

    /** Triggers a scan (best effort) and returns the latest cached results. */
    @Suppress("DEPRECATION", "MissingPermission")
    fun scan(): List<WifiNetwork> {
        val mgr = wifiManager ?: return emptyList()
        if (!hasPermission()) return emptyList()
        runCatching { mgr.startScan() } // deprecated but still the only public trigger
        return mgr.scanResults.orEmpty()
            .map { it.toWifiNetwork() }
            .sortedByDescending { it.rssi }
    }

    @Suppress("DEPRECATION")
    private fun ScanResult.toWifiNetwork(): WifiNetwork {
        val freq = frequency
        val band = bandFor(freq)
        return WifiNetwork(
            ssid = SSID?.takeIf { it.isNotBlank() } ?: "<hidden>",
            bssid = BSSID ?: "—",
            rssi = level,
            frequencyMhz = freq,
            channel = channelFor(freq),
            band = band,
            security = securityFrom(capabilities),
            channelWidthMhz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) widthMhz(channelWidth) else 20
        )
    }

    private fun bandFor(freq: Int): WifiBand = when {
        freq in 2401..2495 -> WifiBand.GHZ_2_4
        freq in 5150..5895 -> WifiBand.GHZ_5
        freq in 5925..7125 -> WifiBand.GHZ_6
        else -> WifiBand.UNKNOWN
    }

    /** IEEE 802.11 channel number from centre frequency (MHz). */
    private fun channelFor(freq: Int): Int = when {
        freq == 2484 -> 14
        freq in 2412..2472 -> (freq - 2407) / 5
        freq in 5150..5895 -> (freq - 5000) / 5
        freq in 5925..7125 -> (freq - 5950) / 5
        else -> -1
    }

    private fun widthMhz(channelWidth: Int): Int = when (channelWidth) {
        ScanResult.CHANNEL_WIDTH_20MHZ -> 20
        ScanResult.CHANNEL_WIDTH_40MHZ -> 40
        ScanResult.CHANNEL_WIDTH_80MHZ -> 80
        ScanResult.CHANNEL_WIDTH_160MHZ -> 160
        ScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> 160
        else -> 20
    }

    private fun securityFrom(capabilities: String): String = when {
        capabilities.contains("WPA3") -> "WPA3"
        capabilities.contains("RSN") || capabilities.contains("WPA2") -> "WPA2"
        capabilities.contains("WPA") -> "WPA"
        capabilities.contains("WEP") -> "WEP"
        else -> "Open"
    }

    /** Aggregates networks by channel for congestion analysis. */
    fun channelLoads(networks: List<WifiNetwork>): List<ChannelLoad> =
        networks
            .filter { it.channel > 0 }
            .groupBy { it.channel to it.band }
            .map { (key, list) ->
                ChannelLoad(
                    channel = key.first,
                    band = key.second,
                    networkCount = list.size,
                    strongestRssi = list.maxOf { it.rssi }
                )
            }
            .sortedBy { it.channel }

    /**
     * Recommends the least-congested 2.4 GHz channel among the non-overlapping
     * set {1, 6, 11}, weighting by neighbour count and signal strength.
     */
    fun recommend24Channel(networks: List<WifiNetwork>): Int {
        val candidates = listOf(1, 6, 11)
        val twoFour = networks.filter { it.band == WifiBand.GHZ_2_4 }
        if (twoFour.isEmpty()) return 1
        return candidates.minByOrNull { ch ->
            twoFour.sumOf { net ->
                val distance = kotlin.math.abs(net.channel - ch)
                if (distance > 4) 0 else (5 - distance) * (net.signalPercent + 1)
            }
        } ?: 1
    }
}
