package com.featureback.app.domain.models

/**
 * Snapshot of hardware and Android OS metadata detected from public [android.os.Build] fields.
 *
 * All string properties default to a human-readable fallback when unavailable on a device.
 */
data class DeviceProfile(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val codename: String,
    val androidRelease: String,
    val sdkVersion: Int,
    val buildDisplay: String,
    val buildFingerprint: String,
) {
    /** Formatted Android version label suitable for compact summary displays. */
    val formattedAndroidVersion: String
        get() = if (androidRelease == UNAVAILABLE) UNAVAILABLE else "Android $androidRelease"

    /** Formatted API level label, falling back cleanly if SDK detection is unavailable. */
    val formattedApiLevel: String
        get() = if (sdkVersion > 0) "API $sdkVersion" else UNAVAILABLE

    companion object {
        const val UNAVAILABLE = "Unavailable"
    }
}
