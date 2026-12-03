package com.featureback.app.domain.models

/**
 * Evidence-based compatibility rating produced by the Stage 2 CompatibilityEngine.
 */
enum class CompatibilityStatus(val label: String) {
    COMPATIBLE("Compatible"),
    LIMITED("Limited"),
    UNSUPPORTED("Unsupported"),
    EXPERIMENTAL("Experimental"),
}

/**
 * Detailed compatibility assessment for a single FeatureBack restoration module.
 */
data class CompatibilityReport(
    val featureId: String,
    val featureName: String,
    val iconKey: FeatureIconKey,
    val status: CompatibilityStatus,
    val shortExplanation: String,
    val detectedItems: List<String>,
    val supportingEvidence: List<String>,
    val missingRequirements: List<String>,
    val limitations: List<String>,
    val suggestedNextAction: String,
)

/**
 * Complete Stage 2 diagnostic snapshot for the host Android device.
 *
 * Note: Intentionally omits [DeviceProfile.buildFingerprint] from summary projections
 * to avoid unnecessary device-identifying exposure.
 */
data class DeviceDiagnosticsSnapshot(
    val deviceProfile: DeviceProfile,
    val oemProfile: OemProfile,
    val hardwareProfile: HardwareProfile,
    val cameraScanResult: CameraScanResult,
    val platformCapabilities: AndroidPlatformCapabilities,
    val compatibilityReports: List<CompatibilityReport>,
    val scannedAtEpochMs: Long,
    val scanDurationMs: Long,
    val errorMessages: List<String> = emptyList(),
) {
    val compatibleCount: Int
        get() = compatibilityReports.count { it.status == CompatibilityStatus.COMPATIBLE }
    val limitedCount: Int
        get() = compatibilityReports.count { it.status == CompatibilityStatus.LIMITED }
    val unsupportedCount: Int
        get() = compatibilityReports.count { it.status == CompatibilityStatus.UNSUPPORTED }
    val experimentalCount: Int
        get() = compatibilityReports.count { it.status == CompatibilityStatus.EXPERIMENTAL }
}
