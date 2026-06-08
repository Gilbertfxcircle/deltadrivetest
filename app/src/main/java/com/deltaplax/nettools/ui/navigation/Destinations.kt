package com.deltaplax.nettools.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.vector.ImageVector

/** Top-level routes reachable from the bottom navigation bar. */
object Routes {
    const val DASHBOARD = "dashboard"
    const val TOOLS = "tools"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"

    // Tool detail routes
    const val TERMINAL = "tool/terminal"
    const val SSH = "tool/ssh"
    const val WIFI_ANALYZER = "tool/wifi_analyzer"
    const val WIFI_SCANNER = "tool/wifi_scanner"
    const val WIFI_SIGNAL = "tool/wifi_signal"
    const val NETWORK_SCANNER = "tool/network_scanner"
    const val PORT_SCANNER = "tool/port_scanner"
    const val INTERNET_TOOLS = "tool/internet"
    const val DNS_TOOLS = "tool/dns"
    const val IP_TOOLS = "tool/ip"
    const val SECURITY_TOOLS = "tool/security"
    const val CALCULATORS = "tool/calculators"
    const val MONITORING = "tool/monitoring"
    const val MIKROTIK = "tool/mikrotik"
}

/** Bottom navigation entries. */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD(Routes.DASHBOARD, "Dashboard", Icons.Filled.Dashboard),
    TOOLS(Routes.TOOLS, "Tools", Icons.Filled.Widgets),
    REPORTS(Routes.REPORTS, "Reports", Icons.Filled.Article),
    SETTINGS(Routes.SETTINGS, "Settings", Icons.Filled.Settings)
}
