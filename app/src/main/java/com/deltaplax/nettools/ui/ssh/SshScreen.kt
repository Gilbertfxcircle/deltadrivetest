package com.deltaplax.nettools.ui.ssh

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.theme.TerminalAccent
import com.deltaplax.nettools.ui.theme.TerminalBackground
import com.deltaplax.nettools.ui.theme.TerminalError
import com.deltaplax.nettools.ui.theme.TerminalForeground
import com.deltaplax.nettools.ui.theme.TerminalTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SshScreen(
    onBack: () -> Unit,
    viewModel: SshViewModel = viewModel(factory = SshViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val savedHosts by viewModel.savedHosts.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    ToolScaffold(
        title = "SSH Client",
        onBack = onBack,
        actions = {
            if (state.state == SshConnectionState.CONNECTED) {
                IconButton(onClick = { clipboard.setText(AnnotatedString(viewModel.transcript())) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy session log")
                }
                IconButton(onClick = viewModel::disconnect) {
                    Icon(Icons.Filled.LinkOff, contentDescription = "Disconnect")
                }
            }
        }
    ) { modifier ->
        if (state.state == SshConnectionState.CONNECTED) {
            SshSession(
                lines = state.lines,
                onRun = viewModel::runCommand,
                modifier = modifier
            )
        } else {
            SshConnectForm(
                state = state,
                savedHosts = savedHosts,
                onLoad = viewModel::loadHost,
                onDelete = viewModel::deleteHost,
                viewModel = viewModel,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SshConnectForm(
    state: SshUiState,
    savedHosts: List<com.deltaplax.nettools.data.db.entity.SavedHostEntity>,
    onLoad: (com.deltaplax.nettools.data.db.entity.SavedHostEntity) -> Unit,
    onDelete: (Long) -> Unit,
    viewModel: SshViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (savedHosts.isNotEmpty()) {
            SectionHeader("Saved hosts")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                savedHosts.forEach { host ->
                    InputChip(
                        selected = false,
                        onClick = { onLoad(host) },
                        label = { Text(host.label) },
                        trailingIcon = {
                            IconButton(onClick = { onDelete(host.id) }) {
                                Icon(Icons.Filled.LinkOff, contentDescription = "Delete", modifier = Modifier.padding(2.dp))
                            }
                        }
                    )
                }
            }
        }

        SectionHeader("Connection")
        OutlinedTextField(
            value = state.label, onValueChange = viewModel::updateLabel,
            label = { Text("Label (optional)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = state.host, onValueChange = viewModel::updateHost,
                label = { Text("Host") }, singleLine = true,
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = state.port, onValueChange = viewModel::updatePort,
                label = { Text("Port") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = state.username, onValueChange = viewModel::updateUsername,
            label = { Text("Username") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Use private key", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = state.useKeyAuth, onCheckedChange = viewModel::toggleKeyAuth)
        }

        if (state.useKeyAuth) {
            OutlinedTextField(
                value = state.privateKey, onValueChange = viewModel::updatePrivateKey,
                label = { Text("Private key (PEM)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3, maxLines = 6
            )
        } else {
            OutlinedTextField(
                value = state.password, onValueChange = viewModel::updatePassword,
                label = { Text("Password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }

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
            OutlinedButton(onClick = viewModel::saveHost) { Text("Save host") }
        }

        Text(
            "Credentials are kept in memory for this session only and are never written to storage.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SshSession(
    lines: List<SshLine>,
    onRun: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(TerminalBackground)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            items(lines) { line ->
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Remote command e.g. uname -a") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onRun(input); input = "" })
            )
            IconButton(onClick = { onRun(input); input = "" }) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Run",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
