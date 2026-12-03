package com.featureback.app.features.diagnostics

import com.featureback.app.core.camera.CameraCapabilityScanner
import com.featureback.app.core.camera.CameraHardwareSource
import com.featureback.app.core.camera.RawCameraCharacteristics
import com.featureback.app.core.device.AndroidCapabilityChecker
import com.featureback.app.core.device.BuildPropertiesSource
import com.featureback.app.core.device.DeviceDetector
import com.featureback.app.core.device.HardwareFeatureSource
import com.featureback.app.core.device.HardwareInspector
import com.featureback.app.core.device.OEMDetector
import com.featureback.app.core.device.OemBuildSource
import com.featureback.app.core.device.PlatformCapabilitySource
import com.featureback.app.data.repository.DiagnosticsRepositoryImpl
import com.featureback.app.domain.models.CapabilityAvailability
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.repository.DiagnosticsRepository
import com.featureback.app.domain.repository.DiagnosticsScanState
import com.featureback.app.domain.usecase.RunDeviceDiagnosticsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosticsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun repositoryCachesScanUntilForceRefreshIsRequested() = runTest {
        var scanInvocations = 0
        val useCase = RunDeviceDiagnosticsUseCase(
            deviceDetector = DeviceDetector(
                object : BuildPropertiesSource {
                    override val manufacturer = "Google"
                    override val brand = "Google"
                    override val model = "Pixel"
                    override val device = "panther"
                    override val release = "16"
                    override val sdkInt = 36
                    override val display = "AP4A"
                    override val fingerprint = "fp"
                },
            ),
            oemDetector = OEMDetector(
                oemBuildSource = object : OemBuildSource {
                    override val hardware = "tensor"
                    override val board = "gs201"
                    override val socManufacturer = "Google"
                    override val socModel = "G2"
                },
            ),
            hardwareInspector = HardwareInspector(
                featureSource = object : HardwareFeatureSource {
                    override fun hasSystemFeature(featureName: String) = CapabilityAvailability.SUPPORTED
                },
            ),
            cameraCapabilityScanner = CameraCapabilityScanner(
                cameraSource = object : CameraHardwareSource {
                    override fun getCameraIds(): List<String> {
                        scanInvocations += 1
                        return emptyList()
                    }

                    override fun getCameraCharacteristics(cameraId: String): RawCameraCharacteristics {
                        error("Unused")
                    }
                },
            ),
            androidCapabilityChecker = AndroidCapabilityChecker(
                source = object : PlatformCapabilitySource {
                    override val sdkInt = 36
                    override fun isCamera2ServiceAvailable() = CapabilityAvailability.SUPPORTED
                    override fun isLauncherAppsServiceAvailable() = CapabilityAvailability.SUPPORTED
                    override fun isHomeRoleAvailable() = CapabilityAvailability.SUPPORTED
                    override fun isMediaStoreAvailable() = CapabilityAvailability.SUPPORTED
                    override fun isPhotoPickerAvailable() = CapabilityAvailability.SUPPORTED
                    override fun isFullMediaPermissionGranted() = CapabilityAvailability.UNSUPPORTED
                    override fun isBatteryManagerAvailable() = CapabilityAvailability.SUPPORTED
                    override fun readBatteryLevelPercent() = 80
                    override fun isBatteryTelemetryReadable() = CapabilityAvailability.SUPPORTED
                },
            ),
            ioDispatcher = testDispatcher,
        )

        val repo = DiagnosticsRepositoryImpl(useCase)
        val viewModel = DiagnosticsViewModel(repo)

        val initial = viewModel.uiState.first { it.snapshot != null }
        assertNotNull(initial.snapshot)
        assertEquals(1, scanInvocations)

        viewModel.runScan(forceRefresh = false)
        assertEquals(1, scanInvocations)

        viewModel.runScan(forceRefresh = true)
        assertEquals(2, scanInvocations)

        val report = initial.snapshot!!.compatibilityReports.first()
        viewModel.selectReport(report)
        assertEquals(report, viewModel.uiState.first { it.selectedReport != null }.selectedReport)

        viewModel.clearSelectedReport()
        assertNull(viewModel.uiState.first { it.selectedReport == null }.selectedReport)
    }

    @Test
    fun viewModelHandlesScanFailureWithoutCrashing() = runTest {
        val failingRepo = object : DiagnosticsRepository {
            private val state = MutableStateFlow<DiagnosticsScanState>(DiagnosticsScanState.Idle)
            override val scanState: StateFlow<DiagnosticsScanState> = state
            override suspend fun scanDevice(forceRefresh: Boolean): DeviceDiagnosticsSnapshot {
                state.value = DiagnosticsScanState.Failed("Simulated hardware failure")
                throw IllegalStateException("Simulated hardware failure")
            }
        }

        val viewModel = DiagnosticsViewModel(failingRepo)
        val uiState = viewModel.uiState.first { it.errorMessage != null }

        assertEquals("Simulated hardware failure", uiState.errorMessage)
        assertNull(uiState.snapshot)
    }
}
