package com.deltaplax.nettools.ui.mikrotik

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.ssh.SshConnectionState
import com.deltaplax.nettools.ui.ssh.SshLineType
import com.deltaplax.nettools.ui.theme.TerminalAccent
import com.deltaplax.nettools.ui.theme.TerminalBackground
import com.deltaplax.nettools.ui.theme.TerminalError
import com.deltaplax.nettools.ui.theme.TerminalForeground
import com.deltaplax.nettools.ui.theme.TerminalTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MikroTikScreen(
    onBack: () -> Unit,
    viewModel: MikroTikViewModel = viewModel(factory = MikroTikViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val savedHosts by viewModel.savedHosts.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    ToolScaffold(
        title = "MikroTik",
        onBack = onBack,
        actions = {
            if (state.state == SshConnectionState.CONNECTED) {
                IconButton(onClick = { clipboard.setText(AnnotatedString(viewModel.transcript())) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy log")
                }
                IconButton(onClick = viewModel::disconnect) {
                    Icon(Icons.Filled.LinkOff, contentDescription = "Disconnect")
                }
            }
        }
    ) { modifier ->
        if (state.state == SshConnectionState.CONNECTED) {
            MikroSession(state, viewModel, modifier)
        } else {
            MikroConnectForm(state, savedHosts, viewModel, modifier)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MikroConnectForm(
    state: MikroTikUiState,
    savedHosts: List<com.deltaplax.nettools.data.db.entity.SavedHostEntity>,
    viewModel: MikroTikViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Connect to RouterOS over SSH. Enable the SSH service on your router " +
                "(IP → Services → ssh) and use an account with API/CLI access.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (savedHosts.isNotEmpty()) {
            SectionHeader("Saved routers")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                savedHosts.forEach { host ->
                    InputChip(
                        selected = false,
                        onClick = { viewModel.loadHost(host) },
                        label = { Text(host.label) },
                        trailingIcon = {
                            IconButton(onClick = { viewModel.deleteHost(host.id) }) {
                                Icon(Icons.Filled.LinkOff, contentDescription = "Delete", modifier = Modifier.padding(2.dp))
                            }
                        }
                    )
                }
            }
        }

        SectionHeader("Router login")
        OutlinedTextField(
            value = state.label, onValueChange = viewModel::updateLabel,
            label = { Text("Label (optional)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = state.host, onValueChange = viewModel::updateHost,
                label = { Text("Router IP") }, singleLine = true,
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = state.port, onValueChange = viewModel::updatePort,
                label = { Text("Port") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = state.username, onValueChange = viewModel::updateUsername,
            label = { Text("Username") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.password, onValueChange = viewModel::updatePassword,
            label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = viewModel::connect,
                enabled = state.state != SshConnectionState.CONNECTING,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.state == SshConnectionState.CONNECTING) "Connecting…" else "Connect")
            }
            OutlinedButton(onClick = viewModel::saveHost) { Text("Save") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MikroSession(
    state: MikroTikUiState,
    viewModel: MikroTikViewModel,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.lines.size) {
        if (state.lines.isNotEmpty()) listState.animateScrollToItem(state.lines.lastIndex)
    }

    Column(modifier = modifier.fillMaxSize()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            viewModel.quickCommands.forEach { qc ->
                AssistChip(
                    onClick = { viewModel.runCommand(qc.command) },
                    label = { Text(qc.label) }
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(TerminalBackground)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            items(state.lines) { line ->
                Text(
                    text = line.text,
                    style = TerminalTextStyle,
                    color = when (line.type) {
                        SshLineType.COMMAND -> TerminalAccent
                        SshLineType.ERROR -> TerminalError
                        SshLineType.SYSTEM -> TerminalForeground.copy(alpha = 0.7f)
                        SshLineType.OUTPUT -> TerminalForeground
                    }
                )
            }
        }
    }
}
