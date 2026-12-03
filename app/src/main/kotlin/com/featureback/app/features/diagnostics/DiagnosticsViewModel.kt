package com.featureback.app.features.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.featureback.app.domain.models.CompatibilityReport
import com.featureback.app.domain.repository.DiagnosticsRepository
import com.featureback.app.domain.repository.DiagnosticsScanState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel driving Stage 2 hardware intelligence and module compatibility inspection.
 *
 * Uses cached repository results across recompositions and exposes manual fresh scans.
 */
class DiagnosticsViewModel(
    private val diagnosticsRepository: DiagnosticsRepository,
) : ViewModel() {

    private val selectedReport = MutableStateFlow<CompatibilityReport?>(null)
    private val localError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DiagnosticsUiState> = combine(
        diagnosticsRepository.scanState,
        selectedReport,
        localError,
    ) { scanState, report, error ->
        when (scanState) {
            DiagnosticsScanState.Idle -> DiagnosticsUiState(
                isScanning = false,
                snapshot = null,
                errorMessage = error,
                selectedReport = report,
            )
            is DiagnosticsScanState.Scanning -> DiagnosticsUiState(
                isScanning = true,
                snapshot = scanState.previousSnapshot,
                errorMessage = error,
                selectedReport = report,
            )
            is DiagnosticsScanState.Ready -> DiagnosticsUiState(
                isScanning = false,
                snapshot = scanState.snapshot,
                errorMessage = error ?: scanState.snapshot.errorMessages.takeIf { it.isNotEmpty() }?.joinToString("\n"),
                selectedReport = report,
            )
            is DiagnosticsScanState.Failed -> DiagnosticsUiState(
                isScanning = false,
                snapshot = scanState.previousSnapshot,
                errorMessage = error ?: scanState.message,
                selectedReport = report,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiagnosticsUiState(isScanning = false),
    )

    init {
        // Populate initial diagnostics once using cached snapshot if available.
        runScan(forceRefresh = false)
    }

    fun runScan(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            localError.value = null
            try {
                diagnosticsRepository.scanDevice(forceRefresh = forceRefresh)
            } catch (throwable: Throwable) {
                localError.value = throwable.message ?: "Unable to complete device scan."
            }
        }
    }

    fun selectReport(report: CompatibilityReport) {
        selectedReport.value = report
    }

    fun clearSelectedReport() {
        selectedReport.value = null
    }
}
