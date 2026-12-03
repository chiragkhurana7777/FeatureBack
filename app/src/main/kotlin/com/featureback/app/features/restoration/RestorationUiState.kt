package com.featureback.app.features.restoration

import com.featureback.app.domain.models.ActiveRestorationPreference
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationHistoryEntry
import com.featureback.app.domain.models.RestorationPlan

enum class RestorationSectionTab(val label: String) {
    PLANNER("Experience Planner"),
    HISTORY("History & Rollback"),
}

/**
 * UI state for Stage 3 OS Experience Restoration Framework.
 */
data class RestorationUiState(
    val activeTab: RestorationSectionTab = RestorationSectionTab.PLANNER,
    val currentDeviceProfile: DeviceProfile,
    val osProfiles: List<OSExperienceProfile> = emptyList(),
    val selectedPreferredVersion: Int = 13,
    val selectedFeature: RestorationFeatureType = RestorationFeatureType.CAMERA,
    val isDiagnosticsScanned: Boolean = false,
    val isScanningDiagnostics: Boolean = false,
    val currentPlan: RestorationPlan? = null,
    val previewPlan: RestorationPlan? = null,
    val activePreferences: Map<RestorationFeatureType, ActiveRestorationPreference> = emptyMap(),
    val history: List<RestorationHistoryEntry> = emptyList(),
    val statusBannerMessage: String? = null,
)
