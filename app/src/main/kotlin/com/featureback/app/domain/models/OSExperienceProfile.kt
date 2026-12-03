package com.featureback.app.domain.models

/**
 * Target Android feature category supported by Stage 3's Feature-to-Version mapping.
 */
enum class RestorationFeatureType(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val iconKey: FeatureIconKey,
) {
    CAMERA(
        id = "camera_restoration",
        displayName = "Camera Experience",
        shortLabel = "Camera",
        iconKey = FeatureIconKey.CAMERA,
    ),
    LAUNCHER(
        id = "launcher_restoration",
        displayName = "Launcher Experience",
        shortLabel = "Launcher",
        iconKey = FeatureIconKey.LAUNCHER,
    ),
    GALLERY(
        id = "gallery_restoration",
        displayName = "Gallery Experience",
        shortLabel = "Gallery",
        iconKey = FeatureIconKey.GALLERY,
    ),
    BATTERY(
        id = "battery_experience",
        displayName = "Battery Experience",
        shortLabel = "Battery",
        iconKey = FeatureIconKey.BATTERY,
    ),
}

/**
 * Represents a user-selectable Android OS experience profile (Android 8 through Android 16).
 *
 * This is strictly an experience preference profile and never triggers OS downgrades,
 * firmware flashing, or system modifications.
 */
data class OSExperienceProfile(
    val versionNumber: Int,
    val versionLabel: String,
    val apiLevel: Int,
    val releaseName: String,
    val availableModules: List<RestorationFeatureType>,
    val restorationPossibilities: List<String>,
    val knownLimitations: List<String>,
    val historicalVerificationNote: String,
    val isHistoricalParityVerified: Boolean = false,
)
