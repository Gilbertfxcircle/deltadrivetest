package com.deltaplax.nettools.ui.mikrotik

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.network.SshCredentials
import com.deltaplax.nettools.core.network.SshEngine
import com.deltaplax.nettools.data.db.entity.SavedHostEntity
import com.deltaplax.nettools.data.repository.HostRepository
import com.deltaplax.nettools.di.ServiceLocator
import com.deltaplax.nettools.ui.ssh.SshConnectionState
import com.deltaplax.nettools.ui.ssh.SshLine
import com.deltaplax.nettools.ui.ssh.SshLineType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A labelled RouterOS command exposed as a one-tap action. */
data class MikroCommand(val label: String, val command: String)

data class MikroTikUiState(
    val label: String = "",
    val host: String = "",
    val port: String = "22",
    val username: String = "admin",
    val password: String = "",
    val state: SshConnectionState = SshConnectionState.DISCONNECTED,
    val lines: List<SshLine> = emptyList(),
    val error: String? = null
)

class MikroTikViewModel(
    private val engine: SshEngine,
    private val hostRepository: HostRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MikroTikUiState())
    val state: StateFlow<MikroTikUiState> = _state.asStateFlow()

    val savedHosts: StateFlow<List<SavedHostEntity>> =
        hostRepository.ofKind("MIKROTIK")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickCommands = listOf(
        MikroCommand("System resource", "/system resource print"),
        MikroCommand("Identity", "/system identity print"),
        MikroCommand("Interfaces", "/interface print"),
        MikroCommand("IP addresses", "/ip address print"),
        MikroCommand("DHCP leases", "/ip dhcp-server lease print"),
        MikroCommand("Hotspot active", "/ip hotspot active print"),
        MikroCommand("PPPoE active", "/ppp active print"),
        MikroCommand("ARP table", "/ip arp print"),
        MikroCommand("Routes", "/ip route print"),
        MikroCommand("Ping 8.8.8.8", "/ping address=8.8.8.8 count=4")
    )

    fun updateLabel(v: String) = _state.update { it.copy(label = v) }
    fun updateHost(v: String) = _state.update { it.copy(host = v) }
    fun updatePort(v: String) = _state.update { it.copy(port = v.filter(Char::isDigit)) }
    fun updateUsername(v: String) = _state.update { it.copy(username = v) }
    fun updatePassword(v: String) = _state.update { it.copy(password = v) }

    fun connect() {
        val s = _state.value
        if (s.host.isBlank() || s.username.isBlank()) {
            _state.update { it.copy(error = "Host and username are required") }
            return
        }
        _state.update { it.copy(state = SshConnectionState.CONNECTING, error = null, lines = emptyList()) }
        append(SshLine("Connecting to RouterOS ${s.username}@${s.host}:${s.port}…", SshLineType.SYSTEM))
        viewModelScope.launch {
            engine.connect(
                SshCredentials(
                    host = s.host.trim(),
                    port = s.port.toIntOrNull() ?: 22,
                    username = s.username.trim(),
                    password = s.password
                )
            )
                .onSuccess {
                    _state.update { it.copy(state = SshConnectionState.CONNECTED) }
                    append(SshLine(it, SshLineType.SYSTEM))
                    runCommand("/system identity print")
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
        append(SshLine("> $cmd", SshLineType.COMMAND))
        viewModelScope.launch {
            engine.exec(cmd)
                .onSuccess { result -> result.output.lines().forEach { append(SshLine(it, SshLineType.OUTPUT)) } }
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
        if (s.host.isBlank()) return
        viewModelScope.launch {
            hostRepository.save(
                SavedHostEntity(
                    label = s.label.ifBlank { "RouterOS ${s.host}" },
                    host = s.host.trim(),
                    port = s.port.toIntOrNull() ?: 22,
                    username = s.username.trim(),
                    authType = "PASSWORD",
                    kind = "MIKROTIK"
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
                username = entity.username
            )
        }
    }

    fun deleteHost(id: Long) = viewModelScope.launch { hostRepository.delete(id) }

    fun transcript(): String = _state.value.lines.joinToString("\n") { it.text }

    private fun append(line: SshLine) = _state.update { it.copy(lines = it.lines + line) }

    override fun onCleared() {
        engine.disconnectQuietly()
        super.onCleared()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MikroTikViewModel(SshEngine(), ServiceLocator.hostRepository) }
        }
    }
}
