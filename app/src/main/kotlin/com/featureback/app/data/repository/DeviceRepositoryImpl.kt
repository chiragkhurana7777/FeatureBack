package com.featureback.app.data.repository

import com.featureback.app.core.device.DeviceDetector
import com.featureback.app.domain.models.DeviceProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * [DeviceRepository] implementation backed by [DeviceDetector].
 */
class DeviceRepositoryImpl(
    private val deviceDetector: DeviceDetector = DeviceDetector(),
) : DeviceRepository {

    override fun observeDeviceProfile(): Flow<DeviceProfile> = flow {
        emit(deviceDetector.detect())
    }

    override fun getDeviceProfile(): DeviceProfile = deviceDetector.detect()
}
