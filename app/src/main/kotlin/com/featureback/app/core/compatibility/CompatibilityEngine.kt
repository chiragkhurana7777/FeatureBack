package com.featureback.app.core.compatibility

import com.featureback.app.domain.models.AndroidPlatformCapabilities
import com.featureback.app.domain.models.CameraHardwareLevel
import com.featureback.app.domain.models.CameraScanResult
import com.featureback.app.domain.models.CameraScanStatus
import com.featureback.app.domain.models.CameraXIntegrationStatus
import com.featureback.app.domain.models.CapabilityAvailability
import com.featureback.app.domain.models.CompatibilityReport
import com.featureback.app.domain.models.CompatibilityStatus
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.FeatureIconKey
import com.featureback.app.domain.models.HardwareProfile
import com.featureback.app.domain.models.OemProfile

/**
 * Evidence-based compatibility evaluation engine for FeatureBack modules.
 *
 * Never infers compatibility solely from Android OS version. Every status is
 * derived from observed hardware flags, Camera2 characteristics, and public API checks.
 */
class CompatibilityEngine {

    fun evaluateAll(
        deviceProfile: DeviceProfile,
        oemProfile: OemProfile,
        hardwareProfile: HardwareProfile,
        cameraScanResult: CameraScanResult,
        platformCapabilities: AndroidPlatformCapabilities,
    ): List<CompatibilityReport> {
        return listOf(
            evaluateCameraRestoration(
                oemProfile = oemProfile,
                hardwareProfile = hardwareProfile,
                cameraScan = cameraScanResult,
                platform = platformCapabilities,
            ),
            evaluateLauncherRestoration(
                hardwareProfile = hardwareProfile,
                platform = platformCapabilities,
            ),
            evaluateGalleryRestoration(
                platform = platformCapabilities,
            ),
            evaluateBatteryExperience(
                deviceProfile = deviceProfile,
                platform = platformCapabilities,
            ),
        )
    }

