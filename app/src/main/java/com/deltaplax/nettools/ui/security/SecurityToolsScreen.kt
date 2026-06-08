package com.deltaplax.nettools.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.deltaplax.nettools.core.network.HeaderReport
import com.deltaplax.nettools.core.network.SslCertInfo
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.InfoRow
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.StatusPill
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.theme.StatusBad
import com.deltaplax.nettools.ui.theme.StatusGood
import com.deltaplax.nettools.ui.theme.StatusWarn

@Composable
fun SecurityToolsScreen(
    onBack: () -> Unit,
    viewModel: SecurityViewModel = viewModel(factory = SecurityViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScaffold(title = "Security Tools", onBack = onBack) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.host,
                onValueChange = viewModel::updateHost,
                label = { Text("Host or URL (e.g. example.com)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = viewModel::scan,
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.loading) "Scanning…" else "Analyze TLS & headers")
            }

            if (state.loading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator(strokeWidth = 2.dp) }
            }

            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            state.cert?.let { CertCard(it) }
            state.headers?.let { HeaderCard(it) }

            DeltaFooter()
        }
    }
}

@Composable
private fun CertCard(cert: SslCertInfo) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("SSL/TLS Certificate")
                val expiringSoon = cert.daysUntilExpiry in 0..14
                StatusPill(
                    when {
                        cert.expired -> "EXPIRED"
                        expiringSoon -> "EXPIRES SOON"
                        else -> "VALID"
                    },
                    color = when {
                        cert.expired -> StatusBad
                        expiringSoon -> StatusWarn
                        else -> StatusGood
                    }
                )
            }
            InfoRow("Subject", shorten(cert.subject))
            InfoRow("Issuer", shorten(cert.issuer))
            InfoRow("Valid from", cert.validFrom)
            InfoRow("Valid to", cert.validTo)
            InfoRow("Expires in", "${cert.daysUntilExpiry} days")
            InfoRow("Protocol", cert.protocol)
            InfoRow("Cipher", cert.cipherSuite)
            InfoRow("Signature", cert.signatureAlgorithm)
            if (cert.sans.isNotEmpty()) {
                InfoRow("SANs", cert.sans.take(4).joinToString(", ") + if (cert.sans.size > 4) " …" else "")
            }
        }
    }
}

@Composable
private fun HeaderCard(report: HeaderReport) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("Security headers")
                GradeBadge(report.grade)
            }
            report.server?.let { InfoRow("Server", it) }
            InfoRow("HTTP status", report.statusCode.toString())
            report.headers.forEach { header ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (header.present) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                        contentDescription = null,
                        tint = if (header.present) StatusGood else StatusBad,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(header.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        header.value?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeBadge(grade: String) {
    val color = when (grade) {
        "A" -> StatusGood
        "B", "C" -> StatusWarn
        else -> StatusBad
    }
    Box(
        modifier = Modifier.size(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(shape = CircleShape, color = color.copy(alpha = 0.15f), contentColor = color) {
            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Text(grade, fontWeight = FontWeight.Bold, color = color)
            }
        }
    }
}

private fun shorten(dn: String): String =
    dn.split(",").firstOrNull { it.trim().startsWith("CN=") }?.trim()?.removePrefix("CN=") ?: dn
