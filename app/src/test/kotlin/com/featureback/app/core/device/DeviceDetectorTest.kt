package com.featureback.app.core.device

import com.featureback.app.domain.models.DeviceProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceDetectorTest {

    @Test
    fun detect_normalizesValidBuildProperties() {
        val source = FakeBuildPropertiesSource(
            manufacturer = "google",
            brand = "google",
            model = "Pixel 9",
            device = "tokay",
            release = "16",
            sdkInt = 36,
            display = "AP4A.250105.002",
            fingerprint = "google/tokay/tokay:16/AP4A.250105.002/123456:user/release-keys",
        )

        val profile = DeviceDetector(source).detect()

        assertEquals("Google", profile.manufacturer)
        assertEquals("Google", profile.brand)
        assertEquals("Pixel 9", profile.model)
        assertEquals("tokay", profile.codename)
        assertEquals("16", profile.androidRelease)
        assertEquals(36, profile.sdkVersion)
        assertEquals("Android 16", profile.formattedAndroidVersion)
        assertEquals("API 36", profile.formattedApiLevel)
        assertEquals("AP4A.250105.002", profile.buildDisplay)
        assertEquals(
            "google/tokay/tokay:16/AP4A.250105.002/123456:user/release-keys",
            profile.buildFingerprint,
        )
    }

    @Test
    fun detect_preservesMixedCaseManufacturer() {
        val source = FakeBuildPropertiesSource(
            manufacturer = "OnePlus",
            brand = "OnePlus",
            model = "CPH2581",
            device = "aston",
            release = "15",
            sdkInt = 35,
            display = "CPH2581_15.0.0",
            fingerprint = "OnePlus/CPH2581/aston:15/AP3A/1:user/release-keys",
        )

        val profile = DeviceDetector(source).detect()

        assertEquals("OnePlus", profile.manufacturer)
        assertEquals("OnePlus", profile.brand)
    }

    @Test
    fun detect_handlesNullBlankUnknownAndInvalidSdkSafely() {
        val source = FakeBuildPropertiesSource(
            manufacturer = null,
            brand = "   ",
            model = "unknown",
            device = "UNKNOWN",
            release = "",
            sdkInt = -1,
            display = null,
            fingerprint = "unknown",
        )

        val profile = DeviceDetector(source).detect()

        assertEquals(DeviceProfile.UNAVAILABLE, profile.manufacturer)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.brand)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.model)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.codename)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.androidRelease)
        assertEquals(0, profile.sdkVersion)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.formattedAndroidVersion)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.formattedApiLevel)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.buildDisplay)
        assertEquals(DeviceProfile.UNAVAILABLE, profile.buildFingerprint)
    }

    private data class FakeBuildPropertiesSource(
        override val manufacturer: String?,
        override val brand: String?,
        override val model: String?,
        override val device: String?,
        override val release: String?,
        override val sdkInt: Int,
        override val display: String?,
        override val fingerprint: String?,
    ) : BuildPropertiesSource
}
