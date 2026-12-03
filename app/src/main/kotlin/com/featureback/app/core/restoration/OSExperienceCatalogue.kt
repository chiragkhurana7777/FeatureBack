package com.featureback.app.core.restoration

import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType

/**
 * Catalogue of selectable Android OS experience profiles (Android 8 through Android 16).
 *
 * Profiles describe user-level experience goals only and never alter or downgrade the
 * installed operating system. Historical parity notes remain marked unverified until
 * concrete Stage 4 modules are implemented and verified.
 */
object OSExperienceCatalogue {

    const val DEFAULT_PREFERRED_VERSION = 13

    private val allModules = RestorationFeatureType.entries.toList()

    val profiles: List<OSExperienceProfile> = listOf(
        OSExperienceProfile(
            versionNumber = 8,
            versionLabel = "Android 8",
            apiLevel = 26,
            releaseName = "Oreo",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Classic uncluttered app-grid launcher layout via user-selected Home app.",
                "Direct folder-first local media viewer via MediaStore / Photo Picker.",
                "Compact Camera2 manual preset companion UI on capable sensors.",
            ),
            knownLimitations = listOf(
                "Legacy Oreo SystemUI quick settings, notification shade, and privileged BatteryStats cannot be restored without system privileges.",
                "Scoped storage and Android 11+ package visibility rules still govern third-party apps on newer hosts.",
            ),
            historicalVerificationNote = "Unverified — historical Android 8 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 9,
            versionLabel = "Android 9",
            apiLevel = 28,
            releaseName = "Pie",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Optional Home-role launcher inspired by classic app drawer ergonomics.",
                "Folder-centric local photo browsing via public media APIs.",
                "Live battery telemetry summary card via BatteryManager.",
            ),
            knownLimitations = listOf(
                "Pie-era 2-button navigation bar and privileged Recents overview hooks remain restricted to OEM system components.",
                "OEM Pie camera tuning cannot be reproduced on newer firmware.",
            ),
            historicalVerificationNote = "Unverified — historical Android 9 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 10,
            versionLabel = "Android 10",
            apiLevel = 29,
            releaseName = "Android 10 (Quince Tart)",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "User-selected Home role launcher layout and widget host styling.",
                "Chronological local gallery experience built on MediaStore.",
                "Camera2 companion capture controls where supported by device hardware.",
            ),
            knownLimitations = listOf(
                "System gesture navigation providers (QuickStep) and privileged power profiles cannot be replaced.",
            ),
            historicalVerificationNote = "Unverified — historical Android 10 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 11,
            versionLabel = "Android 11",
            apiLevel = 30,
            releaseName = "Android 11 (Red Velvet Cake)",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Classic 24-hour style battery telemetry presentation using app-observed charge samples.",
                "Non-destructive local media gallery with folder-first filters.",
                "Companion Camera2 capture layout with manual exposure/ISO sliders where hardware supports it.",
            ),
            knownLimitations = listOf(
                "Android 11 power menu smart-home controls and privileged BatteryStats remain system-owned.",
            ),
            historicalVerificationNote = "Unverified — historical Android 11 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 12,
            versionLabel = "Android 12",
            apiLevel = 31,
            releaseName = "Android 12 (Snow Cone)",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Material You-era spacing and classic grid launcher configuration.",
                "Camera2 companion experience on FULL/LEVEL_3 hardware.",
                "Live BatteryManager charge state and health indicators.",
            ),
            knownLimitations = listOf(
                "System clock, lockscreen, and Quick Settings tiles cannot be modified by non-root apps.",
            ),
            historicalVerificationNote = "Unverified — historical Android 12 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 13,
            versionLabel = "Android 13",
            apiLevel = 33,
            releaseName = "Android 13 (Tiramisu)",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Zero-permission Photo Picker & MediaStore gallery browsing experience.",
                "Standard Home-role launcher experience via LauncherApps and RoleManager.",
                "Camera2 manual & RAW companion controls on supported sensors.",
            ),
            knownLimitations = listOf(
                "System media player output switcher and privileged battery usage breakdowns remain restricted.",
            ),
            historicalVerificationNote = "Unverified — historical Android 13 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 14,
            versionLabel = "Android 14",
            apiLevel = 34,
            releaseName = "Android 14 (Upside Down Cake)",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Selected photos access & Photo Picker gallery experience.",
                "App-level Camera2 capture profiles and battery cycle/telemetry insights where exposed.",
            ),
            knownLimitations = listOf(
                "System lockscreen customization APIs and OEM camera extensions remain vendor-controlled.",
            ),
            historicalVerificationNote = "Unverified — historical Android 14 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 15,
            versionLabel = "Android 15",
            apiLevel = 35,
            releaseName = "Android 15 (Vanilla Ice Cream)",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Edge-to-edge Material 3 companion gallery, launcher, and Camera2 workflows.",
                "Public BatteryManager telemetry summaries.",
            ),
            knownLimitations = listOf(
                "Private Space system container and OEM-specific AI camera post-processing cannot be altered by third-party apps.",
            ),
            historicalVerificationNote = "Unverified — historical Android 15 UI/UX parity has not yet been tested by an active Stage 4 module.",
        ),
        OSExperienceProfile(
            versionNumber = 16,
            versionLabel = "Android 16",
            apiLevel = 36,
            releaseName = "Android 16 (Baklava)",
            availableModules = allModules,
            restorationPossibilities = listOf(
                "Modern public API baseline for Photo Picker, RoleManager Home role, Camera2, and BatteryManager.",
            ),
            knownLimitations = listOf(
                "OEM skin behaviors (e.g., realme UI / ColorOS system apps and ISP tuning) remain separate from user-space modules.",
            ),
            historicalVerificationNote = "Unverified — Android 16 module parity awaits Stage 4 module implementation.",
        ),
    )

    fun findByVersion(versionNumber: Int): OSExperienceProfile {
        return profiles.firstOrNull { it.versionNumber == versionNumber }
            ?: profiles.first { it.versionNumber == DEFAULT_PREFERRED_VERSION }
    }
}
