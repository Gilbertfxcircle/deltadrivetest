package com.deltaplax.nettools.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.model.IpInfo
import com.deltaplax.nettools.core.model.NetworkStatus
import com.deltaplax.nettools.core.network.NetworkInfoProvider
import com.deltaplax.nettools.data.repository.IpInfoRepository
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val loading: Boolean = true,
    val status: NetworkStatus = NetworkStatus(),
    val publicIpLoading: Boolean = true,
    val ipInfo: IpInfo? = null,
    val ipError: String? = null
)

class DashboardViewModel(
    private val networkInfoProvider: NetworkInfoProvider,
    private val ipInfoRepository: IpInfoRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val status = networkInfoProvider.snapshot()
            _state.update { it.copy(loading = false, status = status) }
        }
        loadPublicIp()
    }

    private fun loadPublicIp() {
        viewModelScope.launch {
            _state.update { it.copy(publicIpLoading = true, ipError = null) }
            ipInfoRepository.lookup()
                .onSuccess { info -> _state.update { it.copy(publicIpLoading = false, ipInfo = info) } }
                .onFailure { e ->
                    _state.update {
                        it.copy(publicIpLoading = false, ipError = e.message ?: "No internet")
                    }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                DashboardViewModel(
                    ServiceLocator.networkInfoProvider,
                    ServiceLocator.ipInfoRepository
                )
            }
        }
    }
}
