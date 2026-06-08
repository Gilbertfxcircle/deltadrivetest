package com.deltaplax.nettools.ui.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.network.TerminalEngine
import com.deltaplax.nettools.data.db.entity.CommandHistoryEntity
import com.deltaplax.nettools.data.repository.HistoryRepository
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LineType { COMMAND, OUTPUT, ERROR, SYSTEM }

data class TerminalLine(val text: String, val type: LineType)

data class TerminalUiState(
    val lines: List<TerminalLine> = listOf(
        TerminalLine("Delta NetTools Pro terminal — type 'help' to begin.", LineType.SYSTEM)
    ),
    val isRunning: Boolean = false
)

class TerminalViewModel(
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TerminalUiState())
    val state: StateFlow<TerminalUiState> = _state.asStateFlow()

    val savedCommands: StateFlow<List<CommandHistoryEntity>> =
        historyRepository.saved().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<CommandHistoryEntity>> =
        historyRepository.recent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var runJob: Job? = null

    fun suggestions(prefix: String): List<String> {
        if (prefix.isBlank()) return emptyList()
        val token = prefix.trimStart().substringBefore(' ').lowercase()
        if (prefix.contains(' ')) return emptyList()
        return TerminalEngine.supportedCommands.filter { it.startsWith(token) && it != token }
    }

    fun run(input: String) {
        val command = input.trim()
        if (command.isEmpty() || _state.value.isRunning) return

        if (command.equals("clear", ignoreCase = true)) {
            _state.update { it.copy(lines = emptyList()) }
            return
        }

        append(TerminalLine("$ $command", LineType.COMMAND))
        _state.update { it.copy(isRunning = true) }

        runJob = viewModelScope.launch {
            val collected = StringBuilder()
            TerminalEngine.execute(command)
                .catch { e -> append(TerminalLine("error: ${e.message}", LineType.ERROR)) }
                .onCompletion {
                    _state.update { it.copy(isRunning = false) }
                    historyRepository.record(command, collected.toString())
                }
                .collect { line ->
                    collected.appendLine(line)
                    val type = if (line.trimStart().startsWith("**") || line.contains("not found")) {
                        LineType.ERROR
                    } else {
                        LineType.OUTPUT
                    }
                    append(TerminalLine(line, type))
                }
        }
    }

    fun cancel() {
        runJob?.cancel()
        runJob = null
        _state.update { it.copy(isRunning = false) }
        append(TerminalLine("^C", LineType.SYSTEM))
    }

    fun clear() = _state.update { it.copy(lines = emptyList()) }

    fun saveCommand(command: String) {
        viewModelScope.launch {
            val id = historyRepository.record(command, "")
            historyRepository.toggleSaved(id, true)
        }
    }

    /** The full transcript as plain text (used for copy / export). */
    fun transcript(): String =
        _state.value.lines.joinToString("\n") { it.text }

    private fun append(line: TerminalLine) {
        _state.update { it.copy(lines = it.lines + line) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { TerminalViewModel(ServiceLocator.historyRepository) }
        }
    }
}
