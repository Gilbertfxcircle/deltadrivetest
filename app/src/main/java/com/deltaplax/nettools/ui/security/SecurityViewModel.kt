package com.deltaplax.nettools.ui.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.network.HeaderReport
import com.deltaplax.nettools.core.network.SecurityAnalyzer
import com.deltaplax.nettools.core.network.SslCertInfo
import com.deltaplax.nettools.data.remote.NetworkModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SecurityUiState(
    val host: String = "",
    val loading: Boolean = false,
    val cert: SslCertInfo? = null,
    val headers: HeaderReport? = null,
    val error: String? = null
)

class SecurityViewModel(private val analyzer: SecurityAnalyzer) : ViewModel() {

    private val _state = MutableStateFlow(SecurityUiState())
    val state: StateFlow<SecurityUiState> = _state.asStateFlow()

    fun updateHost(v: String) = _state.update { it.copy(host = v) }

    fun scan() {
        val host = _state.value.host.trim()
        if (host.isEmpty()) {
            _state.update { it.copy(error = "Enter a host or URL") }
            return
        }
        _state.update { it.copy(loading = true, error = null, cert = null, headers = null) }
        viewModelScope.launch {
            val certResult = analyzer.checkCertificate(host)
            val headerResult = analyzer.analyzeHeaders(host)
            _state.update {
                it.copy(
                    loading = false,
                    cert = certResult.getOrNull(),
                    headers = headerResult.getOrNull(),
                    error = if (certResult.isFailure && headerResult.isFailure) {
                        certResult.exceptionOrNull()?.message ?: "Scan failed"
                    } else null
                )
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SecurityViewModel(SecurityAnalyzer(NetworkModule.provideOkHttp())) }
        }
    }
}
