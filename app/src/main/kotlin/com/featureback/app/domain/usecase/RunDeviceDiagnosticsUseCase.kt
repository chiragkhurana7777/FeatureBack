package com.featureback.app.domain.usecase

import com.featureback.app.core.camera.CameraCapabilityScanner
import com.featureback.app.core.compatibility.CompatibilityEngine
import com.featureback.app.core.device.AndroidCapabilityChecker
import com.featureback.app.core.device.DeviceDetector
import com.featureback.app.core.device.HardwareInspector
import com.featureback.app.core.device.OEMDetector
import com.featureback.app.domain.models.CameraScanResult
import com.featureback.app.domain.models.CameraScanStatus
import com.featureback.app.domain.models.CameraXIntegrationStatus
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Runs all Stage 2 device intelligence collectors off the main thread and computes
 * evidence-based compatibility reports via [CompatibilityEngine].
 */
class RunDeviceDiagnosticsUseCase(
    private val deviceDetector: DeviceDetector,
    private val oemDetector: OEMDetector,
    private val hardwareInspector: HardwareInspector,
    private val cameraCapabilityScanner: CameraCapabilityScanner,
    private val androidCapabilityChecker: AndroidCapabilityChecker,
    private val compatibilityEngine: CompatibilityEngine = CompatibilityEngine(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val timeProviderMs: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(): DeviceDiagnosticsSnapshot = withContext(ioDispatcher) {
        val startMs = timeProviderMs()
        val errors = mutableListOf<String>()

        val deviceProfile = deviceDetector.detect()
        val oemProfile = oemDetector.detect()

        val hardwareProfile = runCatching { hardwareInspector.inspect() }
            .onFailure { errors += "Hardware inspection failed: ${it.message ?: it.javaClass.simpleName}" }
            .getOrThrow()

        val cameraScan = runCatching { cameraCapabilityScanner.scan() }
            .getOrElse { throwable ->
                errors += "Camera scan error: ${throwable.message ?: throwable.javaClass.simpleName}"
                CameraScanResult(
                    status = CameraScanStatus.ERROR,
                    cameras = emptyList(),
                    cameraXIntegrationStatus = CameraXIntegrationStatus.NOT_INTEGRATED,
                    diagnosticMessage = throwable.message ?: "Unexpected error scanning cameras.",
                )
            }

        if (!cameraScan.diagnosticMessage.isNullOrBlank()) {
            errors += cameraScan.diagnosticMessage
        }
        errors += hardwareProfile.diagnosticNotes

        val platformCapabilities = androidCapabilityChecker.check()
        val reports = compatibilityEngine.evaluateAll(
            deviceProfile = deviceProfile,
            oemProfile = oemProfile,
            hardwareProfile = hardwareProfile,
            cameraScanResult = cameraScan,
            platformCapabilities = platformCapabilities,
        )

        val endMs = timeProviderMs()
        DeviceDiagnosticsSnapshot(
            deviceProfile = deviceProfile,
            oemProfile = oemProfile,
            hardwareProfile = hardwareProfile,
            cameraScanResult = cameraScan,
            platformCapabilities = platformCapabilities,
            compatibilityReports = reports,
            scannedAtEpochMs = endMs,
            scanDurationMs = (endMs - startMs).coerceAtLeast(0L),
            errorMessages = errors.distinct(),
        )
    }
}
