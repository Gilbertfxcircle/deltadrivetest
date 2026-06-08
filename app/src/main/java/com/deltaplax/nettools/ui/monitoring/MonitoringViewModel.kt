package com.deltaplax.nettools.ui.monitoring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.network.NetworkInfoProvider
import com.deltaplax.nettools.core.network.SpeedResult
import com.deltaplax.nettools.core.network.SpeedTestEngine
import com.deltaplax.nettools.data.remote.NetworkModule
import com.deltaplax.nettools.data.repository.MonitoringRepository
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress

data class MonitoringUiState(
    val monitoring: Boolean = false,
    val latestLatencyMs: Double? = null,
    val latestRssi: Int? = null,
    val online: Boolean = false,
    val latencyHistory: List<Double> = emptyList(),
    val rssiHistory: List<Int> = emptyList(),
    val packetLossPercent: Double = 0.0,
    val speedTesting: Boolean = false,
    val speedResult: SpeedResult? = null
)

class MonitoringViewModel(
    private val networkInfoProvider: NetworkInfoProvider,
    private val repository: MonitoringRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MonitoringUiState())
    val state: StateFlow<MonitoringUiState> = _state.asStateFlow()

    private val maxPoints = 60
    private var samples = 0
    private var losses = 0
    private var loopJob: Job? = null

    fun toggleMonitoring() {
        if (_state.value.monitoring) stop() else start()
    }

    private fun start() {
        _state.update { it.copy(monitoring = true) }
        loopJob = viewModelScope.launch {
            while (isActive) {
                val latency = pingLatency("8.8.8.8")
                val status = networkInfoProvider.snapshot()
                samples++
                if (latency == null) losses++

                _state.update { s ->
                    s.copy(
                        latestLatencyMs = latency,
                        latestRssi = status.wifiRssi,
                        online = status.isOnline,
                        latencyHistory = (s.latencyHistory + (latency ?: 0.0)).takeLast(maxPoints),
                        rssiHistory = status.wifiRssi?.let { (s.rssiHistory + it).takeLast(maxPoints) } ?: s.rssiHistory,
                        packetLossPercent = (losses.toDouble() / samples) * 100.0
                    )
                }
                repository.record(latency, status.isOnline, status.wifiRssi)
                delay(2000)
            }
        }
    }

    private fun stop() {
        loopJob?.cancel()
        loopJob = null
        _state.update { it.copy(monitoring = false) }
    }

    fun runSpeedTest() {
        if (_state.value.speedTesting) return
        _state.update { it.copy(speedTesting = true, speedResult = null) }
        viewModelScope.launch {
            val result = SpeedTestEngine.downloadTest(NetworkModule.provideOkHttp())
            _state.update { it.copy(speedTesting = false, speedResult = result.getOrNull()) }
        }
    }

    private suspend fun pingLatency(host: String): Double? = withContext(Dispatchers.IO) {
        runCatching {
            val addr = InetAddress.getByName(host)
            val start = System.nanoTime()
            if (addr.isReachable(1500)) (System.nanoTime() - start) / 1_000_000.0 else null
        }.getOrNull()
    }

    override fun onCleared() {
        loopJob?.cancel()
        super.onCleared()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                MonitoringViewModel(ServiceLocator.networkInfoProvider, ServiceLocator.monitoringRepository)
            }
        }
    }
}
