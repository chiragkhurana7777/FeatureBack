package com.featureback.app.core.device

import android.content.pm.PackageManager
import com.featureback.app.domain.models.CapabilityAvailability
import com.featureback.app.domain.models.OemProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OemAndCapabilityInspectorsTest {

    @Test
    fun oemDetector_identifiesRealmeAndReturnsUnknownForUnavailableFields() {
        val deviceDetector = DeviceDetector(
            buildProperties = FakeBuildProperties(
                manufacturer = "realme",
                brand = "realme",
                model = "RMX3853",
                device = "RE606FL1",
                release = "16",
                sdkInt = 36,
                display = "RMX3853_16.0.5.1310(EX01)",
                fingerprint = "realme/RMX3853/RE606FL1:16/build:user/release-keys",
            ),
        )
        val oemDetector = OEMDetector(
            deviceDetector = deviceDetector,
            oemBuildSource = FakeOemBuildSource(
                hardware = "qcom",
                board = "pineapple",
                socManufacturer = null,
                socModel = "unknown",
            ),
        )

        val profile = oemDetector.detect()

        assertEquals("Realme", profile.manufacturer)
        assertEquals("Realme", profile.brand)
        assertEquals("RMX3853", profile.model)
        assertEquals("Realme / Oplus Family", profile.oemFamily)
        assertEquals("qcom", profile.hardware)
        assertEquals("pineapple", profile.board)
        assertEquals(OemProfile.UNKNOWN, profile.socManufacturer)
        assertEquals(OemProfile.UNKNOWN, profile.socModel)
    }

    @Test
    fun hardwareInspector_distinguishesSupportedUnsupportedAndRestrictedFlags() {
        val inspector = HardwareInspector(
            featureSource = object : HardwareFeatureSource {
                override fun hasSystemFeature(featureName: String): CapabilityAvailability = when (featureName) {
                    PackageManager.FEATURE_CAMERA_ANY,
                    PackageManager.FEATURE_CAMERA,
                    PackageManager.FEATURE_HOME_SCREEN,
                    -> CapabilityAvailability.SUPPORTED
                    PackageManager.FEATURE_CAMERA_FLASH -> CapabilityAvailability.ACCESS_DENIED
                    PackageManager.FEATURE_CAMERA_CAPABILITY_RAW -> CapabilityAvailability.UNAVAILABLE
                    else -> CapabilityAvailability.UNSUPPORTED
                }
            },
            sdkInt = 36,
        )

        val profile = inspector.inspect()

        assertEquals(CapabilityAvailability.SUPPORTED, profile.hasAnyCamera)
        assertEquals(CapabilityAvailability.ACCESS_DENIED, profile.hasCameraFlash)
        assertEquals(CapabilityAvailability.UNAVAILABLE, profile.hasRawCapabilityFeature)
        assertEquals(CapabilityAvailability.UNSUPPORTED, profile.hasManualSensorFeature)
        assertEquals(2, profile.diagnosticNotes.size)
    }

    @Test
    fun androidCapabilityChecker_reportsRestrictedMediaAndServiceStates() {
        val checker = AndroidCapabilityChecker(
            source = FakePlatformSource(
                sdkInt = 36,
                camera2 = CapabilityAvailability.SUPPORTED,
                launcherApps = CapabilityAvailability.SUPPORTED,
                homeRole = CapabilityAvailability.SUPPORTED,
                mediaStore = CapabilityAvailability.SUPPORTED,
                photoPicker = CapabilityAvailability.SUPPORTED,
                fullMedia = CapabilityAvailability.UNSUPPORTED,
                batteryManager = CapabilityAvailability.SUPPORTED,
                batteryLevel = 84,
                batteryTelemetry = CapabilityAvailability.SUPPORTED,
            ),
        )

        val caps = checker.check()

        assertTrue(caps.meetsMinimumSdk)
        assertTrue(caps.packageVisibilityRestricted)
        assertEquals(84, caps.batteryLevelPercent)
        assertEquals(CapabilityAvailability.UNSUPPORTED, caps.fullMediaLibraryPermissionGranted)
        assertFalse(caps.notes.isEmpty())
    }

    private data class FakeBuildProperties(
        override val manufacturer: String?,
        override val brand: String?,
        override val model: String?,
        override val device: String?,
        override val release: String?,
        override val sdkInt: Int,
        override val display: String?,
        override val fingerprint: String?,
    ) : BuildPropertiesSource

    private data class FakeOemBuildSource(
        override val hardware: String?,
        override val board: String?,
        override val socManufacturer: String?,
        override val socModel: String?,
    ) : OemBuildSource

    private data class FakePlatformSource(
        override val sdkInt: Int,
        val camera2: CapabilityAvailability,
        val launcherApps: CapabilityAvailability,
        val homeRole: CapabilityAvailability,
        val mediaStore: CapabilityAvailability,
        val photoPicker: CapabilityAvailability,
        val fullMedia: CapabilityAvailability,
        val batteryManager: CapabilityAvailability,
        val batteryLevel: Int?,
        val batteryTelemetry: CapabilityAvailability,
    ) : PlatformCapabilitySource {
        override fun isCamera2ServiceAvailable() = camera2
        override fun isLauncherAppsServiceAvailable() = launcherApps
        override fun isHomeRoleAvailable() = homeRole
        override fun isMediaStoreAvailable() = mediaStore
        override fun isPhotoPickerAvailable() = photoPicker
        override fun isFullMediaPermissionGranted() = fullMedia
        override fun isBatteryManagerAvailable() = batteryManager
        override fun readBatteryLevelPercent() = batteryLevel
        override fun isBatteryTelemetryReadable() = batteryTelemetry
    }
}
