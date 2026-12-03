package com.featureback.app.core.restoration

import com.featureback.app.core.compatibility.CompatibilityEngine
import com.featureback.app.data.local.RestorationPreferencesStore
import com.featureback.app.data.repository.RestorationRepositoryImpl
import com.featureback.app.domain.models.ActiveRestorationPreference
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
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.HardwareProfile
import com.featureback.app.domain.models.OemProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationHistoryEntry
import com.featureback.app.domain.models.RestorationMethod
import com.featureback.app.domain.models.RestorationOperationState
import com.featureback.app.domain.models.RestorationResult
import com.featureback.app.domain.models.RollbackResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestorationEngineTest {

    @Test
    fun catalogueContainsAndroid8Through16WithUnverifiedHistoricalNotes() {
        val versions = OSExperienceCatalogue.profiles.map { it.versionNumber }
        assertEquals((8..16).toList(), versions)
        OSExperienceCatalogue.profiles.forEach { profile ->
            assertFalse(profile.isHistoricalParityVerified)
            assertTrue(profile.historicalVerificationNote.contains("Unverified", ignoreCase = true))
        }
    }

    @Test
    fun createPlan_distinguishesCurrentOsFromPreferredAndResolvesMethods() {
        val repo = RestorationRepositoryImpl(InMemoryRestorationPreferencesStore())
        val engine = RestorationEngine(repo)
        val snapshot = capableSnapshot()

        val galleryPlan = engine.createPlan(
            preferredVersionNumber = 13,
            feature = RestorationFeatureType.GALLERY,
            fallbackDeviceProfile = snapshot.deviceProfile,
            diagnosticsSnapshot = snapshot,
        )
        assertEquals("Android 16 (API 36)", galleryPlan.currentDeviceOsLabel)
        assertEquals("Android 13", galleryPlan.preferredExperience.versionLabel)
        assertEquals(RestorationMethod.PUBLIC_API_RECREATION, galleryPlan.proposedMethod)
        assertEquals(CompatibilityStatus.COMPATIBLE, galleryPlan.compatibilityStatus)
        assertTrue(galleryPlan.requiresUserApproval)
        assertTrue(galleryPlan.canApplyPreference)

        val launcherPlan = engine.createPlan(
            preferredVersionNumber = 10,
            feature = RestorationFeatureType.LAUNCHER,
            fallbackDeviceProfile = snapshot.deviceProfile,
            diagnosticsSnapshot = snapshot,
        )
        assertEquals(RestorationMethod.ALTERNATIVE_APPLICATION, launcherPlan.proposedMethod)
        assertEquals(CompatibilityStatus.EXPERIMENTAL, launcherPlan.compatibilityStatus)

        val batteryPlan = engine.createPlan(
            preferredVersionNumber = 11,
            feature = RestorationFeatureType.BATTERY,
            fallbackDeviceProfile = snapshot.deviceProfile,
            diagnosticsSnapshot = snapshot,
        )
        assertEquals(RestorationMethod.REVERSIBLE_CONFIGURATION, batteryPlan.proposedMethod)
        assertEquals(CompatibilityStatus.LIMITED, batteryPlan.compatibilityStatus)
    }

    @Test
    fun createPlan_marksUntestedDiagnosticsAsUnknownAndNotTested() {
        val repo = RestorationRepositoryImpl(InMemoryRestorationPreferencesStore())
        val engine = RestorationEngine(repo)

        val plan = engine.createPlan(
            preferredVersionNumber = 13,
            feature = RestorationFeatureType.CAMERA,
            fallbackDeviceProfile = sampleDeviceProfile(),
            diagnosticsSnapshot = null,
        )

        assertEquals(CompatibilityStatus.LIMITED, plan.compatibilityStatus)
        assertTrue(plan.compatibilitySummary.contains("Not Tested", ignoreCase = true))
        assertTrue(plan.requiredCapabilities.any { it.contains("Unknown", ignoreCase = true) })
    }

    @Test
    fun executePlan_blocksUnsupportedSystemComponentsWithoutChangingState() = runTest {
        val repo = RestorationRepositoryImpl(InMemoryRestorationPreferencesStore())
        val engine = RestorationEngine(repo)
        val unsupportedSnapshot = unsupportedSnapshot()

        val plan = engine.createPlan(
            preferredVersionNumber = 12,
            feature = RestorationFeatureType.CAMERA,
            fallbackDeviceProfile = unsupportedSnapshot.deviceProfile,
            diagnosticsSnapshot = unsupportedSnapshot,
        )

        assertEquals(RestorationMethod.UNSUPPORTED_SYSTEM_COMPONENT, plan.proposedMethod)
        assertEquals(CompatibilityStatus.UNSUPPORTED, plan.compatibilityStatus)
        assertFalse(plan.canApplyPreference)

        val result = engine.executePlan(plan, userApproved = true)
        assertTrue(result is RestorationResult.BlockedUnsupported)
        assertTrue(repo.activePreferences.value.isEmpty())
        assertEquals(RestorationOperationState.BLOCKED_UNSUPPORTED, repo.history.value.first().state)
    }

    @Test
    fun executePlan_respectsUserCancellationAndPreservesHistory() = runTest {
        val repo = RestorationRepositoryImpl(InMemoryRestorationPreferencesStore())
        val engine = RestorationEngine(repo)
        val snapshot = capableSnapshot()

        val plan = engine.createPlan(
            preferredVersionNumber = 13,
            feature = RestorationFeatureType.GALLERY,
            fallbackDeviceProfile = snapshot.deviceProfile,
            diagnosticsSnapshot = snapshot,
        )

        val result = engine.executePlan(plan, userApproved = false)

        assertTrue(result is RestorationResult.Cancelled)
        assertTrue(repo.activePreferences.value.isEmpty())
        assertEquals(1, repo.history.value.size)
        assertEquals(RestorationOperationState.CANCELLED, repo.history.value.first().state)
        assertFalse(repo.history.value.first().isRollbackEligible)
    }

    @Test
    fun rollback_restoresPreviousPreferenceAndChecksEligibility() = runTest {
        var clock = 1_000L
        var nextId = 1
        val repo = RestorationRepositoryImpl(InMemoryRestorationPreferencesStore())
        val stateManager = RestorationStateManager(repo, timeProviderMs = { ++clock })
        val rollbackManager = RollbackManager(
            repository = repo,
            stateManager = stateManager,
            timeProviderMs = { ++clock },
            idGenerator = { "rb-${nextId++}" },
        )
        val engine = RestorationEngine(
            repository = repo,
            planner = RestorationPlanner(timeProviderMs = { ++clock }, idGenerator = { "plan-${nextId++}" }),
            stateManager = stateManager,
            rollbackManager = rollbackManager,
            timeProviderMs = { ++clock },
            idGenerator = { "entry-${nextId++}" },
        )
        val snapshot = capableSnapshot()

        val firstPlan = engine.createPlan(11, RestorationFeatureType.BATTERY, snapshot.deviceProfile, snapshot)
        val firstResult = engine.executePlan(firstPlan, userApproved = true) as RestorationResult.PreferenceSaved
        val secondPlan = engine.createPlan(14, RestorationFeatureType.BATTERY, snapshot.deviceProfile, snapshot)
        val secondResult = engine.executePlan(secondPlan, userApproved = true) as RestorationResult.PreferenceSaved

        assertEquals(14, repo.activePreferences.value[RestorationFeatureType.BATTERY]?.preferredVersionNumber)

        // Older entry cannot be rolled back while newer preference is active.
        val staleRollback = engine.rollbackEntry(firstResult.historyEntry.entryId)
        assertTrue(staleRollback is RollbackResult.NotEligible)

        // Rolling back latest entry restores previous Android 11 preference.
        val validRollback = engine.rollbackEntry(secondResult.historyEntry.entryId)
        assertTrue(validRollback is RollbackResult.Success)
        assertEquals(11, repo.activePreferences.value[RestorationFeatureType.BATTERY]?.preferredVersionNumber)
        assertEquals(
            RestorationOperationState.ROLLED_BACK,
            repo.history.value.first { it.entryId == secondResult.historyEntry.entryId }.state,
        )

        // Rolling back first entry now clears the preference completely.
        val finalRollback = engine.rollbackEntry(firstResult.historyEntry.entryId)
        assertTrue(finalRollback is RollbackResult.Success)
        assertNull(repo.activePreferences.value[RestorationFeatureType.BATTERY])

        // Re-rolling back an already rolled-back entry is not eligible.
        assertTrue(engine.rollbackEntry(firstResult.historyEntry.entryId) is RollbackResult.NotEligible)
    }

    private fun sampleDeviceProfile() = DeviceProfile(
        manufacturer = "Realme",
        brand = "Realme",
        model = "RMX3853",
        codename = "RE606FL1",
        androidRelease = "16",
        sdkVersion = 36,
        buildDisplay = "RMX3853_16.0.5.1310(EX01)",
        buildFingerprint = "realme/RMX3853/RE606FL1:16/build:user/release-keys",
    )

    private fun capableSnapshot(): DeviceDiagnosticsSnapshot {
        val device = sampleDeviceProfile()
        val oem = OemProfile("Realme", "Realme", "RMX3853", "pineapple", "qcom", "QTI", "SM7675", "Realme / Oplus Family")
        val hardware = HardwareProfile(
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
        val cameraScan = CameraScanResult(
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
        val platform = AndroidPlatformCapabilities(
            sdkInt = 36,
            meetsMinimumSdk = true,
            camera2ServiceAvailable = CapabilityAvailability.SUPPORTED,
            packageVisibilityRestricted = true,
            launcherAppsServiceAvailable = CapabilityAvailability.SUPPORTED,
            homeRoleAvailable = CapabilityAvailability.SUPPORTED,
            mediaStoreAvailable = CapabilityAvailability.SUPPORTED,
            photoPickerAvailable = CapabilityAvailability.SUPPORTED,
            fullMediaLibraryPermissionGranted = CapabilityAvailability.UNSUPPORTED,
            batteryManagerAvailable = CapabilityAvailability.SUPPORTED,
            batteryLevelPercent = 88,
            batteryTelemetryReadable = CapabilityAvailability.SUPPORTED,
        )
        val reports = CompatibilityEngine().evaluateAll(device, oem, hardware, cameraScan, platform)
        return DeviceDiagnosticsSnapshot(device, oem, hardware, cameraScan, platform, reports, 1000L, 25L)
    }

    private fun unsupportedSnapshot(): DeviceDiagnosticsSnapshot {
        val device = sampleDeviceProfile()
        val oem = OemProfile("Realme", "Realme", "RMX3853", "pineapple", "qcom", "QTI", "SM7675", "Realme / Oplus Family")
        val hardware = HardwareProfile(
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
        val cameraScan = CameraScanResult(
            status = CameraScanStatus.UNAVAILABLE,
            cameras = emptyList(),
            cameraXIntegrationStatus = CameraXIntegrationStatus.NOT_INTEGRATED,
            diagnosticMessage = "CameraManager unavailable",
        )
        val platform = AndroidPlatformCapabilities(
            sdkInt = 36,
            meetsMinimumSdk = true,
            camera2ServiceAvailable = CapabilityAvailability.UNAVAILABLE,
            packageVisibilityRestricted = true,
            launcherAppsServiceAvailable = CapabilityAvailability.UNAVAILABLE,
            homeRoleAvailable = CapabilityAvailability.UNAVAILABLE,
            mediaStoreAvailable = CapabilityAvailability.UNAVAILABLE,
            photoPickerAvailable = CapabilityAvailability.UNAVAILABLE,
            fullMediaLibraryPermissionGranted = CapabilityAvailability.UNSUPPORTED,
            batteryManagerAvailable = CapabilityAvailability.UNAVAILABLE,
            batteryLevelPercent = null,
            batteryTelemetryReadable = CapabilityAvailability.UNAVAILABLE,
        )
        val reports = CompatibilityEngine().evaluateAll(device, oem, hardware, cameraScan, platform)
        return DeviceDiagnosticsSnapshot(device, oem, hardware, cameraScan, platform, reports, 1000L, 20L)
    }
}

internal class InMemoryRestorationPreferencesStore : RestorationPreferencesStore {
    private var preferredVersion = OSExperienceCatalogue.DEFAULT_PREFERRED_VERSION
    private var activePrefs: Map<RestorationFeatureType, ActiveRestorationPreference> = emptyMap()
    private var historyEntries: List<RestorationHistoryEntry> = emptyList()

    override fun loadPreferredVersion(defaultVersion: Int) = preferredVersion
    override fun savePreferredVersion(versionNumber: Int) { preferredVersion = versionNumber }
    override fun loadActivePreferences() = activePrefs
    override fun saveActivePreferences(preferences: Map<RestorationFeatureType, ActiveRestorationPreference>) {
        activePrefs = preferences
    }
    override fun loadHistory() = historyEntries
    override fun saveHistory(entries: List<RestorationHistoryEntry>) { historyEntries = entries }
}
