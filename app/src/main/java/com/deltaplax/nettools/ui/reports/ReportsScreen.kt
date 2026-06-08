package com.deltaplax.nettools.ui.reports

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.core.ads.BannerAd
import com.deltaplax.nettools.core.ads.RewardedAdHelper
import com.deltaplax.nettools.core.report.ReportFormat
import com.deltaplax.nettools.data.db.entity.CommandHistoryEntity
import com.deltaplax.nettools.ui.components.DeltaFooter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel = viewModel(factory = ReportsViewModel.Factory)
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity

    // Rewarded ad used only for the "advanced" PDF export (optional, non-intrusive).
    val rewarded = remember { RewardedAdHelper(context) }
    DisposableEffect(Unit) {
        rewarded.preload()
        onDispose { }
    }

    // Launch share chooser when the VM finishes writing a report.
    LaunchShareEvents(viewModel)

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Reports", fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary,
                titleContentColor = MaterialTheme.colorScheme.onPrimary
            )
        )

        if (history.isEmpty()) {
            EmptyState(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(history, key = { it.id }) { entry ->
                    ReportRow(
                        entry = entry,
                        subtitle = viewModel.formatTimestamp(entry.timestamp),
                        onExport = { format ->
                            if (format == ReportFormat.PDF && activity != null) {
                                // Advanced export: offer a rewarded ad, then proceed regardless.
                                rewarded.showOrProceed(activity) { viewModel.export(entry, format) }
                            } else {
                                viewModel.export(entry, format)
                            }
                        }
                    )
                }
                item { DeltaFooter() }
            }
        }

        BannerAd(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LaunchShareEvents(viewModel: ReportsViewModel) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.shareEvents.collect { intent -> context.startActivity(intent) }
    }
}

@Composable
private fun ReportRow(
    entry: CommandHistoryEntity,
    subtitle: String,
    onExport: (ReportFormat) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.command, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.Download, contentDescription = "Export")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    ReportFormat.entries.forEach { format ->
                        DropdownMenuItem(
                            text = { Text("Export as ${format.name}") },
                            onClick = {
                                menuOpen = false
                                onExport(format)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.Article,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(8.dp)
        )
        Text("No reports yet", style = MaterialTheme.typography.titleMedium)
        Text(
            "Run tools like ping, traceroute or a port scan in the terminal — " +
                "results are saved here and can be exported as PDF, CSV or TXT.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
