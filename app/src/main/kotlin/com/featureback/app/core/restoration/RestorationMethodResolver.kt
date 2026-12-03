package com.featureback.app.core.restoration

import com.featureback.app.domain.models.CompatibilityStatus
import com.featureback.app.domain.models.FeatureVersionMapping
import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationMethod

/**
 * Resolves how a requested ([RestorationFeatureType], [OSExperienceProfile]) pair should be
 * classified based on Stage 2 compatibility evidence and Android non-root boundaries.
 */
class RestorationMethodResolver {

    fun resolve(
        feature: RestorationFeatureType,
        preferredExperience: OSExperienceProfile,
        compatibility: RestorationCompatibilityEvaluation,
    ): FeatureVersionMapping {
        if (compatibility.status == CompatibilityStatus.UNSUPPORTED) {
            return buildUnsupportedMapping(feature, preferredExperience, compatibility)
        }

        return when (feature) {
            RestorationFeatureType.CAMERA -> resolveCamera(preferredExperience, compatibility)
            RestorationFeatureType.LAUNCHER -> resolveLauncher(preferredExperience, compatibility)
            RestorationFeatureType.GALLERY -> resolveGallery(preferredExperience, compatibility)
            RestorationFeatureType.BATTERY -> resolveBattery(preferredExperience, compatibility)
        }
    }

    private fun resolveCamera(
        preferred: OSExperienceProfile,
        compatibility: RestorationCompatibilityEvaluation,
    ): FeatureVersionMapping {
        return FeatureVersionMapping(
            feature = RestorationFeatureType.CAMERA,
            preferredExperience = preferred,
            requestedExperienceSummary = "${preferred.versionLabel}-inspired Camera companion presets and manual capture controls.",
            restorationMethod = RestorationMethod.PUBLIC_API_RECREATION,
            whatCanBeRestored = listOf(
                "Companion camera capture layout and manual exposure/ISO/focus presets via public Camera2 APIs.",
                "App-level viewfinder framing and capture workflow preferences inside FeatureBack.",
            ),
            whatCannotBeRestored = listOf(
                "Original OEM Camera APK, vendor HDR/night-mode ISP algorithms, or HAL firmware behavior.",
                "Restricted auxiliary physical lenses blocked from third-party Camera2 clients.",
            ),
            involvedApis = listOf("android.hardware.camera2.CameraManager", "CameraCharacteristics", "CameraCaptureSession (future Stage 4)"),
            requiredPermissions = listOf("android.permission.CAMERA (only requested in future Stage 4 when active capture is launched)"),
            reversibilitySummary = "Fully reversible: Stage 3 stores only an isolated FeatureBack preference; future companion capture leaves the OEM Camera app untouched.",
            rollbackProcedure = "Use Rollback or Restore Defaults inside Restoration History to revert FeatureBack's saved camera experience preference.",
            knownLimitations = buildList {
                addAll(compatibility.report?.limitations.orEmpty())
                add("Stage 3 creates the restoration plan and preference profile only; actual camera capture UI is deferred to Stage 4.")
            }.distinct(),
            historicalVerificationStatus = preferred.historicalVerificationNote,
        )
    }

    private fun resolveLauncher(
        preferred: OSExperienceProfile,
        compatibility: RestorationCompatibilityEvaluation,
    ): FeatureVersionMapping {
        return FeatureVersionMapping(
            feature = RestorationFeatureType.LAUNCHER,
            preferredExperience = preferred,
            requestedExperienceSummary = "${preferred.versionLabel}-inspired app drawer grid, home layout, and classic launcher ergonomics.",
            restorationMethod = RestorationMethod.ALTERNATIVE_APPLICATION,
            whatCanBeRestored = listOf(
                "Optional user-selected Home screen experience using standard LauncherApps and AppWidgetHost APIs.",
                "Classic drawer layout and icon grid preferences isolated inside an alternative launcher experience.",
            ),
            whatCannotBeRestored = listOf(
                "OEM system launcher package replacement or system-privileged QuickStep Recents & gesture navigation hooks.",
            ),
            involvedApis = listOf("android.content.pm.LauncherApps", "android.app.role.RoleManager (ROLE_HOME)", "android.appwidget.AppWidgetHost"),
            requiredPermissions = listOf("User-approved default Home role selection in Android Settings (optional, future Stage 4)"),
            reversibilitySummary = "Fully reversible: user can revert default Home app in Android Settings at any time; Stage 3 only stores isolated preferences.",
            rollbackProcedure = "Rollback in FeatureBack restores the prior saved preference; in future active launcher stages, switch default Home back to the OEM launcher.",
            knownLimitations = buildList {
                addAll(compatibility.report?.limitations.orEmpty())
                add("Stage 3 does not download external launcher APKs or switch the device's default Home role.")
            }.distinct(),
            historicalVerificationStatus = preferred.historicalVerificationNote,
        )
    }

