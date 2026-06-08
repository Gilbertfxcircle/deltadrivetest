package com.deltaplax.nettools.ui.ssh

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.network.SshCredentials
import com.deltaplax.nettools.core.network.SshEngine
import com.deltaplax.nettools.data.db.entity.SavedHostEntity
import com.deltaplax.nettools.data.repository.HostRepository
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SshConnectionState { DISCONNECTED, CONNECTING, CONNECTED }

enum class SshLineType { COMMAND, OUTPUT, ERROR, SYSTEM }

data class SshLine(val text: String, val type: SshLineType)

data class SshUiState(
    val label: String = "",
    val host: String = "",
    val port: String = "22",
    val username: String = "",
    val password: String = "",
    val privateKey: String = "",
    val useKeyAuth: Boolean = false,
    val state: SshConnectionState = SshConnectionState.DISCONNECTED,
    val lines: List<SshLine> = emptyList(),
    val error: String? = null
)

class SshViewModel(
    private val engine: SshEngine,
    private val hostRepository: HostRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SshUiState())
    val state: StateFlow<SshUiState> = _state.asStateFlow()

    val savedHosts: StateFlow<List<SavedHostEntity>> =
        hostRepository.ofKind("SSH")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateLabel(v: String) = _state.update { it.copy(label = v) }
    fun updateHost(v: String) = _state.update { it.copy(host = v) }
    fun updatePort(v: String) = _state.update { it.copy(port = v.filter(Char::isDigit)) }
    fun updateUsername(v: String) = _state.update { it.copy(username = v) }
    fun updatePassword(v: String) = _state.update { it.copy(password = v) }
    fun updatePrivateKey(v: String) = _state.update { it.copy(privateKey = v) }
    fun toggleKeyAuth(on: Boolean) = _state.update { it.copy(useKeyAuth = on) }

    fun connect() {
        val s = _state.value
        if (s.host.isBlank() || s.username.isBlank()) {
            _state.update { it.copy(error = "Host and username are required") }
            return
        }
        _state.update {
            it.copy(state = SshConnectionState.CONNECTING, error = null, lines = emptyList())
        }
        append(SshLine("Connecting to ${s.username}@${s.host}:${s.port}…", SshLineType.SYSTEM))

        viewModelScope.launch {
            val credentials = SshCredentials(
                host = s.host.trim(),
                port = s.port.toIntOrNull() ?: 22,
                username = s.username.trim(),
                password = s.password.takeIf { !s.useKeyAuth },
                privateKeyPem = s.privateKey.takeIf { s.useKeyAuth && it.isNotBlank() }
            )
            engine.connect(credentials)
                .onSuccess { msg ->
                    _state.update { it.copy(state = SshConnectionState.CONNECTED) }
                    append(SshLine(msg, SshLineType.SYSTEM))
                }
                .onFailure { e ->
                    _state.update { it.copy(state = SshConnectionState.DISCONNECTED, error = e.message) }
                    append(SshLine("Connection failed: ${e.message}", SshLineType.ERROR))
                }
        }
    }

    fun runCommand(command: String) {
        val cmd = command.trim()
        if (cmd.isEmpty() || _state.value.state != SshConnectionState.CONNECTED) return
        append(SshLine("$ $cmd", SshLineType.COMMAND))
        viewModelScope.launch {
            engine.exec(cmd)
                .onSuccess { result ->
                    result.output.lines().forEach { append(SshLine(it, SshLineType.OUTPUT)) }
                }
                .onFailure { e -> append(SshLine("error: ${e.message}", SshLineType.ERROR)) }
        }
    }

    fun disconnect() {
        engine.disconnectQuietly()
        _state.update { it.copy(state = SshConnectionState.DISCONNECTED) }
        append(SshLine("Disconnected.", SshLineType.SYSTEM))
    }

    fun saveHost() {
        val s = _state.value
        if (s.host.isBlank() || s.username.isBlank()) return
        viewModelScope.launch {
            hostRepository.save(
                SavedHostEntity(
                    label = s.label.ifBlank { "${s.username}@${s.host}" },
                    host = s.host.trim(),
                    port = s.port.toIntOrNull() ?: 22,
                    username = s.username.trim(),
                    authType = if (s.useKeyAuth) "KEY" else "PASSWORD",
                    kind = "SSH"
                )
            )
        }
    }

    fun loadHost(entity: SavedHostEntity) {
        _state.update {
            it.copy(
                label = entity.label,
                host = entity.host,
                port = entity.port.toString(),
                username = entity.username,
                useKeyAuth = entity.authType == "KEY"
            )
        }
    }

    fun deleteHost(id: Long) {
        viewModelScope.launch { hostRepository.delete(id) }
    }

    fun transcript(): String = _state.value.lines.joinToString("\n") { it.text }

    private fun append(line: SshLine) = _state.update { it.copy(lines = it.lines + line) }

    override fun onCleared() {
        engine.disconnectQuietly()
        super.onCleared()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SshViewModel(SshEngine(), ServiceLocator.hostRepository) }
        }
    }
}
