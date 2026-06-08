package com.deltaplax.nettools.ui.dns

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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.data.repository.DnsRecord
import com.deltaplax.nettools.ui.components.ToolScaffold

@Composable
fun DnsToolsScreen(
    onBack: () -> Unit,
    viewModel: DnsViewModel = viewModel(factory = DnsViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScaffold(title = "DNS Tools", onBack = onBack) { modifier ->
        Column(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::updateQuery,
                    label = { Text(if (state.reverse) "IP address" else "Domain name") },
                    singleLine = true,
                    isError = state.error != null,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reverse DNS (PTR)", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = state.reverse,
                        onCheckedChange = viewModel::toggleReverse,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                if (!state.reverse) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        viewModel.recordTypes.forEach { type ->
                            FilterChip(
                                selected = state.type == type,
                                onClick = { viewModel.updateType(type) },
                                label = { Text(type) }
                            )
                        }
                    }
                }

                Button(
                    onClick = viewModel::lookup,
                    enabled = !state.loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Text("Lookup")
                }
            }

            if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            state.error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.records) { record -> RecordCard(record) }
            }
        }
    }
}

@Composable
private fun RecordCard(record: DnsRecord) {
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
                Text(record.type, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(record.value, style = MaterialTheme.typography.bodyMedium)
            }
            Text("TTL ${record.ttl}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
