package com.featureback.app.core.restoration

import com.featureback.app.domain.models.CompatibilityStatus
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationMethod
import com.featureback.app.domain.models.RestorationPlan
import java.util.UUID

/**
 * Builds an explicit, reviewable [RestorationPlan] before any state change can occur.
 */
class RestorationPlanner(
    private val methodResolver: RestorationMethodResolver = RestorationMethodResolver(),
    private val compatibilityChecker: RestorationCompatibilityChecker = RestorationCompatibilityChecker(),
    private val timeProviderMs: () -> Long = System::currentTimeMillis,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) {
    fun buildPlan(
        preferredExperience: OSExperienceProfile,
        feature: RestorationFeatureType,
        fallbackDeviceProfile: DeviceProfile,
        diagnosticsSnapshot: DeviceDiagnosticsSnapshot?,
    ): RestorationPlan {
        val compatibility = compatibilityChecker.evaluate(
            feature = feature,
            fallbackDeviceProfile = fallbackDeviceProfile,
            diagnosticsSnapshot = diagnosticsSnapshot,
        )
        val mapping = methodResolver.resolve(
            feature = feature,
            preferredExperience = preferredExperience,
            compatibility = compatibility,
        )

        val isSupportedForPreference =
            compatibility.status != CompatibilityStatus.UNSUPPORTED &&
                mapping.restorationMethod != RestorationMethod.UNSUPPORTED_SYSTEM_COMPONENT

        val whatWouldChange = if (isSupportedForPreference) {
            listOf(
                "Saves '${preferredExperience.versionLabel} • ${feature.displayName}' as an isolated experience preference inside FeatureBack's private app storage.",
                "Records this reversible configuration action in FeatureBack's local Restoration History.",
                "Does NOT execute Stage 4 restoration modules yet (active Camera/Launcher/Gallery/Battery modules are not implemented in Stage 3).",
            )
        } else {
            listOf(
                "No configuration changes will be applied because this feature is marked UNSUPPORTED on the detected device.",
            )
        }

        val whatRemainsUnchanged = listOf(
            "Installed OS (${compatibility.deviceOsLabel}) remains completely untouched — no OS downgrade or flashing.",
            "Bootloader, system partitions, recovery, kernel, and OEM firmware remain untouched.",
            "Original OEM Camera, Launcher, Gallery, and Settings apps remain intact.",
            "User photos, media, and personal files are never modified or deleted.",
        )

        val knownRisks = buildList {
            if (!compatibility.isDiagnosticsScanned) {
                add("Stage 2 hardware diagnostics have not been scanned yet; real device capability remains unverified.")
            }
            if (compatibility.status == CompatibilityStatus.LIMITED) {
                add("Compatibility is LIMITED; some capabilities or historical behaviors are unavailable on non-root Android.")
            }
            if (compatibility.status == CompatibilityStatus.EXPERIMENTAL) {
                add("Module approach is EXPERIMENTAL and subject to OEM gesture/system boundaries.")
            }
            add("Historical parity for ${preferredExperience.versionLabel} is currently unverified until Stage 4 modules are built.")
        }

        return RestorationPlan(
            planId = idGenerator(),
            preferredExperience = preferredExperience,
            feature = feature,
            currentDeviceOsLabel = compatibility.deviceOsLabel,
            currentDeviceModelLabel = compatibility.deviceModelLabel,
            requiredCapabilities = compatibility.requiredCapabilities,
            requiredPermissions = mapping.requiredPermissions,
            proposedMethod = mapping.restorationMethod,
            compatibilityStatus = compatibility.status,
            compatibilitySummary = compatibility.summary,
            compatibilityReport = compatibility.report,
            mapping = mapping,
            whatWouldChange = whatWouldChange,
            whatRemainsUnchanged = whatRemainsUnchanged,
            reversibilityInfo = mapping.reversibilitySummary,
            rollbackProcedure = mapping.rollbackProcedure,
            uninstallImpactNote = "Uninstalling FeatureBack removes FeatureBack's private preference store and Restoration History. It would NOT automatically revert external user choices made outside FeatureBack's private storage (such as an optional default Home app selected in future stages).",
            knownRisks = knownRisks,
            requiresUserApproval = true,
            canApplyPreference = isSupportedForPreference,
            generatedAtEpochMs = timeProviderMs(),
        )
    }
}
