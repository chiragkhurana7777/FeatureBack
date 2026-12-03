package com.featureback.app.domain.repository

import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import kotlinx.coroutines.flow.StateFlow

/**
 * State of the cached/live Stage 2 device diagnostics scan.
 */
sealed interface DiagnosticsScanState {
    data object Idle : DiagnosticsScanState
    data class Scanning(val previousSnapshot: DeviceDiagnosticsSnapshot? = null) : DiagnosticsScanState
    data class Ready(val snapshot: DeviceDiagnosticsSnapshot) : DiagnosticsScanState
    data class Failed(
        val message: String,
        val previousSnapshot: DeviceDiagnosticsSnapshot? = null,
    ) : DiagnosticsScanState
}

/**
 * Repository managing Stage 2 hardware intelligence and compatibility diagnostics.
 */
interface DiagnosticsRepository {
    val scanState: StateFlow<DiagnosticsScanState>

    /**
     * Runs device diagnostics off the main thread, returning cached results unless
     * [forceRefresh] is true or no cached snapshot exists.
     */
    suspend fun scanDevice(forceRefresh: Boolean = false): DeviceDiagnosticsSnapshot
}
