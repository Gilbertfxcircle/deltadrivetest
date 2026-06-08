package com.deltaplax.nettools.ui.calculators

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.deltaplax.nettools.core.calc.BandwidthCalculator
import com.deltaplax.nettools.core.calc.Ipv6Util
import com.deltaplax.nettools.core.calc.SubnetCalculator
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.InfoRow
import com.deltaplax.nettools.ui.components.ToolScaffold

private enum class CalcTab(val label: String) {
    SUBNET("Subnet / CIDR"), BANDWIDTH("Bandwidth"), LATENCY("Latency"), IPV6("IPv6")
}

@Composable
fun CalculatorsScreen(onBack: () -> Unit) {
    var tab by remember { mutableStateOf(CalcTab.SUBNET) }

    ToolScaffold(title = "Calculators", onBack = onBack) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcTab.entries.forEach { t ->
                    FilterChip(
                        selected = tab == t,
                        onClick = { tab = t },
                        label = { Text(t.label) }
                    )
                }
            }

            Column(modifier = Modifier.padding(top = 16.dp)) {
                when (tab) {
                    CalcTab.SUBNET -> SubnetCalc()
                    CalcTab.BANDWIDTH -> BandwidthCalc()
                    CalcTab.LATENCY -> LatencyCalc()
                    CalcTab.IPV6 -> Ipv6Calc()
                }
            }

            DeltaFooter()
        }
    }
}

@Composable
private fun ResultCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun SubnetCalc() {
    var input by remember { mutableStateOf("192.168.1.10/24") }
    val result = remember(input) { runCatching { SubnetCalculator.parse(input) } }

    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        label = { Text("IP / CIDR (e.g. 192.168.1.10/24)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    result.fold(
        onSuccess = { r ->
            ResultCard {
                InfoRow("Network", r.networkAddress)
                InfoRow("Broadcast", r.broadcastAddress)
                InfoRow("Netmask", r.netmask)
                InfoRow("Wildcard", r.wildcard)
                InfoRow("CIDR", r.cidr)
                InfoRow("Host range", "${r.firstHost} – ${r.lastHost}")
                InfoRow("Usable hosts", r.usableHosts.toString())
                InfoRow("Total addresses", r.totalAddresses.toString())
                InfoRow("Class", r.ipClass)
                InfoRow("Scope", if (r.isPrivate) "Private" else "Public")
                InfoRow("Binary mask", r.binaryMask)
            }
        },
        onFailure = {
            ErrorText(it.message ?: "Invalid input")
        }
    )
}

@Composable
private fun BandwidthCalc() {
    var sizeMb by remember { mutableStateOf("1024") }
    var mbps by remember { mutableStateOf("100") }
    val seconds = remember(sizeMb, mbps) {
        val s = sizeMb.toDoubleOrNull() ?: 0.0
        val r = mbps.toDoubleOrNull() ?: 0.0
        BandwidthCalculator.transferTimeSeconds(s, r)
    }

    OutlinedTextField(
        value = sizeMb,
        onValueChange = { sizeMb = it },
        label = { Text("File size (MB)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = mbps,
        onValueChange = { mbps = it },
        label = { Text("Throughput (Mbps)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    )
    ResultCard {
        InfoRow("Transfer time", BandwidthCalculator.formatDuration(seconds))
        InfoRow("In seconds", if (seconds.isFinite()) "%.2f s".format(seconds) else "∞")
        val in1min = BandwidthCalculator.dataTransferredMB(mbps.toDoubleOrNull() ?: 0.0, 60.0)
        InfoRow("Transferable in 60s", "%.1f MB".format(in1min))
    }
}

@Composable
private fun LatencyCalc() {
    var distance by remember { mutableStateOf("1000") }
    val oneWay = remember(distance) {
        BandwidthCalculator.propagationDelayMs(distance.toDoubleOrNull() ?: 0.0)
    }
    OutlinedTextField(
        value = distance,
        onValueChange = { distance = it },
        label = { Text("Link distance (km)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    ResultCard {
        InfoRow("One-way (fibre)", "%.2f ms".format(oneWay))
        InfoRow("Round-trip (RTT)", "%.2f ms".format(oneWay * 2))
        Text(
            "Assumes ~200,000 km/s propagation in fibre (≈⅔ c).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun Ipv6Calc() {
    var input by remember { mutableStateOf("2001:db8::1/64") }
    val result = remember(input) { runCatching { Ipv6Util.analyze(input) } }
    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        label = { Text("IPv6 address (optional /prefix)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    result.fold(
        onSuccess = { r ->
            ResultCard {
                InfoRow("Expanded", r.expanded)
                InfoRow("Compressed", r.compressed)
                InfoRow("Type", r.type)
                r.prefix?.let { InfoRow("Prefix", "/$it") }
                InfoRow("Addresses in prefix", r.addressCount)
            }
        },
        onFailure = { ErrorText(it.message ?: "Invalid IPv6 address") }
    )
}

@Composable
private fun ErrorText(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 12.dp)
    )
}
