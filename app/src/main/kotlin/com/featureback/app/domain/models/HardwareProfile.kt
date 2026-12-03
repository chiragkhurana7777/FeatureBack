package com.featureback.app.domain.models

/**
 * Single public system hardware feature entry inspected via PackageManager.
 */
data class HardwareFeatureStatus(
    val featureId: String,
    val displayName: String,
    val availability: CapabilityAvailability,
)

/**
 * Aggregated hardware feature profile detected from public system feature flags.
 */
data class HardwareProfile(
    val hasAnyCamera: CapabilityAvailability,
    val hasBackCamera: CapabilityAvailability,
    val hasFrontCamera: CapabilityAvailability,
    val hasExternalCamera: CapabilityAvailability,
    val hasCameraFlash: CapabilityAvailability,
    val hasCameraAutofocus: CapabilityAvailability,
    val hasManualSensorFeature: CapabilityAvailability,
    val hasManualPostProcessingFeature: CapabilityAvailability,
    val hasRawCapabilityFeature: CapabilityAvailability,
    val hasFullLevelFeature: CapabilityAvailability,
    val hasHomeScreenSupport: CapabilityAvailability,
    val hasAppWidgetsSupport: CapabilityAvailability,
    val inspectedFeatures: List<HardwareFeatureStatus>,
    val diagnosticNotes: List<String> = emptyList(),
)
