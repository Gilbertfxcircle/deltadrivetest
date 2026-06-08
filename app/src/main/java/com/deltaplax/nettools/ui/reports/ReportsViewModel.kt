package com.deltaplax.nettools.ui.reports

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deltaplax.nettools.core.report.ReportData
import com.deltaplax.nettools.core.report.ReportExporter
import com.deltaplax.nettools.core.report.ReportFormat
import com.deltaplax.nettools.data.db.entity.CommandHistoryEntity
import com.deltaplax.nettools.data.repository.HistoryRepository
import com.deltaplax.nettools.di.ServiceLocator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportsViewModel(
    private val historyRepository: HistoryRepository,
    private val exporter: ReportExporter
) : ViewModel() {

    val history: StateFlow<List<CommandHistoryEntity>> =
        historyRepository.recent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Emits a chooser Intent for the UI to launch once a report is written. */
    val shareEvents = MutableSharedFlow<Intent>(extraBufferCapacity = 1)

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun export(entry: CommandHistoryEntity, format: ReportFormat) {
        viewModelScope.launch {
            val data = ReportData(
                title = entry.command,
                rows = listOf(
                    "Command" to entry.command,
                    "Run at" to dateFmt.format(Date(entry.timestamp))
                ),
                lines = entry.output.lines()
            )
            val file = exporter.export(data, format)
            val intent = Intent.createChooser(exporter.shareIntent(file, format), "Export report (${format.name})")
            shareEvents.emit(intent)
        }
    }

    fun formatTimestamp(ts: Long): String = dateFmt.format(Date(ts))

    companion object {
        val Factory = viewModelFactory {
            initializer { ReportsViewModel(ServiceLocator.historyRepository, ServiceLocator.reportExporter) }
        }
    }
}
