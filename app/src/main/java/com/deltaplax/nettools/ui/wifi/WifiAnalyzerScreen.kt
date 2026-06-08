package com.deltaplax.nettools.ui.wifi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.core.model.ChannelLoad
import com.deltaplax.nettools.core.model.WifiBand
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.theme.DeltaBlue
import com.deltaplax.nettools.ui.theme.StatusGood

@Composable
fun WifiAnalyzerScreen(
    onBack: () -> Unit,
    viewModel: WifiScanViewModel = viewModel(factory = WifiScanViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScaffold(
        title = "WiFi Analyzer",
        onBack = onBack,
        actions = {
            IconButton(onClick = viewModel::scan) {
                Icon(Icons.Filled.Refresh, contentDescription = "Rescan")
            }
        }
    ) { modifier ->
        LocationPermissionGate(modifier = modifier) {
            LaunchedEffect(Unit) { viewModel.scan() }
            val maxCount = (state.channelLoads.maxOfOrNull { it.networkCount } ?: 1).coerceAtLeast(1)

            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.scanning) {
                    item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                }
                item {
                    RecommendationCard(
                        channel = state.recommended24Channel,
                        networkCount = state.networks.size
                    )
                }

                bandSection("2.4 GHz Analysis", state.channelLoads.filter { it.band == WifiBand.GHZ_2_4 }, maxCount)
                bandSection("5 GHz Analysis", state.channelLoads.filter { it.band == WifiBand.GHZ_5 }, maxCount)
                val sixGhz = state.channelLoads.filter { it.band == WifiBand.GHZ_6 }
                if (sixGhz.isNotEmpty()) bandSection("6 GHz Analysis", sixGhz, maxCount)

                item { DeltaFooter() }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.bandSection(
    title: String,
    loads: List<ChannelLoad>,
    maxCount: Int
) {
    item(key = title) { SectionHeader(title, modifier = Modifier.padding(top = 8.dp)) }
    if (loads.isEmpty()) {
        item(key = "$title-empty") {
            Text(
                "No networks detected on this band.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    } else {
        items(loads.size, key = { "$title-${loads[it].channel}" }) { i ->
            ChannelBar(loads[i], maxCount)
        }
    }
}

@Composable
private fun ChannelBar(load: ChannelLoad, maxCount: Int) {
    val fraction = (load.networkCount.toFloat() / maxCount).coerceIn(0.05f, 1f)
    val congested = load.networkCount >= 3
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "ch ${load.channel}",
            modifier = Modifier.width(54.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .height(20.dp)
                .fillMaxWidth(fraction)
                .clip(RoundedCornerShape(6.dp))
                .background(if (congested) MaterialTheme.colorScheme.error else DeltaBlue)
        )
        Text(
            "  ${load.networkCount} · ${load.strongestRssi} dBm",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecommendationCard(channel: Int?, networkCount: Int) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Best 2.4 GHz Channel", style = MaterialTheme.typography.labelMedium)
            Text(
                channel?.let { "Channel $it" } ?: "—",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = StatusGood
            )
            Text(
                "$networkCount networks detected nearby",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
