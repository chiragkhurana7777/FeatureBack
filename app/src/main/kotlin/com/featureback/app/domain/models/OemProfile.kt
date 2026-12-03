package com.featureback.app.domain.models

/**
 * Publicly identifiable OEM metadata obtained strictly from [android.os.Build] fields.
 *
 * Returns [UNKNOWN] for fields or classifications that cannot be reliably determined
 * through public APIs.
 */
data class OemProfile(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val board: String,
    val hardware: String,
    val socManufacturer: String,
    val socModel: String,
    val oemFamily: String,
) {
    companion object {
        const val UNKNOWN = "Unknown"
    }
}
