package com.deltaplax.nettools.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideIntoContainer
import androidx.compose.animation.slideOutOfContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.deltaplax.nettools.ui.calculators.CalculatorsScreen
import com.deltaplax.nettools.ui.dashboard.DashboardScreen
import com.deltaplax.nettools.ui.dns.DnsToolsScreen
import com.deltaplax.nettools.ui.internet.InternetToolsScreen
import com.deltaplax.nettools.ui.ip.IpToolsScreen
import com.deltaplax.nettools.ui.mikrotik.MikroTikScreen
import com.deltaplax.nettools.ui.monitoring.MonitoringScreen
import com.deltaplax.nettools.ui.reports.ReportsScreen
import com.deltaplax.nettools.ui.scanner.NetworkScannerScreen
import com.deltaplax.nettools.ui.scanner.PortScannerScreen
import com.deltaplax.nettools.ui.security.SecurityToolsScreen
import com.deltaplax.nettools.ui.settings.SettingsScreen
import com.deltaplax.nettools.ui.ssh.SshScreen
import com.deltaplax.nettools.ui.terminal.TerminalScreen
import com.deltaplax.nettools.ui.tools.ToolsScreen
import com.deltaplax.nettools.ui.wifi.WifiAnalyzerScreen
import com.deltaplax.nettools.ui.wifi.WifiScannerScreen
import com.deltaplax.nettools.ui.wifi.WifiSignalScreen

/**
 * Central navigation graph. Top-level destinations show the bottom bar; tool
 * detail screens slide in with a subtle horizontal animation.
 */
@Composable
fun DeltaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(280)) +
                fadeIn(tween(280))
        },
        exitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(220)) +
                fadeOut(tween(220))
        },
        popEnterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(280)) +
                fadeIn(tween(280))
        },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(220)) +
                fadeOut(tween(220))
        }
    ) {
        val open: (String) -> Unit = { route -> navController.navigate(route) }
        val back: () -> Unit = { navController.popBackStack() }

        // ---- Top level ----
        composable(Routes.DASHBOARD) {
            DashboardScreen(onToolClick = open, onSeeAllTools = { open(Routes.TOOLS) })
        }
        composable(Routes.TOOLS) { ToolsScreen(onToolClick = open) }
        composable(Routes.REPORTS) { ReportsScreen() }
        composable(Routes.SETTINGS) { SettingsScreen() }

        // ---- Tool detail screens ----
        composable(Routes.TERMINAL) { TerminalScreen(onBack = back) }
        composable(Routes.SSH) { SshScreen(onBack = back) }
        composable(Routes.WIFI_ANALYZER) { WifiAnalyzerScreen(onBack = back) }
        composable(Routes.WIFI_SCANNER) { WifiScannerScreen(onBack = back) }
        composable(Routes.WIFI_SIGNAL) { WifiSignalScreen(onBack = back) }
        composable(Routes.NETWORK_SCANNER) { NetworkScannerScreen(onBack = back) }
        composable(Routes.PORT_SCANNER) { PortScannerScreen(onBack = back) }
        composable(Routes.INTERNET_TOOLS) { InternetToolsScreen(onBack = back) }
        composable(Routes.DNS_TOOLS) { DnsToolsScreen(onBack = back) }
        composable(Routes.IP_TOOLS) { IpToolsScreen(onBack = back) }
        composable(Routes.SECURITY_TOOLS) { SecurityToolsScreen(onBack = back) }
        composable(Routes.CALCULATORS) { CalculatorsScreen(onBack = back) }
        composable(Routes.MONITORING) { MonitoringScreen(onBack = back) }
        composable(Routes.MIKROTIK) { MikroTikScreen(onBack = back) }
    }
}
