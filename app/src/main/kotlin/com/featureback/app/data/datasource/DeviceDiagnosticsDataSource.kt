package com.featureback.app.data.datasource

import android.content.Context
import com.featureback.app.core.camera.AndroidCameraHardwareSource
import com.featureback.app.core.camera.CameraCapabilityScanner
import com.featureback.app.core.compatibility.CompatibilityEngine
import com.featureback.app.core.device.AndroidCapabilityChecker
import com.featureback.app.core.device.AndroidHardwareFeatureSource
import com.featureback.app.core.device.AndroidPlatformCapabilitySource
import com.featureback.app.core.device.DeviceDetector
import com.featureback.app.core.device.HardwareInspector
import com.featureback.app.core.device.OEMDetector
import com.featureback.app.domain.usecase.RunDeviceDiagnosticsUseCase

/**
 * Factory wiring Android system services into [RunDeviceDiagnosticsUseCase].
 */
object DeviceDiagnosticsDataSource {
    fun createUseCase(context: Context): RunDeviceDiagnosticsUseCase {
        val appContext = context.applicationContext
        val deviceDetector = DeviceDetector()
        return RunDeviceDiagnosticsUseCase(
            deviceDetector = deviceDetector,
            oemDetector = OEMDetector(deviceDetector = deviceDetector),
            hardwareInspector = HardwareInspector(AndroidHardwareFeatureSource(appContext)),
            cameraCapabilityScanner = CameraCapabilityScanner(AndroidCameraHardwareSource(appContext)),
            androidCapabilityChecker = AndroidCapabilityChecker(AndroidPlatformCapabilitySource(appContext)),
            compatibilityEngine = CompatibilityEngine(),
        )
    }
}