    private fun resolveGallery(
        preferred: OSExperienceProfile,
        compatibility: RestorationCompatibilityEvaluation,
    ): FeatureVersionMapping {
        return FeatureVersionMapping(
            feature = RestorationFeatureType.GALLERY,
            preferredExperience = preferred,
            requestedExperienceSummary = "${preferred.versionLabel}-inspired chronological folder-first photo browsing experience.",
            restorationMethod = RestorationMethod.PUBLIC_API_RECREATION,
            whatCanBeRestored = listOf(
                "Non-destructive folder-first media viewer built over public MediaStore and Android Photo Picker APIs.",
                "Chronological album sorting and distraction-free presentation inside FeatureBack.",
            ),
            whatCannotBeRestored = listOf(
                "Replacing the OEM Gallery/Photos system application or bypassing scoped storage restrictions.",
            ),
            involvedApis = listOf("android.provider.MediaStore", "ACTION_PICK_IMAGES (Android Photo Picker)"),
            requiredPermissions = listOf(
                "None for Android Photo Picker scoped selection; optional READ_MEDIA_IMAGES (API 33+) or READ_EXTERNAL_STORAGE (API <=32) for full folder browsing in Stage 4.",
            ),
            reversibilitySummary = "Fully reversible and non-destructive: original user photos and OEM gallery apps are never overwritten or deleted.",
            rollbackProcedure = "Use Rollback or Restore Defaults to clear FeatureBack's saved gallery experience profile.",
            knownLimitations = buildList {
                addAll(compatibility.report?.limitations.orEmpty())
                add("Stage 3 does not request storage permissions or index user media files.")
            }.distinct(),
            historicalVerificationStatus = preferred.historicalVerificationNote,
        )
    }

    private fun resolveBattery(
        preferred: OSExperienceProfile,
        compatibility: RestorationCompatibilityEvaluation,
    ): FeatureVersionMapping {
        return FeatureVersionMapping(
            feature = RestorationFeatureType.BATTERY,
            preferredExperience = preferred,
            requestedExperienceSummary = "${preferred.versionLabel}-inspired battery telemetry timeline and power summary preferences.",
            restorationMethod = RestorationMethod.REVERSIBLE_CONFIGURATION,
            whatCanBeRestored = listOf(
                "App-level presentation preferences for live BatteryManager charge state, temperature, voltage, and session logs.",
            ),
            whatCannotBeRestored = listOf(
                "Privileged per-app historical BatteryStats, kernel wakelock tables, or OEM charging/thermal firmware policies (Unsupported System Component).",
            ),
            involvedApis = listOf("android.os.BatteryManager", "Intent.ACTION_BATTERY_CHANGED"),
            requiredPermissions = listOf("None required for public BatteryManager broadcasts"),
            reversibilitySummary = "Fully reversible: isolated strictly inside FeatureBack's local preferences.",
            rollbackProcedure = "Use Rollback or Restore Defaults inside Restoration History to restore the previous battery preference.",
            knownLimitations = buildList {
                addAll(compatibility.report?.limitations.orEmpty())
                add("Historical OS battery-stats replacement requires privileged system permissions and is unsupported without root.")
            }.distinct(),
            historicalVerificationStatus = preferred.historicalVerificationNote,
        )
    }

    private fun buildUnsupportedMapping(
        feature: RestorationFeatureType,
        preferred: OSExperienceProfile,
        compatibility: RestorationCompatibilityEvaluation,
    ): FeatureVersionMapping {
        return FeatureVersionMapping(
            feature = feature,
            preferredExperience = preferred,
            requestedExperienceSummary = "${preferred.versionLabel} ${feature.displayName} cannot be restored on this device configuration.",
            restorationMethod = RestorationMethod.UNSUPPORTED_SYSTEM_COMPONENT,
            whatCanBeRestored = emptyList(),
            whatCannotBeRestored = listOf(
                "${feature.displayName} requires hardware or platform services reported as UNSUPPORTED by Stage 2 diagnostics.",
                "System-level OEM replacement is prohibited under FeatureBack's non-root safety model.",
            ),
            involvedApis = listOf("None (blocked by compatibility check)"),
            requiredPermissions = emptyList(),
            reversibilitySummary = "No changes permitted; execution is blocked safely.",
            rollbackProcedure = "No rollback required because unsupported plans cannot be executed.",
            knownLimitations = buildList {
                add(compatibility.summary)
                addAll(compatibility.report?.missingRequirements.orEmpty())
            }.distinct(),
            historicalVerificationStatus = preferred.historicalVerificationNote,
        )
    }
}
