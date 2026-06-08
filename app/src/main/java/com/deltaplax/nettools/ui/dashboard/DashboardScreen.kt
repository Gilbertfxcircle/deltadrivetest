package com.deltaplax.nettools.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.core.ads.BannerAd
import com.deltaplax.nettools.core.model.ConnectionType
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.StatusPill
import com.deltaplax.nettools.ui.components.clickableNoRipple
import com.deltaplax.nettools.ui.components.fullWidth
import com.deltaplax.nettools.ui.theme.StatusBad
import com.deltaplax.nettools.ui.theme.StatusGood

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onToolClick: (String) -> Unit,
    onSeeAllTools: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val status = state.status

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Delta NetTools Pro", fontWeight = FontWeight.Bold)
                    Text(
                        "Network diagnostics toolkit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                }
            },
            actions = {
                IconButton(onClick = viewModel::refresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary,
                titleContentColor = MaterialTheme.colorScheme.onPrimary,
                actionIconContentColor = MaterialTheme.colorScheme.onPrimary
            )
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Connection summary spans full width
            fullWidth {
                ConnectionSummaryCard(
                    type = status.connectionType,
                    online = status.isOnline,
                    loading = state.loading
                )
            }

            fullWidth { SectionHeader("Network Overview") }

            item { StatCard(Icons.Filled.Lan, "Local IP", status.localIpv4 ?: "—") }
            item {
                StatCard(
                    Icons.Filled.Public, "Public IP",
                    when {
                        state.publicIpLoading -> "Loading…"
                        state.ipInfo != null -> state.ipInfo!!.publicIp
                        else -> state.ipError ?: "—"
                    }
                )
            }
            item { StatCard(Icons.Filled.NetworkCheck, "Network Type", status.connectionType.label) }
            item {
                StatCard(
                    Icons.Filled.Wifi, "WiFi SSID",
                    status.wifiSsid ?: if (status.connectionType == ConnectionType.WIFI) "Hidden" else "—"
                )
            }
            item {
                StatCard(
                    Icons.Filled.SignalWifi4Bar, "Signal",
                    status.wifiRssi?.let { "$it dBm (${status.wifiSignalPercent ?: 0}%)" } ?: "—"
                )
            }
            item {
                StatCard(
                    Icons.Filled.Router, "Mobile",
                    status.mobileNetworkType?.let { "$it · ${status.mobileOperator ?: ""}".trim(' ', '·') } ?: "—"
                )
            }
            item { StatCard(Icons.Filled.Public, "Internet", if (status.isOnline) "Connected" else "Offline") }
            item { StatCard(Icons.Filled.Devices, "LAN Devices", status.connectedDevices.toString()) }

            fullWidth {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("Quick Access")
                    Text(
                        "All tools",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(4.dp)
                            .clickableNoRipple(onSeeAllTools)
                    )
                }
            }

            items(com.deltaplax.nettools.ui.navigation.ToolRegistry.quickAccess) { tool ->
                QuickToolButton(
                    title = tool.title,
                    icon = tool.icon,
                    onClick = { onToolClick(tool.route) }
                )
            }

            fullWidth { DeltaFooter() }
        }

        // Non-intrusive banner pinned to the bottom of the dashboard.
        BannerAd(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ConnectionSummaryCard(type: ConnectionType, online: Boolean, loading: Boolean) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Current Connection", style = MaterialTheme.typography.labelMedium)
                Text(
                    type.label,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (loading) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                StatusPill(
                    text = if (online) "ONLINE" else "OFFLINE",
                    color = if (online) StatusGood else StatusBad
                )
            }
        }
    }
}

@Composable
private fun StatCard(icon: ImageVector, label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickToolButton(title: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoRipple(onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, modifier = Modifier.size(28.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
