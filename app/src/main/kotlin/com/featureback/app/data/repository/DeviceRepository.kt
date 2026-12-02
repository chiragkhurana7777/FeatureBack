package com.featureback.app.data.repository

import com.featureback.app.domain.models.DeviceProfile
import kotlinx.coroutines.flow.Flow

/**
 * Contract for observing device hardware and Android OS metadata.
 */
interface DeviceRepository {
    /** Emits the detected [DeviceProfile] for the host device. */
    fun observeDeviceProfile(): Flow<DeviceProfile>

    /** Returns an up-to-date [DeviceProfile] snapshot synchronously. */
    fun getDeviceProfile(): DeviceProfile
}
