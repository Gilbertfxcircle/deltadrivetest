package com.deltaplax.nettools.ui.wifi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.model.ChannelLoad
import com.deltaplax.nettools.core.model.WifiNetwork
import com.deltaplax.nettools.core.network.WifiScanner
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WifiUiState(
    val scanning: Boolean = false,
    val wifiEnabled: Boolean = true,
    val networks: List<WifiNetwork> = emptyList(),
    val channelLoads: List<ChannelLoad> = emptyList(),
    val recommended24Channel: Int? = null,
    val message: String? = null
)

class WifiScanViewModel(private val scanner: WifiScanner) : ViewModel() {

    private val _state = MutableStateFlow(WifiUiState())
    val state: StateFlow<WifiUiState> = _state.asStateFlow()

    fun scan() {
        _state.update { it.copy(scanning = true, wifiEnabled = scanner.isWifiEnabled(), message = null) }
        viewModelScope.launch {
            val networks = withContext(Dispatchers.IO) { scanner.scan() }
            _state.update {
                it.copy(
                    scanning = false,
                    networks = networks,
                    channelLoads = scanner.channelLoads(networks),
                    recommended24Channel = scanner.recommend24Channel(networks),
                    message = if (networks.isEmpty()) {
                        "No networks found. Ensure WiFi and Location are enabled."
                    } else null
                )
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { WifiScanViewModel(ServiceLocator.wifiScanner) }
        }
    }
}
