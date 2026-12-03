package com.featureback.app.features.restoration

import com.featureback.app.core.restoration.InMemoryRestorationPreferencesStore
import com.featureback.app.core.restoration.RestorationEngine
import com.featureback.app.data.repository.DeviceRepository
import com.featureback.app.data.repository.RestorationRepositoryImpl
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationOperationState
import com.featureback.app.domain.repository.DiagnosticsRepository
import com.featureback.app.domain.repository.DiagnosticsScanState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RestorationViewModelTest {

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
    fun selectingOsAndFeatureUpdatesPlanAndRequiresPreviewApproval() = runTest {
        val repo = RestorationRepositoryImpl(InMemoryRestorationPreferencesStore())
        val viewModel = RestorationViewModel(
            restorationRepository = repo,
            diagnosticsRepository = FakeIdleDiagnosticsRepository(),
            restorationEngine = RestorationEngine(repo),
            deviceRepository = FakeDeviceRepository(),
        )

        viewModel.selectPreferredVersion(11)
        viewModel.selectFeature(RestorationFeatureType.GALLERY)

        val state = viewModel.uiState.first {
            it.selectedPreferredVersion == 11 && it.selectedFeature == RestorationFeatureType.GALLERY
        }
        assertEquals("Android 16", state.currentDeviceProfile.formattedAndroidVersion)
        assertEquals(11, state.currentPlan?.preferredExperience?.versionNumber)
        assertEquals(RestorationFeatureType.GALLERY, state.currentPlan?.feature)
        assertTrue(state.activePreferences.isEmpty())

        viewModel.openPreview()
        assertNotNull(viewModel.uiState.first { it.previewPlan != null }.previewPlan)

        viewModel.cancelPreview()
        val afterCancel = viewModel.uiState.first { it.previewPlan == null && it.history.isNotEmpty() }
        assertTrue(afterCancel.activePreferences.isEmpty())
        assertEquals(RestorationOperationState.CANCELLED, afterCancel.history.first().state)

        viewModel.openPreview()
        viewModel.confirmPreview()
        val afterConfirm = viewModel.uiState.first { it.activePreferences.containsKey(RestorationFeatureType.GALLERY) }
        assertEquals(11, afterConfirm.activePreferences[RestorationFeatureType.GALLERY]?.preferredVersionNumber)

        viewModel.restoreDefaults()
        val afterReset = viewModel.uiState.first { it.activePreferences.isEmpty() }
        assertNull(afterReset.activePreferences[RestorationFeatureType.GALLERY])
    }

    private class FakeDeviceRepository : DeviceRepository {
        private val profile = DeviceProfile(
            manufacturer = "Realme",
            brand = "Realme",
            model = "RMX3853",
            codename = "RE606FL1",
            androidRelease = "16",
            sdkVersion = 36,
            buildDisplay = "RMX3853_16.0.5.1310",
            buildFingerprint = "fp",
        )
        override fun observeDeviceProfile(): Flow<DeviceProfile> = flowOf(profile)
        override fun getDeviceProfile(): DeviceProfile = profile
    }

    private class FakeIdleDiagnosticsRepository : DiagnosticsRepository {
        override val scanState: StateFlow<DiagnosticsScanState> = MutableStateFlow(DiagnosticsScanState.Idle)
        override suspend fun scanDevice(forceRefresh: Boolean): DeviceDiagnosticsSnapshot {
            error("Not needed in this test")
        }
    }
}
