package com.featureback.app.features.deviceinfo

import com.featureback.app.domain.models.DeviceProfile

/**
 * UI state for the detailed Device Information screen.
 */
sealed interface DeviceInfoUiState {
    data object Loading : DeviceInfoUiState

    data class Ready(val deviceProfile: DeviceProfile) : DeviceInfoUiState
}