    fun evaluateCameraRestoration(
        oemProfile: OemProfile,
        hardwareProfile: HardwareProfile,
        cameraScan: CameraScanResult,
        platform: AndroidPlatformCapabilities,
    ): CompatibilityReport {
        val detectedItems = buildList {
            add("Camera2 Service: ${platform.camera2ServiceAvailable.label}")
            add("Any Camera Hardware Flag: ${hardwareProfile.hasAnyCamera.label}")
            add("Camera Scan Status: ${cameraScan.status.label} (${cameraScan.totalCameras} cameras)")
            add("CameraX Runtime: ${cameraScan.cameraXIntegrationStatus.label}")
            if (cameraScan.cameras.isNotEmpty()) {
                val levels = cameraScan.cameras.joinToString(", ") { "${it.cameraId}:${it.hardwareLevel.label}" }
                add("Detected Hardware Levels: $levels")
            }
        }

        val supportingEvidence = mutableListOf<String>()
        val missingRequirements = mutableListOf<String>()
        val limitations = mutableListOf(
            "OEM proprietary camera post-processing (HDR, night mode, vendor tuning) cannot be restored via public Android APIs.",
        )

        if (cameraScan.cameraXIntegrationStatus == CameraXIntegrationStatus.NOT_INTEGRATED) {
            limitations += "CameraX libraries are not bundled in Stage 2; Camera2 support does not guarantee CameraX vendor extension parity."
        }

        if (cameraScan.status == CameraScanStatus.NOT_TESTED) {
            missingRequirements += "Camera2 capability scan has not been executed yet."
            return CompatibilityReport(
                featureId = "camera_restoration",
                featureName = "Camera Restoration",
                iconKey = FeatureIconKey.CAMERA,
                status = CompatibilityStatus.LIMITED,
                shortExplanation = "Camera hardware has not been scanned yet; compatibility cannot be confirmed without Camera2 inspection.",
                detectedItems = detectedItems,
                supportingEvidence = listOf("Camera2 service status: ${platform.camera2ServiceAvailable.label}."),
                missingRequirements = missingRequirements,
                limitations = limitations,
                suggestedNextAction = "Run a device scan to inspect Camera2 hardware levels, manual controls, and RAW support.",
            )
        }

        if (cameraScan.status == CameraScanStatus.LIMITED_ACCESS ||
            platform.camera2ServiceAvailable == CapabilityAvailability.ACCESS_DENIED
        ) {
            missingRequirements += "Camera enumeration or characteristics access was restricted (${cameraScan.diagnosticMessage ?: "SecurityException"})."
            if (hardwareProfile.hasAnyCamera == CapabilityAvailability.SUPPORTED) {
                supportingEvidence += "PackageManager reports camera hardware is present on this device."
            }
            return CompatibilityReport(
                featureId = "camera_restoration",
                featureName = "Camera Restoration",
                iconKey = FeatureIconKey.CAMERA,
                status = CompatibilityStatus.LIMITED,
                shortExplanation = "Camera2 inspection was restricted by system policy or permission; full manual/RAW capabilities remain unverified.",
                detectedItems = detectedItems,
                supportingEvidence = supportingEvidence,
                missingRequirements = missingRequirements,
                limitations = limitations,
                suggestedNextAction = "Check device camera policy restrictions and re-scan once camera enumeration is permitted.",
            )
        }

        val noCameraService = platform.camera2ServiceAvailable == CapabilityAvailability.UNAVAILABLE ||
            platform.camera2ServiceAvailable == CapabilityAvailability.UNSUPPORTED ||
            cameraScan.status == CameraScanStatus.UNAVAILABLE
        val noCameraHardware = hardwareProfile.hasAnyCamera == CapabilityAvailability.UNSUPPORTED &&
            cameraScan.cameras.isEmpty()

        if (noCameraService || noCameraHardware || cameraScan.status == CameraScanStatus.ERROR) {
            missingRequirements += cameraScan.diagnosticMessage ?: "No usable Camera2 hardware or service was detected."
            return CompatibilityReport(
                featureId = "camera_restoration",
                featureName = "Camera Restoration",
                iconKey = FeatureIconKey.CAMERA,
                status = CompatibilityStatus.UNSUPPORTED,
                shortExplanation = "No accessible Camera2 device was detected for companion camera restoration.",
                detectedItems = detectedItems,
                supportingEvidence = emptyList(),
                missingRequirements = missingRequirements,
                limitations = limitations,
                suggestedNextAction = "Verify camera hardware availability; devices without Camera2 support cannot host Camera Restoration.",
            )
        }

        val backwardCompatibleCameras = cameraScan.cameras.filter {
            it.backwardCompatible == CapabilityAvailability.SUPPORTED
        }
        if (backwardCompatibleCameras.isEmpty()) {
            missingRequirements += "None of the detected camera IDs advertise BACKWARD_COMPATIBLE output support."
            return CompatibilityReport(
                featureId = "camera_restoration",
                featureName = "Camera Restoration",
                iconKey = FeatureIconKey.CAMERA,
                status = CompatibilityStatus.UNSUPPORTED,
                shortExplanation = "Detected cameras do not support standard backward-compatible Camera2 capture streams.",
                detectedItems = detectedItems,
                supportingEvidence = emptyList(),
                missingRequirements = missingRequirements,
                limitations = limitations,
                suggestedNextAction = "Inspect per-camera capabilities; standard image capture requires BACKWARD_COMPATIBLE streams.",
            )
        }

        supportingEvidence += "${backwardCompatibleCameras.size} backward-compatible Camera2 sensor(s) detected (${cameraScan.backCameraCount} back, ${cameraScan.frontCameraCount} front, ${cameraScan.externalCameraCount} external)."
        if (cameraScan.anyFlashSupported) {
            supportingEvidence += "Camera flash unit detected via CameraCharacteristics."
        }

        val hasFullOrLevel3 = backwardCompatibleCameras.any {
            it.hardwareLevel == CameraHardwareLevel.FULL || it.hardwareLevel == CameraHardwareLevel.LEVEL_3
        }
        val hasManualControls = cameraScan.anyManualSensorSupported
        val hasManualPost = cameraScan.anyManualPostProcessingSupported
        val hasRaw = cameraScan.anyRawSupported

        if (hasFullOrLevel3) supportingEvidence += "At least one camera reports FULL or LEVEL_3 Camera2 hardware support."
        else missingRequirements += "No camera reports FULL or LEVEL_3 hardware level (only LIMITED/LEGACY available)."

        if (hasManualControls) supportingEvidence += "MANUAL_SENSOR capability is supported for manual exposure/ISO/focus controls."
        else missingRequirements += "MANUAL_SENSOR capability is not reported."

        if (hasManualPost) supportingEvidence += "MANUAL_POST_PROCESSING capability is supported."
        else limitations += "MANUAL_POST_PROCESSING is unavailable on detected cameras; tone/color curve control will be limited."

        if (hasRaw) supportingEvidence += "RAW_SENSOR capture capability is supported."
        else limitations += "RAW capture capability is not exposed; companion capture will rely on JPEG/YUV streams."

        if (oemProfile.oemFamily != OemProfile.UNKNOWN) {
            limitations += "Detected OEM (${oemProfile.oemFamily}) may restrict auxiliary physical lenses from third-party Camera2 clients."
        }

        val status = if (hasFullOrLevel3 && hasManualControls) {
            CompatibilityStatus.COMPATIBLE
        } else {
            CompatibilityStatus.LIMITED
        }

        val explanation = if (status == CompatibilityStatus.COMPATIBLE) {
            "Device exposes FULL/LEVEL_3 Camera2 hardware with manual sensor support for a companion camera experience."
        } else {
            "Basic Camera2 capture is available, but hardware level or manual sensor controls are limited."
        }

        return CompatibilityReport(
            featureId = "camera_restoration",
            featureName = "Camera Restoration",
            iconKey = FeatureIconKey.CAMERA,
            status = status,
            shortExplanation = explanation,
            detectedItems = detectedItems,
            supportingEvidence = supportingEvidence,
            missingRequirements = missingRequirements,
            limitations = limitations,
            suggestedNextAction = if (status == CompatibilityStatus.COMPATIBLE) {
                "Ready for future Camera2 companion module integration (CameraX compatibility to be verified separately when bundled)."
            } else {
                "Companion camera features will fall back to auto/basic Camera2 controls without full manual presets."
            },
        )
    }

