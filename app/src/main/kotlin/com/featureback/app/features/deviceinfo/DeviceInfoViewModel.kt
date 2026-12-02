package com.featureback.app.features.deviceinfo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.featureback.app.data.repository.DeviceRepository
import com.featureback.app.data.repository.DeviceRepositoryImpl
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel exposing the full hardware and OS [DeviceProfile] detected on the host device.
 */
class DeviceInfoViewModel(
    deviceRepository: DeviceRepository = DeviceRepositoryImpl(),
) : ViewModel() {

    val uiState: StateFlow<DeviceInfoUiState> = deviceRepository
        .observeDeviceProfile()
        .map<_, DeviceInfoUiState>(DeviceInfoUiState::Ready)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DeviceInfoUiState.Loading,
        )
}
