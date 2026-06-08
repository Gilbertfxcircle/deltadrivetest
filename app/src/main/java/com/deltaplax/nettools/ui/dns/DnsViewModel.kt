package com.deltaplax.nettools.ui.dns

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.data.repository.DnsRecord
import com.deltaplax.nettools.data.repository.DnsRepository
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DnsUiState(
    val query: String = "",
    val type: String = "A",
    val reverse: Boolean = false,
    val loading: Boolean = false,
    val records: List<DnsRecord> = emptyList(),
    val error: String? = null,
    val resolved: Boolean = false
)

class DnsViewModel(private val repository: DnsRepository) : ViewModel() {

    private val _state = MutableStateFlow(DnsUiState())
    val state: StateFlow<DnsUiState> = _state.asStateFlow()

    val recordTypes = repository.recordTypes

    fun updateQuery(v: String) = _state.update { it.copy(query = v) }
    fun updateType(t: String) = _state.update { it.copy(type = t) }
    fun toggleReverse(on: Boolean) = _state.update { it.copy(reverse = on) }

    fun lookup() {
        val s = _state.value
        val name = s.query.trim()
        if (name.isEmpty()) {
            _state.update { it.copy(error = "Enter a domain or IP") }
            return
        }
        _state.update { it.copy(loading = true, error = null, records = emptyList(), resolved = false) }
        viewModelScope.launch {
            val result = if (s.reverse) repository.reverse(name) else repository.lookup(name, s.type)
            result
                .onSuccess { recs ->
                    _state.update {
                        it.copy(
                            loading = false,
                            records = recs,
                            resolved = true,
                            error = if (recs.isEmpty()) "No records found" else null
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Lookup failed") }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DnsViewModel(ServiceLocator.dnsRepository) }
        }
    }
}