    fun evaluateLauncherRestoration(
        hardwareProfile: HardwareProfile,
        platform: AndroidPlatformCapabilities,
    ): CompatibilityReport {
        val detectedItems = listOf(
            "Home Screen Feature: ${hardwareProfile.hasHomeScreenSupport.label}",
            "App Widgets Feature: ${hardwareProfile.hasAppWidgetsSupport.label}",
            "LauncherApps Service: ${platform.launcherAppsServiceAvailable.label}",
            "RoleManager Home Role: ${platform.homeRoleAvailable.label}",
        )

        val supportingEvidence = mutableListOf<String>()
        val missingRequirements = mutableListOf<String>()
        val limitations = mutableListOf(
            "System navigation gestures and QuickStep Recents integration remain restricted to the OEM system launcher.",
            "Android 11+ package visibility rules require explicit query declarations to list launchable apps.",
        )

        if (hardwareProfile.hasHomeScreenSupport == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "Device declares FEATURE_HOME_SCREEN support."
        } else if (hardwareProfile.hasHomeScreenSupport == CapabilityAvailability.UNSUPPORTED) {
            missingRequirements += "Device does not declare FEATURE_HOME_SCREEN."
        }

        if (platform.launcherAppsServiceAvailable == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "LauncherApps public service is available for enumerating user-visible activities."
        } else {
            missingRequirements += "LauncherApps service is ${platform.launcherAppsServiceAvailable.label.lowercase()}."
        }

        if (platform.homeRoleAvailable == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "RoleManager supports user-selectable ROLE_HOME default launcher switching."
        } else {
            missingRequirements += "RoleManager ROLE_HOME is ${platform.homeRoleAvailable.label.lowercase()}."
        }

        if (hardwareProfile.hasAppWidgetsSupport == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "AppWidgetHost support is declared by the system."
        } else {
            limitations += "App widgets feature is ${hardwareProfile.hasAppWidgetsSupport.label.lowercase()}."
        }

        val status = when {
            platform.launcherAppsServiceAvailable != CapabilityAvailability.SUPPORTED &&
                hardwareProfile.hasHomeScreenSupport != CapabilityAvailability.SUPPORTED -> CompatibilityStatus.UNSUPPORTED
            platform.launcherAppsServiceAvailable != CapabilityAvailability.SUPPORTED -> CompatibilityStatus.LIMITED
            platform.homeRoleAvailable != CapabilityAvailability.SUPPORTED -> CompatibilityStatus.LIMITED
            else -> CompatibilityStatus.EXPERIMENTAL
        }

        val explanation = when (status) {
            CompatibilityStatus.UNSUPPORTED ->
                "Launcher APIs and Home screen role support are unavailable on this device."
            CompatibilityStatus.LIMITED ->
                "App-level launcher APIs are partially available, but Home role management or LauncherApps access is restricted."
            else ->
                "User-selectable Home role and LauncherApps APIs are available, while OEM gesture/recents integration remains experimental."
        }

        return CompatibilityReport(
            featureId = "launcher_restoration",
            featureName = "Launcher Restoration",
            iconKey = FeatureIconKey.LAUNCHER,
            status = status,
            shortExplanation = explanation,
            detectedItems = detectedItems,
            supportingEvidence = supportingEvidence,
            missingRequirements = missingRequirements,
            limitations = limitations,
            suggestedNextAction = when (status) {
                CompatibilityStatus.EXPERIMENTAL ->
                    "Eligible for experimental user-selected Home launcher role testing in future stages."
                CompatibilityStatus.LIMITED ->
                    "Use standard HOME intent fallback instead of RoleManager where role APIs are unavailable."
                else ->
                    "Launcher Restoration cannot operate on devices without Home screen and LauncherApps support."
            },
        )
    }

