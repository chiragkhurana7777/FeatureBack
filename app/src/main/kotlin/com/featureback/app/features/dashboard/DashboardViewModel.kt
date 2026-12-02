package com.featureback.app.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.featureback.app.data.repository.DeviceRepository
import com.featureback.app.data.repository.DeviceRepositoryImpl
import com.featureback.app.data.repository.FeatureCatalogueRepository
import com.featureback.app.data.repository.FeatureCatalogueRepositoryImpl
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel backing the FeatureBack Home dashboard.
 *
 * Combines detected device metadata with the Stage 1 restoration module catalogue.
 */
class DashboardViewModel(
    deviceRepository: DeviceRepository = DeviceRepositoryImpl(),
    featureCatalogueRepository: FeatureCatalogueRepository = FeatureCatalogueRepositoryImpl(),
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        deviceRepository.observeDeviceProfile(),
        featureCatalogueRepository.observeFeatureCategories(),
    ) { deviceProfile, categories ->
        DashboardUiState.Ready(
            deviceProfile = deviceProfile,
            featureCategories = categories,
        ) as DashboardUiState
    }
        .catch { throwable ->
            emit(DashboardUiState.Error(throwable.message ?: "Unable to load dashboard state."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState.Loading,
        )
}
