package com.featureback.app.core.device

import android.os.Build
import com.featureback.app.domain.models.DeviceProfile
import java.util.Locale

/**
 * Abstraction over Android [Build] properties so device detection remains
 * deterministic and unit-testable without Robolectric or special permissions.
 */
interface BuildPropertiesSource {
    val manufacturer: String?
    val brand: String?
    val model: String?
    val device: String?
    val release: String?
    val sdkInt: Int
    val display: String?
    val fingerprint: String?
}

/**
 * Default [BuildPropertiesSource] backed directly by public [android.os.Build] fields.
 */
object AndroidBuildPropertiesSource : BuildPropertiesSource {
    override val manufacturer: String? get() = Build.MANUFACTURER
    override val brand: String? get() = Build.BRAND
    override val model: String? get() = Build.MODEL
    override val device: String? get() = Build.DEVICE
    override val release: String? get() = Build.VERSION.RELEASE
    override val sdkInt: Int get() = Build.VERSION.SDK_INT
    override val display: String? get() = Build.DISPLAY
    override val fingerprint: String? get() = Build.FINGERPRINT
}

/**
 * Detects hardware and OS metadata using public Android [Build] properties.
 *
 * Requires zero runtime permissions and no root access.
 */
class DeviceDetector(
    private val buildProperties: BuildPropertiesSource = AndroidBuildPropertiesSource,
) {
    /** Reads and normalizes the current device's [DeviceProfile]. */
    fun detect(): DeviceProfile {
        return DeviceProfile(
            manufacturer = formatDisplayLabel(sanitize(buildProperties.manufacturer)),
            brand = formatDisplayLabel(sanitize(buildProperties.brand)),
            model = sanitize(buildProperties.model),
            codename = sanitize(buildProperties.device),
            androidRelease = sanitize(buildProperties.release),
            sdkVersion = buildProperties.sdkInt.takeIf { it > 0 } ?: 0,
            buildDisplay = sanitize(buildProperties.display),
            buildFingerprint = sanitize(buildProperties.fingerprint),
        )
    }

    private fun sanitize(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        // Android's Build.UNKNOWN literal ("unknown") indicates an unreported field.
        if (trimmed.isEmpty() || trimmed.equals(Build.UNKNOWN, ignoreCase = true)) {
            return DeviceProfile.UNAVAILABLE
        }
        return trimmed
    }

    private fun formatDisplayLabel(value: String): String {
        if (value == DeviceProfile.UNAVAILABLE) return value
        // Capitalize all-lowercase OEM strings (e.g., "google" -> "Google") while preserving mixed case ("OnePlus").
        return if (value.all { !it.isLetter() || it.isLowerCase() }) {
            value.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
        } else {
            value
        }
    }
}
