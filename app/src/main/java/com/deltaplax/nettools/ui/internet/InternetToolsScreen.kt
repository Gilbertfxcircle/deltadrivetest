package com.deltaplax.nettools.ui.internet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.deltaplax.nettools.core.network.InternetTestEngine
import com.deltaplax.nettools.core.network.InternetTestResult
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.InfoRow
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.ToolScaffold
import kotlinx.coroutines.launch

@Composable
fun InternetToolsScreen(onBack: () -> Unit) {
    var host by remember { mutableStateOf("8.8.8.8") }
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf<InternetTestResult?>(null) }
    val scope = rememberCoroutineScope()
    val total = 10

    ToolScaffold(title = "Internet Tools", onBack = onBack) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Target host (e.g. 8.8.8.8)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    running = true
                    progress = 0
                    result = null
                    scope.launch {
                        result = InternetTestEngine.run(host = host.trim(), count = total) { progress = it }
                        running = false
                    }
                },
                enabled = !running,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (running) "Testing… ($progress/$total)" else "Run latency / jitter test")
            }

            if (running) {
                LinearProgressIndicator(
                    progress = { progress.toFloat() / total },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            result?.let { r ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 2.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionHeader("Results · ${r.host}")
                        InfoRow("Packets", "${r.received}/${r.sent} received")
                        InfoRow("Packet loss", "%.0f%%".format(r.packetLossPercent))
                        InfoRow("Latency (avg)", "%.1f ms".format(r.avgMs))
                        InfoRow("Latency (min/max)", "%.1f / %.1f ms".format(r.minMs, r.maxMs))
                        InfoRow("Jitter", "%.1f ms".format(r.jitterMs))
                        r.dnsResponseMs?.let { InfoRow("DNS response", "%.1f ms".format(it)) }
                    }
                }
            }

            Text(
                "Note: a full throughput Speed Test is on the roadmap (see Monitoring). " +
                    "Latency, jitter, packet-loss and DNS response are measured live above.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            DeltaFooter()
        }
    }
}
