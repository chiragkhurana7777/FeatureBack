package com.featureback.app.features.restoration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.featureback.app.core.restoration.RestorationEngine
import com.featureback.app.data.repository.DeviceRepository
import com.featureback.app.data.repository.DeviceRepositoryImpl
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationResult
import com.featureback.app.domain.models.RollbackResult
import com.featureback.app.domain.repository.DiagnosticsRepository
import com.featureback.app.domain.repository.DiagnosticsScanState
import com.featureback.app.domain.repository.RestorationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel backing Stage 3 OS Experience selection, restoration planning,
 * explicit preview approval, history, and rollback.
 */
class RestorationViewModel(
    private val restorationRepository: RestorationRepository,
    private val diagnosticsRepository: DiagnosticsRepository,
    private val restorationEngine: RestorationEngine = RestorationEngine(restorationRepository),
    private val deviceRepository: DeviceRepository = DeviceRepositoryImpl(),
    initialFeature: RestorationFeatureType = RestorationFeatureType.CAMERA,
) : ViewModel() {

    private val activeTab = MutableStateFlow(RestorationSectionTab.PLANNER)
    private val selectedFeature = MutableStateFlow(initialFeature)
    private val previewPlan = MutableStateFlow<com.featureback.app.domain.models.RestorationPlan?>(null)
    private val statusBanner = MutableStateFlow<String?>(null)

    private val osProfiles = restorationRepository.getOsExperienceCatalogue()
    private val fallbackDeviceProfile = deviceRepository.getDeviceProfile()

    val uiState: StateFlow<RestorationUiState> = combine(
        combine(
            activeTab,
            restorationRepository.selectedPreferredVersion,
            selectedFeature,
            diagnosticsRepository.scanState,
        ) { tab, version, feature, scanState ->
            QuadInput(tab, version, feature, scanState)
        },
        restorationRepository.activePreferences,
        restorationRepository.history,
        previewPlan,
        statusBanner,
    ) { quad, activePrefs, historyList, preview, banner ->
        val snapshot: DeviceDiagnosticsSnapshot? = when (val s = quad.scanState) {
            is DiagnosticsScanState.Ready -> s.snapshot
            is DiagnosticsScanState.Scanning -> s.previousSnapshot
            is DiagnosticsScanState.Failed -> s.previousSnapshot
            DiagnosticsScanState.Idle -> null
        }

        val plan = restorationEngine.createPlan(
            preferredVersionNumber = quad.version,
            feature = quad.feature,
            fallbackDeviceProfile = fallbackDeviceProfile,
            diagnosticsSnapshot = snapshot,
        )

        RestorationUiState(
            activeTab = quad.tab,
            currentDeviceProfile = snapshot?.deviceProfile ?: fallbackDeviceProfile,
            osProfiles = osProfiles,
            selectedPreferredVersion = quad.version,
            selectedFeature = quad.feature,
            isDiagnosticsScanned = snapshot != null,
            isScanningDiagnostics = quad.scanState is DiagnosticsScanState.Scanning,
            currentPlan = plan,
            previewPlan = preview,
            activePreferences = activePrefs,
            history = historyList,
            statusBannerMessage = banner,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RestorationUiState(
            currentDeviceProfile = fallbackDeviceProfile,
            osProfiles = osProfiles,
            selectedPreferredVersion = restorationRepository.selectedPreferredVersion.value,
            selectedFeature = initialFeature,
        ),
    )

    fun selectTab(tab: RestorationSectionTab) {
        activeTab.value = tab
    }

    fun selectPreferredVersion(versionNumber: Int) {
        statusBanner.value = null
        viewModelScope.launch {
            restorationRepository.setSelectedPreferredVersion(versionNumber)
        }
    }

    fun selectFeature(feature: RestorationFeatureType) {
        statusBanner.value = null
        selectedFeature.value = feature
    }

    fun runCompatibilityScan() {
        viewModelScope.launch {
            statusBanner.value = null
            runCatching {
                diagnosticsRepository.scanDevice(forceRefresh = true)
            }.onFailure { throwable ->
                statusBanner.value = throwable.message ?: "Unable to run Stage 2 diagnostics."
            }
        }
    }

    fun openPreview() {
        val current = uiState.value.currentPlan ?: return
        previewPlan.value = current
    }

    fun cancelPreview() {
        val pending = previewPlan.value ?: return
        previewPlan.value = null
        viewModelScope.launch {
            when (val result = restorationEngine.executePlan(pending, userApproved = false)) {
                is RestorationResult.Cancelled -> statusBanner.value = result.reason
                else -> Unit
            }
        }
    }

    fun confirmPreview() {
        val pending = previewPlan.value ?: return
        previewPlan.value = null
        viewModelScope.launch {
            when (val result = restorationEngine.executePlan(pending, userApproved = true)) {
                is RestorationResult.PreferenceSaved -> statusBanner.value = result.message
                is RestorationResult.BlockedUnsupported -> statusBanner.value = result.reason
                is RestorationResult.Cancelled -> statusBanner.value = result.reason
                is RestorationResult.Failed -> statusBanner.value = result.reason
            }
        }
    }

    fun rollbackHistoryEntry(entryId: String) {
        viewModelScope.launch {
            when (val result = restorationEngine.rollbackEntry(entryId)) {
                is RollbackResult.Success -> statusBanner.value = result.message
                is RollbackResult.NotEligible -> statusBanner.value = result.reason
                is RollbackResult.Failed -> statusBanner.value = result.reason
            }
        }
    }

    fun restoreDefaults() {
        val osLabel = "${uiState.value.currentDeviceProfile.formattedAndroidVersion} (${uiState.value.currentDeviceProfile.formattedApiLevel})"
        viewModelScope.launch {
            when (val result = restorationEngine.restoreDefaults(osLabel)) {
                is RollbackResult.Success -> statusBanner.value = result.message
                is RollbackResult.NotEligible -> statusBanner.value = result.reason
                is RollbackResult.Failed -> statusBanner.value = result.reason
            }
        }
    }

    fun dismissBanner() {
        statusBanner.value = null
    }

    private data class QuadInput(
        val tab: RestorationSectionTab,
        val version: Int,
        val feature: RestorationFeatureType,
        val scanState: DiagnosticsScanState,
    )
}
