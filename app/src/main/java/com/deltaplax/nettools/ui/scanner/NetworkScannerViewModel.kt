package com.deltaplax.nettools.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.model.LanHost
import com.deltaplax.nettools.core.network.LanScanner
import com.deltaplax.nettools.core.network.NetworkInfoProvider
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NetworkScannerUiState(
    val subnet: String = "",
    val scanning: Boolean = false,
    val hosts: List<LanHost> = emptyList()
)

class NetworkScannerViewModel(
    private val lanScanner: LanScanner,
    private val networkInfoProvider: NetworkInfoProvider
) : ViewModel() {

    private val _state = MutableStateFlow(NetworkScannerUiState())
    val state: StateFlow<NetworkScannerUiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        // Pre-fill the subnet from the current connection (e.g. 192.168.1).
        viewModelScope.launch {
            val subnet = networkInfoProvider.localAddress(ipv4 = true)?.substringBeforeLast('.')
            if (subnet != null) _state.update { it.copy(subnet = "$subnet.0/24") }
        }
    }

    fun updateSubnet(value: String) = _state.update { it.copy(subnet = value) }

    fun scan() {
        if (_state.value.scanning) return
        val base = parseBaseSubnet(_state.value.subnet)
        _state.update { it.copy(scanning = true, hosts = emptyList()) }
        job = viewModelScope.launch {
            lanScanner.scan(baseSubnet = base)
                .onCompletion { _state.update { s -> s.copy(scanning = false) } }
                .collect { host ->
                    _state.update { s ->
                        s.copy(hosts = (s.hosts + host).distinctBy { it.ip }.sortedBy { ipKey(it.ip) })
                    }
                }
        }
    }

    /** Extracts the first three octets ("192.168.1") from any user input form. */
    private fun parseBaseSubnet(input: String): String? {
        val octets = input.substringBefore('/').trim().split('.').filter { it.isNotBlank() }
        return if (octets.size >= 3) octets.take(3).joinToString(".") else null
    }

    fun stop() {
        job?.cancel()
        _state.update { it.copy(scanning = false) }
    }

    private fun ipKey(ip: String): Int =
        ip.substringAfterLast('.').toIntOrNull() ?: 0

    companion object {
        val Factory = viewModelFactory {
            initializer {
                NetworkScannerViewModel(ServiceLocator.lanScanner, ServiceLocator.networkInfoProvider)
            }
        }
    }
}
