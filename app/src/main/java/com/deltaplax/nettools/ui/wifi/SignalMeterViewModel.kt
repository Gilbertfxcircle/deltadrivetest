package com.deltaplax.nettools.ui.wifi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.network.NetworkInfoProvider
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SignalSample(val timestamp: Long, val rssi: Int)

data class SignalMeterUiState(
    val ssid: String? = null,
    val rssi: Int? = null,
    val percent: Int? = null,
    val linkSpeed: Int? = null,
    val history: List<SignalSample> = emptyList()
)

/** Polls the live WiFi signal (~1 Hz) to drive the real-time meter and graph. */
class SignalMeterViewModel(private val networkInfoProvider: NetworkInfoProvider) : ViewModel() {

    private val _state = MutableStateFlow(SignalMeterUiState())
    val state: StateFlow<SignalMeterUiState> = _state.asStateFlow()

    private val maxSamples = 60

    init {
        viewModelScope.launch {
            while (isActive) {
                val s = networkInfoProvider.snapshot()
                _state.update { current ->
                    val rssi = s.wifiRssi
                    val newHistory = if (rssi != null) {
                        (current.history + SignalSample(System.currentTimeMillis(), rssi)).takeLast(maxSamples)
                    } else current.history
                    current.copy(
                        ssid = s.wifiSsid,
                        rssi = rssi,
                        percent = s.wifiSignalPercent,
                        linkSpeed = s.wifiLinkSpeedMbps,
                        history = newHistory
                    )
                }
                delay(1000)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SignalMeterViewModel(ServiceLocator.networkInfoProvider) }
        }
    }
}
