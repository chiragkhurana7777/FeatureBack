package com.featureback.app.features.dashboard

import com.featureback.app.data.repository.DeviceRepository
import com.featureback.app.data.repository.FeatureCatalogueRepositoryImpl
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.FeatureStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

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
    fun uiState_emitsReadyWithDeviceProfileAndFourFeatureCategories() = runTest {
        val fakeProfile = DeviceProfile(
            manufacturer = "Google",
            brand = "Google",
            model = "Pixel 8",
            codename = "shiba",
            androidRelease = "15",
            sdkVersion = 35,
            buildDisplay = "AP4A.241205.013",
            buildFingerprint = "google/shiba/shiba:15/AP4A.241205.013/12621605:user/release-keys",
        )
        val viewModel = DashboardViewModel(
            deviceRepository = FakeDeviceRepository(fakeProfile),
            featureCatalogueRepository = FeatureCatalogueRepositoryImpl(),
        )

        val ready = viewModel.uiState.filterIsInstance<DashboardUiState.Ready>().first()

        assertEquals(fakeProfile, ready.deviceProfile)
        assertEquals(4, ready.featureCategories.size)
        assertEquals(
            listOf(
                "Camera Restoration",
                "Launcher Restoration",
                "Gallery Restoration",
                "Battery Experience",
            ),
            ready.featureCategories.map { it.name },
        )
        assertEquals(
            FeatureStatus.EXPERIMENTAL,
            ready.featureCategories.first { it.name == "Launcher Restoration" }.status,
        )
    }

    private class FakeDeviceRepository(
        private val profile: DeviceProfile,
    ) : DeviceRepository {
        override fun observeDeviceProfile(): Flow<DeviceProfile> = flowOf(profile)
        override fun getDeviceProfile(): DeviceProfile = profile
    }
}
