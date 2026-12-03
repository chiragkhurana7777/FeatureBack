package com.featureback.app.core.restoration

import com.featureback.app.domain.models.CompatibilityReport
import com.featureback.app.domain.models.CompatibilityStatus
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.RestorationFeatureType

/**
 * Result of consulting Stage 2 diagnostics for a specific [RestorationFeatureType].
 */
data class RestorationCompatibilityEvaluation(
    val status: CompatibilityStatus,
    val isDiagnosticsScanned: Boolean,
    val deviceOsLabel: String,
    val deviceModelLabel: String,
    val summary: String,
    val requiredCapabilities: List<String>,
    val report: CompatibilityReport?,
)

/**
 * Integrates Stage 2 [DeviceDiagnosticsSnapshot] and [CompatibilityReport] directly
 * without duplicating hardware detection logic.
 */
class RestorationCompatibilityChecker {

    fun evaluate(
        feature: RestorationFeatureType,
        fallbackDeviceProfile: DeviceProfile,
        diagnosticsSnapshot: DeviceDiagnosticsSnapshot?,
    ): RestorationCompatibilityEvaluation {
        if (diagnosticsSnapshot == null) {
            val osLabel = buildOsLabel(fallbackDeviceProfile)
            val modelLabel = "${fallbackDeviceProfile.manufacturer} ${fallbackDeviceProfile.model}".trim()
            return RestorationCompatibilityEvaluation(
                status = CompatibilityStatus.LIMITED,
                isDiagnosticsScanned = false,
                deviceOsLabel = osLabel,
                deviceModelLabel = modelLabel,
                summary = "Not Tested — Run a Stage 2 compatibility scan to verify hardware and API support before relying on this module.",
                requiredCapabilities = listOf("Unknown (Stage 2 hardware scan not yet executed)"),
                report = null,
            )
        }

        val profile = diagnosticsSnapshot.deviceProfile
        val report = diagnosticsSnapshot.compatibilityReports.firstOrNull { it.featureId == feature.id }
        val osLabel = buildOsLabel(profile)
        val modelLabel = "${profile.manufacturer} ${profile.model}".trim()

        if (report == null) {
            return RestorationCompatibilityEvaluation(
                status = CompatibilityStatus.LIMITED,
                isDiagnosticsScanned = true,
                deviceOsLabel = osLabel,
                deviceModelLabel = modelLabel,
                summary = "Unknown — Compatibility report for ${feature.displayName} was unavailable in the latest scan.",
                requiredCapabilities = listOf("Unknown (Missing module report)"),
                report = null,
            )
        }

        val requiredCapabilities = buildList {
            addAll(report.detectedItems)
            if (report.missingRequirements.isNotEmpty()) {
                addAll(report.missingRequirements.map { "Missing: $it" })
            }
        }

        return RestorationCompatibilityEvaluation(
            status = report.status,
            isDiagnosticsScanned = true,
            deviceOsLabel = osLabel,
            deviceModelLabel = modelLabel,
            summary = report.shortExplanation,
            requiredCapabilities = requiredCapabilities,
            report = report,
        )
    }

    private fun buildOsLabel(profile: DeviceProfile): String {
        return "${profile.formattedAndroidVersion} (${profile.formattedApiLevel})"
    }
}
