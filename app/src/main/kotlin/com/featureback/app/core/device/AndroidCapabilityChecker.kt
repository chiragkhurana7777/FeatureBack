package com.featureback.app.core.device

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Build
import android.os.ext.SdkExtensions
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.featureback.app.domain.models.AndroidPlatformCapabilities
import com.featureback.app.domain.models.CapabilityAvailability

/**
 * Abstraction over public Android platform service & API availability checks.
 */
interface PlatformCapabilitySource {
    val sdkInt: Int
    fun isCamera2ServiceAvailable(): CapabilityAvailability
    fun isLauncherAppsServiceAvailable(): CapabilityAvailability
    fun isHomeRoleAvailable(): CapabilityAvailability
    fun isMediaStoreAvailable(): CapabilityAvailability
    fun isPhotoPickerAvailable(): CapabilityAvailability
    fun isFullMediaPermissionGranted(): CapabilityAvailability
    fun isBatteryManagerAvailable(): CapabilityAvailability
    fun readBatteryLevelPercent(): Int?
    fun isBatteryTelemetryReadable(): CapabilityAvailability
}

class AndroidPlatformCapabilitySource(
    context: Context,
) : PlatformCapabilitySource {
    private val appContext = context.applicationContext

    override val sdkInt: Int
        get() = Build.VERSION.SDK_INT

    override fun isCamera2ServiceAvailable(): CapabilityAvailability {
        return try {
            val manager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            if (manager != null) CapabilityAvailability.SUPPORTED else CapabilityAvailability.UNAVAILABLE
        } catch (_: SecurityException) {
            CapabilityAvailability.ACCESS_DENIED
        } catch (_: Throwable) {
            CapabilityAvailability.UNAVAILABLE
        }
    }

    override fun isLauncherAppsServiceAvailable(): CapabilityAvailability {
        return try {
            val service = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            if (service != null) CapabilityAvailability.SUPPORTED else CapabilityAvailability.UNAVAILABLE
        } catch (_: SecurityException) {
            CapabilityAvailability.ACCESS_DENIED
        } catch (_: Throwable) {
            CapabilityAvailability.UNAVAILABLE
        }
    }

    override fun isHomeRoleAvailable(): CapabilityAvailability {
        if (sdkInt < Build.VERSION_CODES.Q) {
            return CapabilityAvailability.UNSUPPORTED
        }
        return try {
            val roleManager = appContext.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                ?: return CapabilityAvailability.UNAVAILABLE
            if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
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

    override fun isMediaStoreAvailable(): CapabilityAvailability {
        return try {
            val provider = appContext.contentResolver.acquireContentProviderClient(MediaStore.AUTHORITY)
            if (provider != null) {
                provider.close()
                CapabilityAvailability.SUPPORTED
            } else {
                CapabilityAvailability.UNAVAILABLE
            }
        } catch (_: SecurityException) {
            CapabilityAvailability.ACCESS_DENIED
        } catch (_: Throwable) {
            CapabilityAvailability.UNAVAILABLE
        }
    }

    override fun isPhotoPickerAvailable(): CapabilityAvailability {
        return try {
            val hasNativeApi = sdkInt >= Build.VERSION_CODES.TIRAMISU ||
                (sdkInt >= Build.VERSION_CODES.R &&
                    SdkExtensions.getExtensionVersion(Build.VERSION_CODES.R) >= 2)
            if (!hasNativeApi) {
                return CapabilityAvailability.UNSUPPORTED
            }
            val pickIntent = Intent(ACTION_PICK_IMAGES)
            val resolved = appContext.packageManager.resolveActivity(
                pickIntent,
                PackageManager.MATCH_DEFAULT_ONLY,
            )
            if (resolved != null) {
                CapabilityAvailability.SUPPORTED
            } else {
                CapabilityAvailability.UNAVAILABLE
            }
        } catch (_: SecurityException) {
            CapabilityAvailability.ACCESS_DENIED
        } catch (_: Throwable) {
            CapabilityAvailability.UNAVAILABLE
        }
    }

    override fun isFullMediaPermissionGranted(): CapabilityAvailability {
        val permission = if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return if (ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED) {
            CapabilityAvailability.SUPPORTED
        } else {
            // Stage 2 does not request media storage permissions on startup.
            CapabilityAvailability.UNSUPPORTED
        }
    }

    override fun isBatteryManagerAvailable(): CapabilityAvailability {
        return try {
            val manager = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            if (manager != null) CapabilityAvailability.SUPPORTED else CapabilityAvailability.UNAVAILABLE
        } catch (_: SecurityException) {
            CapabilityAvailability.ACCESS_DENIED
        } catch (_: Throwable) {
            CapabilityAvailability.UNAVAILABLE
        }
    }

    override fun readBatteryLevelPercent(): Int? {
        return try {
            val manager = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val propertyPct = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (propertyPct != null && propertyPct in 0..100) {
                return propertyPct
            }
            val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else null
        } catch (_: Throwable) {
            null
        }
    }

    override fun isBatteryTelemetryReadable(): CapabilityAvailability {
        return try {
            val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null || readBatteryLevelPercent() != null) {
                CapabilityAvailability.SUPPORTED
            } else {
                CapabilityAvailability.UNAVAILABLE
            }
        } catch (_: SecurityException) {
            CapabilityAvailability.ACCESS_DENIED
        } catch (_: Throwable) {
            CapabilityAvailability.UNAVAILABLE
        }
    }

    private companion object {
        const val ACTION_PICK_IMAGES = "android.provider.action.PICK_IMAGES"
    }
}

/**
 * Inspects public Android platform APIs and services without assuming API presence equals
 * full module compatibility.
 */
class AndroidCapabilityChecker(
    private val source: PlatformCapabilitySource,
    private val minSupportedSdk: Int = Build.VERSION_CODES.O,
) {
    fun check(): AndroidPlatformCapabilities {
        val sdkInt = source.sdkInt
        val meetsMinSdk = sdkInt >= minSupportedSdk
        val packageVisibilityRestricted = sdkInt >= Build.VERSION_CODES.R

        val camera2 = source.isCamera2ServiceAvailable()
        val launcherApps = source.isLauncherAppsServiceAvailable()
        val homeRole = source.isHomeRoleAvailable()
        val mediaStore = source.isMediaStoreAvailable()
        val photoPicker = source.isPhotoPickerAvailable()
        val fullMediaPerm = source.isFullMediaPermissionGranted()
        val batteryManager = source.isBatteryManagerAvailable()
        val batteryLevel = source.readBatteryLevelPercent()
        val batteryTelemetry = source.isBatteryTelemetryReadable()

        val notes = buildList {
            if (packageVisibilityRestricted) {
                add("Android 11+ package visibility rules apply; cross-app package queries require explicit declarations.")
            }
            if (fullMediaPerm != CapabilityAvailability.SUPPORTED) {
                add("Broad media storage permission is not requested in Stage 2; Photo Picker provides scoped access without storage permissions.")
            }
            add("System-wide per-app BatteryStats remains restricted to privileged/system apps on non-root Android.")
        }

        return AndroidPlatformCapabilities(
            sdkInt = sdkInt,
            meetsMinimumSdk = meetsMinSdk,
            camera2ServiceAvailable = camera2,
            packageVisibilityRestricted = packageVisibilityRestricted,
            launcherAppsServiceAvailable = launcherApps,
            homeRoleAvailable = homeRole,
            mediaStoreAvailable = mediaStore,
            photoPickerAvailable = photoPicker,
            fullMediaLibraryPermissionGranted = fullMediaPerm,
            batteryManagerAvailable = batteryManager,
            batteryLevelPercent = batteryLevel,
            batteryTelemetryReadable = batteryTelemetry,
            notes = notes,
        )
    }
}
