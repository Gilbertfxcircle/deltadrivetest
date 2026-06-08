package com.deltaplax.nettools.ui.scanner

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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.core.model.LanHost
import com.deltaplax.nettools.ui.components.ToolScaffold

@Composable
fun NetworkScannerScreen(
    onBack: () -> Unit,
    viewModel: NetworkScannerViewModel = viewModel(factory = NetworkScannerViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScaffold(title = "Network Scanner", onBack = onBack) { modifier ->
        Column(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = state.subnet,
                    onValueChange = viewModel::updateSubnet,
                    label = { Text("Subnet (e.g. 192.168.1.0/24)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = viewModel::scan,
                        enabled = !state.scanning,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null)
                        Text("  Scan LAN")
                    }
                    if (state.scanning) {
                        OutlinedButton(onClick = viewModel::stop) {
                            Icon(Icons.Filled.Stop, contentDescription = null)
                            Text("  Stop")
                        }
                    }
                }
            }

            if (state.scanning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            Text(
                "${state.hosts.size} hosts found",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.hosts) { host -> HostCard(host) }
            }
        }
    }
}

@Composable
private fun HostCard(host: LanHost) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(host.ip, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                host.hostname?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                host.macAddress?.let {
                    Text(
                        "$it${host.vendor?.let { v -> "  ·  $v" } ?: ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            host.reachableMs?.let {
                Text("${it} ms", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
