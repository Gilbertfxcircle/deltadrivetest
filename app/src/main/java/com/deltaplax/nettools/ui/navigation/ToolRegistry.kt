package com.deltaplax.nettools.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.ui.graphics.vector.ImageVector

/** Logical groupings shown as section headers on the Tools screen. */
enum class ToolCategory(val title: String) {
    DIAGNOSTICS("Diagnostics & Terminal"),
    WIFI("WiFi Tools"),
    SCANNING("Scanning"),
    INTERNET("Internet & DNS"),
    SECURITY("Security"),
    UTILITIES("Calculators & Utilities"),
    VENDOR("Vendor Tools")
}

/**
 * A single tool entry. [implemented] distinguishes fully working tools from
 * scaffolded screens reserved for future expansion.
 */
data class ToolItem(
    val route: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val category: ToolCategory,
    val implemented: Boolean = true
)

/** The master list of tools, driving both the Tools grid and dashboard shortcuts. */
object ToolRegistry {

    val tools: List<ToolItem> = listOf(
        ToolItem(
            Routes.TERMINAL, "Command Terminal",
            "ping, traceroute, nslookup, dig & more",
            Icons.Filled.Terminal, ToolCategory.DIAGNOSTICS
        ),
        ToolItem(
            Routes.SSH, "SSH Client",
            "Connect to hosts, run remote commands",
            Icons.Filled.SettingsEthernet, ToolCategory.DIAGNOSTICS
        ),
        ToolItem(
            Routes.WIFI_ANALYZER, "WiFi Analyzer",
            "Channels, congestion & best channel",
            Icons.Filled.Wifi, ToolCategory.WIFI
        ),
        ToolItem(
            Routes.WIFI_SCANNER, "WiFi Scanner",
            "SSID, BSSID, security, frequency",
            Icons.Filled.WifiFind, ToolCategory.WIFI
        ),
        ToolItem(
            Routes.WIFI_SIGNAL, "Signal Meter",
            "Live dBm & signal quality",
            Icons.Filled.SignalCellularAlt, ToolCategory.WIFI
        ),
        ToolItem(
            Routes.NETWORK_SCANNER, "Network Scanner",
            "Discover LAN devices via ping sweep",
            Icons.Filled.Lan, ToolCategory.SCANNING
        ),
        ToolItem(
            Routes.PORT_SCANNER, "Port Scanner",
            "TCP port scan, fast & full",
            Icons.Filled.NetworkCheck, ToolCategory.SCANNING
        ),
        ToolItem(
            Routes.INTERNET_TOOLS, "Internet Tools",
            "Latency, jitter, DNS response",
            Icons.Filled.Speed, ToolCategory.INTERNET
        ),
        ToolItem(
            Routes.DNS_TOOLS, "DNS Tools",
            "Lookup, reverse DNS, records",
            Icons.Filled.Dns, ToolCategory.INTERNET
        ),
        ToolItem(
            Routes.IP_TOOLS, "IP Tools",
            "Public IP, geolocation, ASN",
            Icons.Filled.Public, ToolCategory.INTERNET
        ),
        ToolItem(
            Routes.SECURITY_TOOLS, "Security Tools",
            "SSL check, headers, fingerprinting",
            Icons.Filled.Security, ToolCategory.SECURITY
        ),
        ToolItem(
            Routes.CALCULATORS, "Calculators",
            "Subnet, CIDR, IPv4/IPv6, bandwidth",
            Icons.Filled.Calculate, ToolCategory.UTILITIES
        ),
        ToolItem(
            Routes.MONITORING, "Monitoring",
            "Live speed, latency & signal graphs",
            Icons.Filled.Monitor, ToolCategory.UTILITIES
        ),
        ToolItem(
            Routes.MIKROTIK, "MikroTik",
            "Router profiles & monitoring",
            Icons.Filled.Router, ToolCategory.VENDOR
        )
    )

    /** Tools surfaced as quick-access buttons on the dashboard. */
    val quickAccess: List<ToolItem> = listOf(
        tools.first { it.route == Routes.TERMINAL },
        tools.first { it.route == Routes.WIFI_ANALYZER },
        tools.first { it.route == Routes.PORT_SCANNER },
        tools.first { it.route == Routes.NETWORK_SCANNER },
        tools.first { it.route == Routes.DNS_TOOLS },
        tools.first { it.route == Routes.CALCULATORS }
    )
}
