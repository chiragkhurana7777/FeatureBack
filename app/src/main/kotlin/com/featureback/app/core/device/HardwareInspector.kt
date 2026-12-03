package com.featureback.app.core.device

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.featureback.app.domain.models.CapabilityAvailability
import com.featureback.app.domain.models.HardwareFeatureStatus
import com.featureback.app.domain.models.HardwareProfile

/**
 * Abstraction over Android [PackageManager.hasSystemFeature] for deterministic testing.
 */
interface HardwareFeatureSource {
    fun hasSystemFeature(featureName: String): CapabilityAvailability
}

class AndroidHardwareFeatureSource(
    context: Context,
) : HardwareFeatureSource {
    private val packageManager = context.applicationContext.packageManager

    override fun hasSystemFeature(featureName: String): CapabilityAvailability {
        return try {
            if (packageManager.hasSystemFeature(featureName)) {
                CapabilityAvailability.SUPPORTED
            } else {
                CapabilityAvailability.UNSUPPORTED
            }
        } catch (_: SecurityException) {
            CapabilityAvailability.ACCESS_DENIED
        } catch (_: Throwable) {
            CapabilityAvailability.UNAVAILABLE
        }
    }
}

/**
 * Inspects public Android system hardware feature flags without requiring root or runtime permissions.
 */
class HardwareInspector(
    private val featureSource: HardwareFeatureSource,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) {
    fun inspect(): HardwareProfile {
        val notes = mutableListOf<String>()

        val anyCamera = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val backCamera = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA)
        val frontCamera = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)
        val externalCamera = if (sdkInt >= Build.VERSION_CODES.O_MR1) {
            featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_EXTERNAL)
        } else {
            CapabilityAvailability.UNSUPPORTED
        }
        val flash = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        val autofocus = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_AUTOFOCUS)
        val manualSensor = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_CAPABILITY_MANUAL_SENSOR)
        val manualPostProcessing =
            featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_CAPABILITY_MANUAL_POST_PROCESSING)
        val rawFeature = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_CAPABILITY_RAW)
        val fullLevelFeature = featureSource.hasSystemFeature(PackageManager.FEATURE_CAMERA_LEVEL_FULL)
        val homeScreen = featureSource.hasSystemFeature(PackageManager.FEATURE_HOME_SCREEN)
        val appWidgets = featureSource.hasSystemFeature(PackageManager.FEATURE_APP_WIDGETS)

        val featureList = listOf(
            HardwareFeatureStatus(PackageManager.FEATURE_CAMERA_ANY, "Any Camera", anyCamera),
            HardwareFeatureStatus(PackageManager.FEATURE_CAMERA, "Rear Camera", backCamera),
            HardwareFeatureStatus(PackageManager.FEATURE_CAMERA_FRONT, "Front Camera", frontCamera),
            HardwareFeatureStatus("android.hardware.camera.external", "External Camera", externalCamera),
            HardwareFeatureStatus(PackageManager.FEATURE_CAMERA_FLASH, "Camera Flash", flash),
            HardwareFeatureStatus(PackageManager.FEATURE_CAMERA_AUTOFOCUS, "Camera Autofocus", autofocus),
            HardwareFeatureStatus(PackageManager.FEATURE_CAMERA_LEVEL_FULL, "Camera2 Full Level", fullLevelFeature),
            HardwareFeatureStatus(
                PackageManager.FEATURE_CAMERA_CAPABILITY_MANUAL_SENSOR,
                "Manual Sensor Feature",
                manualSensor,
            ),
            HardwareFeatureStatus(
                PackageManager.FEATURE_CAMERA_CAPABILITY_MANUAL_POST_PROCESSING,
                "Manual Post-Processing Feature",
                manualPostProcessing,
            ),
            HardwareFeatureStatus(PackageManager.FEATURE_CAMERA_CAPABILITY_RAW, "RAW Capture Feature", rawFeature),
            HardwareFeatureStatus(PackageManager.FEATURE_HOME_SCREEN, "Home Screen Role", homeScreen),
            HardwareFeatureStatus(PackageManager.FEATURE_APP_WIDGETS, "App Widgets Host", appWidgets),
        )

        if (featureList.any { it.availability == CapabilityAvailability.UNAVAILABLE }) {
            notes += "One or more system hardware feature flags could not be read from PackageManager."
        }
        if (featureList.any { it.availability == CapabilityAvailability.ACCESS_DENIED }) {
            notes += "System policy restricted reading one or more hardware feature flags."
        }

        return HardwareProfile(
            hasAnyCamera = anyCamera,
            hasBackCamera = backCamera,
            hasFrontCamera = frontCamera,
            hasExternalCamera = externalCamera,
            hasCameraFlash = flash,
            hasCameraAutofocus = autofocus,
            hasManualSensorFeature = manualSensor,
            hasManualPostProcessingFeature = manualPostProcessing,
            hasRawCapabilityFeature = rawFeature,
            hasFullLevelFeature = fullLevelFeature,
            hasHomeScreenSupport = homeScreen,
            hasAppWidgetsSupport = appWidgets,
            inspectedFeatures = featureList,
            diagnosticNotes = notes,
        )
    }
}
