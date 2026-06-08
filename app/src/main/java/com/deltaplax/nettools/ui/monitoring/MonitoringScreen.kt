package com.deltaplax.nettools.ui.monitoring

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.InfoRow
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.theme.DeltaBlue
import com.deltaplax.nettools.ui.theme.StatusGood

@Composable
fun MonitoringScreen(
    onBack: () -> Unit,
    viewModel: MonitoringViewModel = viewModel(factory = MonitoringViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScaffold(title = "Monitoring", onBack = onBack) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard("Latency", state.latestLatencyMs?.let { "%.0f ms".format(it) } ?: "—", Modifier.weight(1f))
                MetricCard("Packet loss", "%.0f%%".format(state.packetLossPercent), Modifier.weight(1f))
                MetricCard("Signal", state.latestRssi?.let { "$it dBm" } ?: "—", Modifier.weight(1f))
            }

            Button(
                onClick = viewModel::toggleMonitoring,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(if (state.monitoring) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                Text(if (state.monitoring) "  Stop monitoring" else "  Start monitoring")
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SectionHeader("Latency (ms)")
                    LineGraph(
                        values = state.latencyHistory,
                        color = DeltaBlue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .padding(top = 8.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SectionHeader("Signal (dBm)")
                    LineGraph(
                        values = state.rssiHistory.map { it.toDouble() },
                        color = StatusGood,
                        minOverride = -100.0,
                        maxOverride = -30.0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .padding(top = 8.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader("Download speed test")
                    state.speedResult?.let { r ->
                        InfoRow("Download", "%.1f Mbps".format(r.downloadMbps))
                        InfoRow("Transferred", "%.1f MB".format(r.bytes / 1_000_000.0))
                        InfoRow("Duration", "%.1f s".format(r.seconds))
                    }
                    OutlinedButton(
                        onClick = viewModel::runSpeedTest,
                        enabled = !state.speedTesting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        if (state.speedTesting) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(18.dp))
                            Text("  Testing…")
                        } else {
                            Text("Run speed test")
                        }
                    }
                }
            }

            Text(
                "Samples are recorded to the local database for historical analysis.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            DeltaFooter()
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun LineGraph(
    values: List<Double>,
    color: Color,
    modifier: Modifier = Modifier,
    minOverride: Double? = null,
    maxOverride: Double? = null
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val min = minOverride ?: (values.min().coerceAtMost(0.0))
        val max = maxOverride ?: (values.max().coerceAtLeast(min + 1.0))
        val range = (max - min).coerceAtLeast(1.0)
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val clamped = v.coerceIn(min, max)
            val y = size.height - ((clamped - min) / range * size.height).toFloat()
            val x = i * stepX
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 4f))
    }
}
