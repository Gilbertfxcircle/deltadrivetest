package com.deltaplax.nettools.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import com.deltaplax.nettools.core.model.ConnectionType
import com.deltaplax.nettools.core.model.NetworkStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface

/**
 * Reads device network state using only platform APIs (works fully offline).
 *
 * All blocking work (interface enumeration, ARP parsing) is dispatched to IO.
 */
class NetworkInfoProvider(private val context: Context) {

    private val connectivityManager: ConnectivityManager? =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    @Suppress("DEPRECATION")
    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private val telephonyManager: TelephonyManager? =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    /** Builds a complete [NetworkStatus] snapshot. */
    suspend fun snapshot(): NetworkStatus = withContext(Dispatchers.IO) {
        val network = connectivityManager?.activeNetwork
        val caps = network?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProps = network?.let { connectivityManager.getLinkProperties(it) }

        val type = resolveConnectionType(caps)
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

        var status = NetworkStatus(
            connectionType = type,
            isOnline = online,
            localIpv4 = localAddress(ipv4 = true),
            localIpv6 = localAddress(ipv4 = false),
            gatewayIp = gatewayFrom(linkProps),
            subnetMask = subnetMaskFrom(linkProps),
            dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()
        )

        if (type == ConnectionType.WIFI) {
            status = status.copy(connectedDevices = readArpDeviceCount())
            status = applyWifiInfo(status)
        }
        if (type == ConnectionType.CELLULAR) {
            status = applyMobileInfo(status)
        }
        status
    }

    private fun resolveConnectionType(caps: NetworkCapabilities?): ConnectionType = when {
        caps == null -> ConnectionType.NONE
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> ConnectionType.VPN
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.CELLULAR
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
        else -> ConnectionType.NONE
    }

    @Suppress("DEPRECATION")
    private fun applyWifiInfo(status: NetworkStatus): NetworkStatus {
        val info = wifiManager?.connectionInfo ?: return status
        val rssi = info.rssi
        val level = WifiManager.calculateSignalLevel(rssi, 5) // 0..4
        val percent = ((WifiManager.calculateSignalLevel(rssi, 101)).coerceIn(0, 100))
        // SSID is wrapped in quotes and may be <unknown ssid> without location perms.
        val ssid = info.ssid?.removeSurrounding("\"")?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
        return status.copy(
            wifiSsid = ssid,
            wifiBssid = info.bssid?.takeIf { it != "02:00:00:00:00:00" },
            wifiRssi = rssi,
            wifiSignalLevel = level,
            wifiSignalPercent = percent,
            wifiLinkSpeedMbps = info.linkSpeed.takeIf { it > 0 },
            wifiFrequencyMhz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) info.frequency else null
        )
    }

    private fun applyMobileInfo(status: NetworkStatus): NetworkStatus {
        val operator = telephonyManager?.networkOperatorName?.takeIf { it.isNotBlank() }
        val netType = runCatching { mobileNetworkTypeName() }.getOrNull()
        return status.copy(mobileOperator = operator, mobileNetworkType = netType)
    }

    @Suppress("DEPRECATION", "MissingPermission")
    private fun mobileNetworkTypeName(): String = when (telephonyManager?.dataNetworkType) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
        TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE,
        TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
        else -> "Mobile"
    }

    /** Returns the first non-loopback site-local IPv4/IPv6 address. */
    fun localAddress(ipv4: Boolean): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { addr ->
                !addr.isLoopbackAddress &&
                    if (ipv4) addr is Inet4Address else addr is Inet6Address && !addr.isLinkLocalAddress
            }
            ?.hostAddress
            ?.substringBefore('%') // strip scope id from IPv6
    }.getOrNull()

    private fun gatewayFrom(linkProps: LinkProperties?): String? =
        linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress

    private fun subnetMaskFrom(linkProps: LinkProperties?): String? {
        val prefix = linkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet4Address }
            ?.prefixLength ?: return null
        // Convert prefix length to dotted-decimal mask.
        val mask = (0xffffffffL shl (32 - prefix)) and 0xffffffffL
        return "${(mask shr 24) and 0xff}.${(mask shr 16) and 0xff}.${(mask shr 8) and 0xff}.${mask and 0xff}"
    }

    /** Best-effort count of LAN neighbours from the kernel ARP table. */
    private fun readArpDeviceCount(): Int = runCatching {
        val arp = File("/proc/net/arp")
        if (!arp.canRead()) return 0
        arp.readLines()
            .drop(1) // header
            .count { line ->
                val cols = line.trim().split(Regex("\\s+"))
                cols.size >= 4 && cols[3] != "00:00:00:00:00:00" && cols[2] != "0x0"
            }
    }.getOrDefault(0)
}
