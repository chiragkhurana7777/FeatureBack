package com.featureback.app.features.dashboard

import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.FeatureCategory

/**
 * UI state for the main FeatureBack Home dashboard.
 */
sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data class Ready(
        val deviceProfile: DeviceProfile,
        val featureCategories: List<FeatureCategory>,
    ) : DashboardUiState

    data class Error(val message: String) : DashboardUiState
}
