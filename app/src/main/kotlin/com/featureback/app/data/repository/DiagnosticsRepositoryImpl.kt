package com.featureback.app.data.repository

import android.content.Context
import com.featureback.app.data.datasource.DeviceDiagnosticsDataSource
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.repository.DiagnosticsRepository
import com.featureback.app.domain.repository.DiagnosticsScanState
import com.featureback.app.domain.usecase.RunDeviceDiagnosticsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thread-safe, caching [DiagnosticsRepository] implementation.
 *
 * Avoids repeated hardware scanning during recomposition or tab switches while
 * supporting explicit user-triggered re-scans.
 */
class DiagnosticsRepositoryImpl(
    private val runDiagnosticsUseCase: RunDeviceDiagnosticsUseCase,
) : DiagnosticsRepository {

    private val scanMutex = Mutex()
    private val _scanState = MutableStateFlow<DiagnosticsScanState>(DiagnosticsScanState.Idle)
    override val scanState: StateFlow<DiagnosticsScanState> = _scanState.asStateFlow()

    @Volatile
    private var cachedSnapshot: DeviceDiagnosticsSnapshot? = null

    override suspend fun scanDevice(forceRefresh: Boolean): DeviceDiagnosticsSnapshot {
        val existing = cachedSnapshot
        if (!forceRefresh && existing != null) {
            _scanState.value = DiagnosticsScanState.Ready(existing)
            return existing
        }

        return scanMutex.withLock {
            val doubleChecked = cachedSnapshot
            if (!forceRefresh && doubleChecked != null) {
                _scanState.value = DiagnosticsScanState.Ready(doubleChecked)
                return@withLock doubleChecked
            }

            _scanState.value = DiagnosticsScanState.Scanning(previousSnapshot = doubleChecked)
            try {
                val snapshot = runDiagnosticsUseCase()
                cachedSnapshot = snapshot
                _scanState.value = DiagnosticsScanState.Ready(snapshot)
                snapshot
            } catch (throwable: Throwable) {
                _scanState.value = DiagnosticsScanState.Failed(
                    message = throwable.message ?: "Device diagnostics scan failed.",
                    previousSnapshot = doubleChecked,
                )
                throw throwable
            }
        }
    }

    companion object {
        @Volatile
        private var sharedInstance: DiagnosticsRepositoryImpl? = null

        fun getInstance(context: Context): DiagnosticsRepositoryImpl {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: DiagnosticsRepositoryImpl(
                    runDiagnosticsUseCase = DeviceDiagnosticsDataSource.createUseCase(context),
                ).also { sharedInstance = it }
            }
        }
    }
}
