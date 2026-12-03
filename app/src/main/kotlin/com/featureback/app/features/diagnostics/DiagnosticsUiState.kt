package com.featureback.app.features.diagnostics

import com.featureback.app.domain.models.CompatibilityReport
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot

/**
 * UI state for the Stage 2 Device Diagnostics & Compatibility screen.
 */
data class DiagnosticsUiState(
    val isScanning: Boolean = false,
    val snapshot: DeviceDiagnosticsSnapshot? = null,
    val errorMessage: String? = null,
    val selectedReport: CompatibilityReport? = null,
)
