package com.deltaplax.nettools.ui.wifi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.InfoRow
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.theme.DeltaBlue
import com.deltaplax.nettools.ui.theme.StatusBad
import com.deltaplax.nettools.ui.theme.StatusGood
import com.deltaplax.nettools.ui.theme.StatusWarn

@Composable
fun WifiSignalScreen(
    onBack: () -> Unit,
    viewModel: SignalMeterViewModel = viewModel(factory = SignalMeterViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScaffold(title = "WiFi Signal Meter", onBack = onBack) { modifier ->
        LocationPermissionGate(modifier = modifier) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val rssi = state.rssi
                val color = when {
                    rssi == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    rssi >= -67 -> StatusGood
                    rssi >= -78 -> StatusWarn
                    else -> StatusBad
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            rssi?.let { "$it dBm" } ?: "— dBm",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                        Text(
                            rssi?.let { rssiQuality(it) } ?: "Not connected to WiFi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${state.percent ?: 0}% quality",
                            style = MaterialTheme.typography.bodyMedium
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
                        Text("Live signal (last 60s)", style = MaterialTheme.typography.labelMedium)
                        SignalGraph(
                            values = state.history.map { it.rssi },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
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
                        InfoRow("SSID", state.ssid ?: "—")
                        InfoRow("Link speed", state.linkSpeed?.let { "$it Mbps" } ?: "—")
                        InfoRow("Signal", "${state.percent ?: 0}%")
                    }
                }

                DeltaFooter()
            }
        }
    }
}

/** Simple line chart of RSSI values (-100..-30 mapped to height). */
@Composable
private fun SignalGraph(values: List<Int>, modifier: Modifier = Modifier) {
    val lineColor = DeltaBlue
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minRssi = -100f
        val maxRssi = -30f
        val range = maxRssi - minRssi
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val clamped = v.toFloat().coerceIn(minRssi, maxRssi)
            val y = size.height - ((clamped - minRssi) / range) * size.height
            val x = i * stepX
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4f))
        // Baseline grid
        drawLine(
            color = lineColor.copy(alpha = 0.2f),
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 2f
        )
    }
}
