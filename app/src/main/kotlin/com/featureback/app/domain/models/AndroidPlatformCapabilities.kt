package com.featureback.app.domain.models

/**
 * Snapshot of public Android platform services and API integrations relevant to FeatureBack.
 *
 * Explicitly separates API presence from full module compatibility.
 */
data class AndroidPlatformCapabilities(
    val sdkInt: Int,
    val meetsMinimumSdk: Boolean,
    val camera2ServiceAvailable: CapabilityAvailability,
    val packageVisibilityRestricted: Boolean,
    val launcherAppsServiceAvailable: CapabilityAvailability,
    val homeRoleAvailable: CapabilityAvailability,
    val mediaStoreAvailable: CapabilityAvailability,
    val photoPickerAvailable: CapabilityAvailability,
    val fullMediaLibraryPermissionGranted: CapabilityAvailability,
    val batteryManagerAvailable: CapabilityAvailability,
    val batteryLevelPercent: Int?,
    val batteryTelemetryReadable: CapabilityAvailability,
    val notes: List<String> = emptyList(),
)
