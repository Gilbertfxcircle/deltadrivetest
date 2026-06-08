package com.deltaplax.nettools.ui.terminal

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deltaplax.nettools.ui.components.ToolScaffold
import com.deltaplax.nettools.ui.components.clickableNoRipple
import com.deltaplax.nettools.ui.theme.TerminalAccent
import com.deltaplax.nettools.ui.theme.TerminalBackground
import com.deltaplax.nettools.ui.theme.TerminalError
import com.deltaplax.nettools.ui.theme.TerminalForeground
import com.deltaplax.nettools.ui.theme.TerminalTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    onBack: () -> Unit,
    viewModel: TerminalViewModel = viewModel(factory = TerminalViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val saved by viewModel.savedCommands.collectAsStateWithLifecycle()

    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState()

    var input by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }

    // Auto-scroll to the latest line.
    LaunchedEffect(state.lines.size) {
        if (state.lines.isNotEmpty()) listState.animateScrollToItem(state.lines.lastIndex)
    }

    ToolScaffold(
        title = "Command Terminal",
        onBack = onBack,
        actions = {
            IconButton(onClick = { showHistory = true }) {
                Icon(Icons.Filled.History, contentDescription = "History")
            }
            IconButton(onClick = {
                clipboard.setText(AnnotatedString(viewModel.transcript()))
            }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy output")
            }
            IconButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Delta NetTools terminal output")
                    putExtra(Intent.EXTRA_TEXT, viewModel.transcript())
                }
                context.startActivity(Intent.createChooser(send, "Export results"))
            }) {
                Icon(Icons.Filled.IosShare, contentDescription = "Export")
            }
            IconButton(onClick = viewModel::clear) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear")
            }
        }
    ) { modifier ->
        Column(modifier = modifier.fillMaxSize()) {
            // Output area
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
                            LineType.COMMAND -> TerminalAccent
                            LineType.ERROR -> TerminalError
                            LineType.SYSTEM -> TerminalForeground.copy(alpha = 0.7f)
                            LineType.OUTPUT -> TerminalForeground
                        }
                    )
                }
            }

            // Autocomplete suggestions
            val suggestions = viewModel.suggestions(input)
            if (suggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { s ->
                        AssistChip(
                            onClick = { input = "$s " },
                            label = { Text(s) }
                        )
                    }
                }
            }

            // Input row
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
                    placeholder = { Text("e.g. ping 8.8.8.8") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        viewModel.run(input); input = ""
                    })
                )
                if (state.isRunning) {
                    IconButton(onClick = viewModel::cancel) {
                        Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = TerminalError)
                    }
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(4.dp))
                } else {
                    IconButton(onClick = { viewModel.run(input); input = "" }) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Run",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showHistory) {
        ModalBottomSheet(
            onDismissRequest = { showHistory = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Saved commands", style = MaterialTheme.typography.titleMedium)
                if (saved.isEmpty()) {
                    Text("None yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                saved.take(10).forEach { entry ->
                    Text(
                        entry.command,
                        style = TerminalTextStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickableNoRipple {
                                input = entry.command
                                showHistory = false
                            }
                    )
                }
                Text(
                    "Recent history",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
                history.take(15).forEach { entry ->
                    Text(
                        entry.command,
                        style = TerminalTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickableNoRipple {
                                input = entry.command
                                showHistory = false
                            }
                    )
                }
            }
        }
    }
}
