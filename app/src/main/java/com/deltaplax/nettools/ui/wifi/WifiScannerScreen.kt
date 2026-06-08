package com.deltaplax.nettools.ui.wifi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.core.model.WifiNetwork
import com.deltaplax.nettools.ui.components.InfoRow
import com.deltaplax.nettools.ui.components.StatusPill
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.theme.StatusBad
import com.deltaplax.nettools.ui.theme.StatusGood
import com.deltaplax.nettools.ui.theme.StatusWarn

@Composable
fun WifiScannerScreen(
    onBack: () -> Unit,
    viewModel: WifiScanViewModel = viewModel(factory = WifiScanViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScaffold(
        title = "WiFi Scanner",
        onBack = onBack,
        actions = {
            IconButton(onClick = viewModel::scan) {
                Icon(Icons.Filled.Refresh, contentDescription = "Rescan")
            }
        }
    ) { modifier ->
        LocationPermissionGate(modifier = modifier) {
            LaunchedEffect(Unit) { viewModel.scan() }
            Column(modifier = Modifier.fillMaxSize()) {
                if (state.scanning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                state.message?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.networks) { net -> NetworkCard(net) }
                }
            }
        }
    }
}

@Composable
private fun NetworkCard(net: WifiNetwork) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(net.ssid, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                StatusPill(
                    "${net.rssi} dBm",
                    color = when {
                        net.rssi >= -67 -> StatusGood
                        net.rssi >= -78 -> StatusWarn
                        else -> StatusBad
                    }
                )
            }
            InfoRow("BSSID", net.bssid)
            InfoRow("Security", net.security)
            InfoRow("Band / Channel", "${net.band.label} · ch ${net.channel}")
            InfoRow("Frequency", "${net.frequencyMhz} MHz")
            InfoRow("Signal", "${net.signalPercent}%  (${rssiQuality(net.rssi)})")
        }
    }
}
