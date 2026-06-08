package com.deltaplax.nettools.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.model.PortResult
import com.deltaplax.nettools.core.network.PortScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ScanMode(val label: String) { FAST("Fast (common)"), FULL("Full (1-1024)"), CUSTOM("Custom range") }

data class PortScannerUiState(
    val host: String = "",
    val mode: ScanMode = ScanMode.FAST,
    val customRange: String = "1-1000",
    val scanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val openPorts: List<PortResult> = emptyList(),
    val error: String? = null
)

class PortScannerViewModel : ViewModel() {

    private val _state = MutableStateFlow(PortScannerUiState())
    val state: StateFlow<PortScannerUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun updateHost(v: String) = _state.update { it.copy(host = v) }
    fun updateMode(m: ScanMode) = _state.update { it.copy(mode = m) }
    fun updateRange(v: String) = _state.update { it.copy(customRange = v) }

    fun scan() {
        val s = _state.value
        if (s.scanning) return
        val host = s.host.trim()
        if (host.isEmpty()) {
            _state.update { it.copy(error = "Enter a host or IP") }
            return
        }
        val ports = portsFor(s.mode, s.customRange)
        if (ports.isEmpty()) {
            _state.update { it.copy(error = "Invalid port range") }
            return
        }

        _state.update {
            it.copy(scanning = true, error = null, openPorts = emptyList(), scannedCount = 0, totalCount = ports.size)
        }
        job = viewModelScope.launch {
            PortScanner.scan(host = host, ports = ports, includeClosed = false)
                .onCompletion { _state.update { st -> st.copy(scanning = false, scannedCount = st.totalCount) } }
                .collect { result ->
                    _state.update { st ->
                        st.copy(openPorts = (st.openPorts + result).sortedBy { p -> p.port })
                    }
                }
        }
    }

    fun stop() {
        job?.cancel()
        _state.update { it.copy(scanning = false) }
    }

    fun resultText(): String {
        val s = _state.value
        return buildString {
            appendLine("Port scan for ${s.host} (${s.mode.label})")
            appendLine("Open ports: ${s.openPorts.size}")
            s.openPorts.forEach { appendLine("${it.port}/tcp\topen\t${it.service}") }
        }
    }

    private fun portsFor(mode: ScanMode, range: String): List<Int> = when (mode) {
        ScanMode.FAST -> PortScanner.commonPorts
        ScanMode.FULL -> (1..1024).toList()
        ScanMode.CUSTOM -> parseRange(range)
    }

    private fun parseRange(range: String): List<Int> = runCatching {
        range.split(",").flatMap { part ->
            val t = part.trim()
            if (t.contains("-")) {
                val (a, b) = t.split("-").map { it.trim().toInt() }
                (a..b).toList()
            } else listOf(t.toInt())
        }.filter { it in 1..65535 }.distinct()
    }.getOrDefault(emptyList())

    companion object {
        val Factory = viewModelFactory {
            initializer { PortScannerViewModel() }
        }
    }
}
