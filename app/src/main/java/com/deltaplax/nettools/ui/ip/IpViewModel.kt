package com.deltaplax.nettools.ui.ip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.model.IpInfo
import com.deltaplax.nettools.core.network.NetworkInfoProvider
import com.deltaplax.nettools.data.repository.IpInfoRepository
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class IpUiState(
    val query: String = "",
    val loading: Boolean = true,
    val info: IpInfo? = null,
    val error: String? = null,
    val localIpv4: String? = null,
    val localIpv6: String? = null
)

class IpViewModel(
    private val repository: IpInfoRepository,
    private val networkInfoProvider: NetworkInfoProvider
) : ViewModel() {

    private val _state = MutableStateFlow(IpUiState())
    val state: StateFlow<IpUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val v4 = withContext(Dispatchers.IO) { networkInfoProvider.localAddress(ipv4 = true) }
            val v6 = withContext(Dispatchers.IO) { networkInfoProvider.localAddress(ipv4 = false) }
            _state.update { it.copy(localIpv4 = v4, localIpv6 = v6) }
        }
        lookup(null)
    }

    fun updateQuery(v: String) = _state.update { it.copy(query = v) }

    fun lookup(ip: String?) {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repository.lookup(ip?.takeIf { it.isNotBlank() })
                .onSuccess { info -> _state.update { it.copy(loading = false, info = info) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message ?: "Lookup failed") } }
        }
    }

    fun lookupQuery() = lookup(_state.value.query)

    companion object {
        val Factory = viewModelFactory {
            initializer { IpViewModel(ServiceLocator.ipInfoRepository, ServiceLocator.networkInfoProvider) }
        }
    }
}
