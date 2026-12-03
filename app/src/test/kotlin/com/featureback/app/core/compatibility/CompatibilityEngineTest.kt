package com.featureback.app.core.compatibility

import com.featureback.app.domain.models.AndroidPlatformCapabilities
import com.featureback.app.domain.models.CameraCapabilityDetail
import com.featureback.app.domain.models.CameraHardwareLevel
import com.featureback.app.domain.models.CameraLensFacing
import com.featureback.app.domain.models.CameraOutputSize
import com.featureback.app.domain.models.CameraScanResult
import com.featureback.app.domain.models.CameraScanStatus
import com.featureback.app.domain.models.CameraXIntegrationStatus
import com.featureback.app.domain.models.CapabilityAvailability
import com.featureback.app.domain.models.CompatibilityStatus
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.HardwareProfile
import com.featureback.app.domain.models.OemProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityEngineTest {

    private val engine = CompatibilityEngine()

    @Test
    fun evaluateAll_producesCompatibleExperimentalAndLimitedOnCapableDevice() {
        val reports = engine.evaluateAll(
            deviceProfile = sampleDevice(sdk = 36),
            oemProfile = sampleOem(),
            hardwareProfile = fullHardwareProfile(),
            cameraScanResult = fullCameraScanResult(),
            platformCapabilities = fullPlatformCapabilities(sdk = 36),
        )

        val byId = reports.associateBy { it.featureId }
        assertEquals(CompatibilityStatus.COMPATIBLE, byId["camera_restoration"]?.status)
        assertEquals(CompatibilityStatus.EXPERIMENTAL, byId["launcher_restoration"]?.status)
        assertEquals(CompatibilityStatus.COMPATIBLE, byId["gallery_restoration"]?.status)
        assertEquals(CompatibilityStatus.LIMITED, byId["battery_experience"]?.status)
    }

    @Test
    fun evaluateAll_doesNotAssumeCompatibilityFromHighSdkWhenCapabilitiesMissing() {
        val reports = engine.evaluateAll(
            deviceProfile = sampleDevice(sdk = 36),
            oemProfile = sampleOem(family = OemProfile.UNKNOWN),
            hardwareProfile = unsupportedHardwareProfile(),
            cameraScanResult = CameraScanResult(
                status = CameraScanStatus.UNAVAILABLE,
                cameras = emptyList(),
                cameraXIntegrationStatus = CameraXIntegrationStatus.NOT_INTEGRATED,
                diagnosticMessage = "CameraManager unavailable.",
            ),
            platformCapabilities = unsupportedPlatformCapabilities(sdk = 36),
        )

        reports.forEach { report ->
            assertEquals(
                "Expected UNSUPPORTED for ${report.featureId} when services/hardware are missing",
                CompatibilityStatus.UNSUPPORTED,
                report.status,
            )
        }
    }

    @Test
    fun cameraRestoration_reportsLimitedWhenUntestedOrPermissionDeniedOrLegacy() {
        val notTestedReport = engine.evaluateCameraRestoration(
            oemProfile = sampleOem(),
            hardwareProfile = fullHardwareProfile(),
            cameraScan = CameraScanResult(
                status = CameraScanStatus.NOT_TESTED,
                cameras = emptyList(),
                cameraXIntegrationStatus = CameraXIntegrationStatus.NOT_INTEGRATED,
            ),
            platform = fullPlatformCapabilities(sdk = 36),
        )
        assertEquals(CompatibilityStatus.LIMITED, notTestedReport.status)
        assertTrue(notTestedReport.missingRequirements.any { it.contains("not been executed", ignoreCase = true) })

        val deniedReport = engine.evaluateCameraRestoration(
            oemProfile = sampleOem(),
            hardwareProfile = fullHardwareProfile(),
            cameraScan = CameraScanResult(
                status = CameraScanStatus.LIMITED_ACCESS,
                cameras = emptyList(),
                cameraXIntegrationStatus = CameraXIntegrationStatus.NOT_INTEGRATED,
                permissionRequired = true,
                diagnosticMessage = "SecurityException",
            ),
            platform = fullPlatformCapabilities(sdk = 36),
        )
        assertEquals(CompatibilityStatus.LIMITED, deniedReport.status)
        assertTrue(deniedReport.missingRequirements.any { it.contains("restricted", ignoreCase = true) })

        val legacyCameraReport = engine.evaluateCameraRestoration(
            oemProfile = sampleOem(),
            hardwareProfile = fullHardwareProfile(),
            cameraScan = CameraScanResult(
                status = CameraScanStatus.COMPLETED,
                cameras = listOf(
                    CameraCapabilityDetail(
                        cameraId = "0",
                        lensFacing = CameraLensFacing.BACK,
                        hardwareLevel = CameraHardwareLevel.LEGACY,
                        availableCapabilities = listOf("BACKWARD_COMPATIBLE"),
                        supportedOutputFormats = listOf("JPEG"),
                        maxOutputSizesByFormat = mapOf("JPEG" to CameraOutputSize(1920, 1080)),
                        flashAvailability = CapabilityAvailability.SUPPORTED,
                        focalLengthsMm = listOf(4.0f),
                        sensorOrientationDegrees = 90,
                        rawCapture = CapabilityAvailability.UNSUPPORTED,
                        manualSensor = CapabilityAvailability.UNSUPPORTED,
                        manualPostProcessing = CapabilityAvailability.UNSUPPORTED,
                        backwardCompatible = CapabilityAvailability.SUPPORTED,
                    ),
                ),
                cameraXIntegrationStatus = CameraXIntegrationStatus.NOT_INTEGRATED,
            ),
            platform = fullPlatformCapabilities(sdk = 36),
        )
        assertEquals(CompatibilityStatus.LIMITED, legacyCameraReport.status)
    }

    @Test
    fun galleryAndLauncher_handlePartialCapabilitiesAsLimited() {
        val launcherWithoutRole = engine.evaluateLauncherRestoration(
            hardwareProfile = fullHardwareProfile(),
            platform = fullPlatformCapabilities(sdk = 28).copy(
                homeRoleAvailable = CapabilityAvailability.UNSUPPORTED,
            ),
        )
        assertEquals(CompatibilityStatus.LIMITED, launcherWithoutRole.status)

        val galleryWithoutPicker = engine.evaluateGalleryRestoration(
            platform = fullPlatformCapabilities(sdk = 30).copy(
                photoPickerAvailable = CapabilityAvailability.UNSUPPORTED,
            ),
        )
        assertEquals(CompatibilityStatus.LIMITED, galleryWithoutPicker.status)
    }

    private fun sampleDevice(sdk: Int) = DeviceProfile(
        manufacturer = "Realme",
        brand = "Realme",
        model = "RMX3853",
        codename = "RE606FL1",
        androidRelease = "16",
        sdkVersion = sdk,
        buildDisplay = "RMX3853_16.0.5.1310",
        buildFingerprint = "realme/RMX3853/RE606FL1:16/build:user/release-keys",
    )

    private fun sampleOem(family: String = "Realme / Oplus Family") = OemProfile(
        manufacturer = "Realme",
        brand = "Realme",
        model = "RMX3853",
        board = "pineapple",
        hardware = "qcom",
        socManufacturer = "QTI",
        socModel = "SM7675",
        oemFamily = family,
    )

    private fun fullHardwareProfile() = HardwareProfile(
        hasAnyCamera = CapabilityAvailability.SUPPORTED,
        hasBackCamera = CapabilityAvailability.SUPPORTED,
        hasFrontCamera = CapabilityAvailability.SUPPORTED,
        hasExternalCamera = CapabilityAvailability.UNSUPPORTED,
        hasCameraFlash = CapabilityAvailability.SUPPORTED,
        hasCameraAutofocus = CapabilityAvailability.SUPPORTED,
        hasManualSensorFeature = CapabilityAvailability.SUPPORTED,
        hasManualPostProcessingFeature = CapabilityAvailability.SUPPORTED,
        hasRawCapabilityFeature = CapabilityAvailability.SUPPORTED,
        hasFullLevelFeature = CapabilityAvailability.SUPPORTED,
        hasHomeScreenSupport = CapabilityAvailability.SUPPORTED,
        hasAppWidgetsSupport = CapabilityAvailability.SUPPORTED,
        inspectedFeatures = emptyList(),
    )

    private fun unsupportedHardwareProfile() = HardwareProfile(
        hasAnyCamera = CapabilityAvailability.UNSUPPORTED,
        hasBackCamera = CapabilityAvailability.UNSUPPORTED,
        hasFrontCamera = CapabilityAvailability.UNSUPPORTED,
        hasExternalCamera = CapabilityAvailability.UNSUPPORTED,
        hasCameraFlash = CapabilityAvailability.UNSUPPORTED,
        hasCameraAutofocus = CapabilityAvailability.UNSUPPORTED,
        hasManualSensorFeature = CapabilityAvailability.UNSUPPORTED,
        hasManualPostProcessingFeature = CapabilityAvailability.UNSUPPORTED,
        hasRawCapabilityFeature = CapabilityAvailability.UNSUPPORTED,
        hasFullLevelFeature = CapabilityAvailability.UNSUPPORTED,
        hasHomeScreenSupport = CapabilityAvailability.UNSUPPORTED,
        hasAppWidgetsSupport = CapabilityAvailability.UNSUPPORTED,
        inspectedFeatures = emptyList(),
    )

    private fun fullCameraScanResult() = CameraScanResult(
        status = CameraScanStatus.COMPLETED,
        cameras = listOf(
            CameraCapabilityDetail(
                cameraId = "0",
                lensFacing = CameraLensFacing.BACK,
                hardwareLevel = CameraHardwareLevel.FULL,
                availableCapabilities = listOf("BACKWARD_COMPATIBLE", "MANUAL_SENSOR", "RAW"),
                supportedOutputFormats = listOf("JPEG", "RAW_SENSOR"),
                maxOutputSizesByFormat = mapOf("JPEG" to CameraOutputSize(4096, 3072)),
                flashAvailability = CapabilityAvailability.SUPPORTED,
                focalLengthsMm = listOf(5.59f),
                sensorOrientationDegrees = 90,
                rawCapture = CapabilityAvailability.SUPPORTED,
                manualSensor = CapabilityAvailability.SUPPORTED,
                manualPostProcessing = CapabilityAvailability.SUPPORTED,
                backwardCompatible = CapabilityAvailability.SUPPORTED,
            ),
        ),
        cameraXIntegrationStatus = CameraXIntegrationStatus.NOT_INTEGRATED,
    )

    private fun fullPlatformCapabilities(sdk: Int) = AndroidPlatformCapabilities(
        sdkInt = sdk,
        meetsMinimumSdk = sdk >= 26,
        camera2ServiceAvailable = CapabilityAvailability.SUPPORTED,
        packageVisibilityRestricted = sdk >= 30,
        launcherAppsServiceAvailable = CapabilityAvailability.SUPPORTED,
        homeRoleAvailable = CapabilityAvailability.SUPPORTED,
        mediaStoreAvailable = CapabilityAvailability.SUPPORTED,
        photoPickerAvailable = CapabilityAvailability.SUPPORTED,
        fullMediaLibraryPermissionGranted = CapabilityAvailability.UNSUPPORTED,
        batteryManagerAvailable = CapabilityAvailability.SUPPORTED,
        batteryLevelPercent = 91,
        batteryTelemetryReadable = CapabilityAvailability.SUPPORTED,
    )

    private fun unsupportedPlatformCapabilities(sdk: Int) = AndroidPlatformCapabilities(
        sdkInt = sdk,
        meetsMinimumSdk = sdk >= 26,
        camera2ServiceAvailable = CapabilityAvailability.UNAVAILABLE,
        packageVisibilityRestricted = sdk >= 30,
        launcherAppsServiceAvailable = CapabilityAvailability.UNAVAILABLE,
        homeRoleAvailable = CapabilityAvailability.UNAVAILABLE,
        mediaStoreAvailable = CapabilityAvailability.UNAVAILABLE,
        photoPickerAvailable = CapabilityAvailability.UNAVAILABLE,
        fullMediaLibraryPermissionGranted = CapabilityAvailability.UNSUPPORTED,
        batteryManagerAvailable = CapabilityAvailability.UNAVAILABLE,
        batteryLevelPercent = null,
        batteryTelemetryReadable = CapabilityAvailability.UNAVAILABLE,
    )
}