    fun evaluateGalleryRestoration(
        platform: AndroidPlatformCapabilities,
    ): CompatibilityReport {
        val detectedItems = listOf(
            "MediaStore Provider: ${platform.mediaStoreAvailable.label}",
            "Android Photo Picker: ${platform.photoPickerAvailable.label}",
            "Full Media Library Permission: ${platform.fullMediaLibraryPermissionGranted.label}",
        )

        val supportingEvidence = mutableListOf<String>()
        val missingRequirements = mutableListOf<String>()
        val limitations = mutableListOf(
            "OEM system gallery apps cannot be modified or replaced without root.",
        )

        if (platform.mediaStoreAvailable == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "MediaStore authority is accessible for public media indexing."
        } else {
            missingRequirements += "MediaStore content provider is ${platform.mediaStoreAvailable.label.lowercase()}."
        }

        if (platform.photoPickerAvailable == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "System Photo Picker (ACTION_PICK_IMAGES) is available for zero-permission scoped media selection."
        } else {
            missingRequirements += "Android Photo Picker is ${platform.photoPickerAvailable.label.lowercase()}."
        }

        if (platform.fullMediaLibraryPermissionGranted == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "Full read-media storage permission is granted for folder-level MediaStore browsing."
        } else {
            limitations += "Full library folder browsing requires explicit user-granted READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE permission (not requested in Stage 2); only scoped Photo Picker access is active without permission."
        }

        val status = when {
            platform.mediaStoreAvailable != CapabilityAvailability.SUPPORTED &&
                platform.photoPickerAvailable != CapabilityAvailability.SUPPORTED -> CompatibilityStatus.UNSUPPORTED
            platform.mediaStoreAvailable == CapabilityAvailability.SUPPORTED &&
                platform.photoPickerAvailable == CapabilityAvailability.SUPPORTED -> CompatibilityStatus.COMPATIBLE
            else -> CompatibilityStatus.LIMITED
        }

        val explanation = when (status) {
            CompatibilityStatus.UNSUPPORTED ->
                "Neither MediaStore nor Android Photo Picker could be verified on this device."
            CompatibilityStatus.COMPATIBLE ->
                "MediaStore and Android Photo Picker are available for non-destructive local gallery experiences."
            CompatibilityStatus.LIMITED ->
                "Partial media access is available, but either Photo Picker or MediaStore provider is unavailable."
            CompatibilityStatus.EXPERIMENTAL -> ""
        }

        return CompatibilityReport(
            featureId = "gallery_restoration",
            featureName = "Gallery Restoration",
            iconKey = FeatureIconKey.GALLERY,
            status = status,
            shortExplanation = explanation,
            detectedItems = detectedItems,
            supportingEvidence = supportingEvidence,
            missingRequirements = missingRequirements,
            limitations = limitations,
            suggestedNextAction = if (status == CompatibilityStatus.COMPATIBLE) {
                "Future stages can offer zero-permission Photo Picker mode and opt-in folder browsing via MediaStore."
            } else {
                "Verify media provider availability before enabling gallery browsing modules."
            },
        )
    }

