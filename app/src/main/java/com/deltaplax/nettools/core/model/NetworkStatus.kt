package com.deltaplax.nettools.core.model

enum class ConnectionType(val label: String) {
    WIFI("WiFi"),
    CELLULAR("Mobile Data"),
    ETHERNET("Ethernet"),
    VPN("VPN"),
    NONE("Offline")
}

/** A point-in-time snapshot of the device's network state for the dashboard. */
data class NetworkStatus(
    val connectionType: ConnectionType = ConnectionType.NONE,
    val isOnline: Boolean = false,
    val localIpv4: String? = null,
    val localIpv6: String? = null,
    val gatewayIp: String? = null,
    val subnetMask: String? = null,
    val dnsServers: List<String> = emptyList(),
    // WiFi
    val wifiSsid: String? = null,
    val wifiBssid: String? = null,
    val wifiRssi: Int? = null,
    val wifiSignalLevel: Int? = null,   // 0..4
    val wifiSignalPercent: Int? = null, // 0..100
    val wifiLinkSpeedMbps: Int? = null,
    val wifiFrequencyMhz: Int? = null,
    // Mobile
    val mobileNetworkType: String? = null,
    val mobileOperator: String? = null,
    // LAN
    val connectedDevices: Int = 0
)
