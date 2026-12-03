package com.featureback.app.core.device

import android.os.Build
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.OemProfile

/**
 * Abstraction over public OEM hardware/SoC [Build] properties for unit testing.
 */
interface OemBuildSource {
    val hardware: String?
    val board: String?
    val socManufacturer: String?
    val socModel: String?
}

object AndroidOemBuildSource : OemBuildSource {
    override val hardware: String? get() = Build.HARDWARE
    override val board: String? get() = Build.BOARD
    override val socManufacturer: String?
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MANUFACTURER else null
    override val socModel: String?
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null
}

/**
 * Identifies public OEM metadata using strictly supported [Build] fields.
 *
 * Never uses hidden APIs, reflection into restricted internals, root, or shell commands.
 * Any property unavailable through public APIs is reported as [OemProfile.UNKNOWN].
 */
class OEMDetector(
    private val deviceDetector: DeviceDetector = DeviceDetector(),
    private val oemBuildSource: OemBuildSource = AndroidOemBuildSource,
) {
    fun detect(): OemProfile {
        val deviceProfile = deviceDetector.detect()
        val manufacturer = normalizeUnknown(deviceProfile.manufacturer)
        val brand = normalizeUnknown(deviceProfile.brand)
        val model = normalizeUnknown(deviceProfile.model)

        return OemProfile(
            manufacturer = manufacturer,
            brand = brand,
            model = model,
            board = sanitize(oemBuildSource.board),
            hardware = sanitize(oemBuildSource.hardware),
            socManufacturer = sanitize(oemBuildSource.socManufacturer),
            socModel = sanitize(oemBuildSource.socModel),
            oemFamily = classifyOemFamily(manufacturer = manufacturer, brand = brand),
        )
    }

    private fun sanitize(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals(Build.UNKNOWN, ignoreCase = true)) {
            return OemProfile.UNKNOWN
        }
        return trimmed
    }

    private fun normalizeUnknown(value: String): String {
        return if (value == DeviceProfile.UNAVAILABLE || value.isBlank()) {
            OemProfile.UNKNOWN
        } else {
            value
        }
    }

    private fun classifyOemFamily(manufacturer: String, brand: String): String {
        val combined = "$manufacturer $brand".lowercase()
        return when {
            "realme" in combined -> "Realme / Oplus Family"
            "oppo" in combined -> "OPPO / Oplus Family"
            "oneplus" in combined -> "OnePlus / Oplus Family"
            "google" in combined -> "Google Pixel / AOSP"
            "samsung" in combined -> "Samsung"
            "xiaomi" in combined || "redmi" in combined || "poco" in combined -> "Xiaomi Ecosystem"
            "motorola" in combined -> "Motorola"
            "nothing" in combined -> "Nothing"
            "sony" in combined -> "Sony"
            "asus" in combined -> "ASUS"
            "vivo" in combined || "iqoo" in combined -> "vivo"
            manufacturer != OemProfile.UNKNOWN -> manufacturer
            brand != OemProfile.UNKNOWN -> brand
            else -> OemProfile.UNKNOWN
        }
    }
}