    fun evaluateBatteryExperience(
        deviceProfile: DeviceProfile,
        platform: AndroidPlatformCapabilities,
    ): CompatibilityReport {
        val levelLabel = platform.batteryLevelPercent?.let { "$it%" } ?: "Unavailable"
        val detectedItems = listOf(
            "BatteryManager Service: ${platform.batteryManagerAvailable.label}",
            "Battery Broadcast Telemetry: ${platform.batteryTelemetryReadable.label}",
            "Live Charge Level: $levelLabel",
            "Target SDK Context: ${deviceProfile.formattedApiLevel}",
        )

        val supportingEvidence = mutableListOf<String>()
        val missingRequirements = mutableListOf<String>()
        val limitations = mutableListOf(
            "System-wide per-app historical BatteryStats and OEM thermal/power tables are restricted to privileged system apps.",
        )

        if (platform.batteryManagerAvailable == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "BatteryManager public service is available."
        } else {
            missingRequirements += "BatteryManager service is ${platform.batteryManagerAvailable.label.lowercase()}."
        }

        if (platform.batteryTelemetryReadable == CapabilityAvailability.SUPPORTED) {
            supportingEvidence += "Public ACTION_BATTERY_CHANGED sticky telemetry is readable ($levelLabel)."
        } else {
            missingRequirements += "Public battery broadcast telemetry could not be read."
        }

        val hasAnyBatteryTelemetry = platform.batteryManagerAvailable == CapabilityAvailability.SUPPORTED ||
            platform.batteryTelemetryReadable == CapabilityAvailability.SUPPORTED

        val status = if (hasAnyBatteryTelemetry) {
            // Non-root apps can read live BatteryManager state, but restricted BatteryStats makes it inherently LIMITED.
            CompatibilityStatus.LIMITED
        } else {
            CompatibilityStatus.UNSUPPORTED
        }

        val explanation = if (status == CompatibilityStatus.LIMITED) {
            "Live BatteryManager telemetry is readable, while privileged per-app system battery statistics remain restricted."
        } else {
            "BatteryManager service and battery telemetry broadcasts are unavailable on this device."
        }

        return CompatibilityReport(
            featureId = "battery_experience",
            featureName = "Battery Experience",
            iconKey = FeatureIconKey.BATTERY,
            status = status,
            shortExplanation = explanation,
            detectedItems = detectedItems,
            supportingEvidence = supportingEvidence,
            missingRequirements = missingRequirements,
            limitations = limitations,
            suggestedNextAction = if (status == CompatibilityStatus.LIMITED) {
                "Future Battery Experience modules will focus on live charge/discharge tracking via public BatteryManager APIs."
            } else {
                "Device does not expose public battery telemetry required for battery insights."
            },
        )
    }
}
