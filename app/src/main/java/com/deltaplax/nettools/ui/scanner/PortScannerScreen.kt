package com.deltaplax.nettools.ui.scanner

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.core.model.PortResult
import com.deltaplax.nettools.ui.components.StatusPill
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.theme.StatusGood

@Composable
fun PortScannerScreen(
    onBack: () -> Unit,
    viewModel: PortScannerViewModel = viewModel(factory = PortScannerViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ToolScaffold(
        title = "Port Scanner",
        onBack = onBack,
        actions = {
            IconButton(
                enabled = state.openPorts.isNotEmpty(),
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Delta NetTools port scan")
                        putExtra(Intent.EXTRA_TEXT, viewModel.resultText())
                    }
                    context.startActivity(Intent.createChooser(send, "Export results"))
                }
            ) {
                Icon(Icons.Filled.IosShare, contentDescription = "Export")
            }
        }
    ) { modifier ->
        Column(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = state.host,
                    onValueChange = viewModel::updateHost,
                    label = { Text("Host or IP (e.g. 192.168.1.1)") },
                    singleLine = true,
                    isError = state.error != null,
                    supportingText = state.error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScanMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.mode == mode,
                            onClick = { viewModel.updateMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                if (state.mode == ScanMode.CUSTOM) {
                    OutlinedTextField(
                        value = state.customRange,
                        onValueChange = viewModel::updateRange,
                        label = { Text("Ports (e.g. 20-25,80,443)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }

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
                        Text("  Start scan")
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
                "${state.openPorts.size} open ports" +
                    if (state.totalCount > 0) " · scanned ${state.totalCount}" else "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.openPorts) { port -> PortCard(port) }
            }
        }
    }
}

@Composable
private fun PortCard(port: PortResult) {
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
            Column {
                Text("${port.port}/tcp", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                Text(port.service, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(port.status.name, color = StatusGood)
        }
    }
}
