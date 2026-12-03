package com.featureback.app.core.camera

import android.content.Context
import android.graphics.ImageFormat
import android.graphics.PixelFormat
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.os.Build
import com.featureback.app.domain.models.CameraCapabilityDetail
import com.featureback.app.domain.models.CameraHardwareLevel
import com.featureback.app.domain.models.CameraLensFacing
import com.featureback.app.domain.models.CameraOutputSize
import com.featureback.app.domain.models.CameraScanResult
import com.featureback.app.domain.models.CameraScanStatus
import com.featureback.app.domain.models.CameraXIntegrationStatus
import com.featureback.app.domain.models.CapabilityAvailability

/**
 * Raw Camera2 characteristics payload extracted per camera ID for unit-testable mapping.
 */
data class RawCameraCharacteristics(
    val cameraId: String,
    val lensFacing: Int?,
    val hardwareLevel: Int?,
    val capabilities: IntArray?,
    val outputFormats: IntArray?,
    val maxOutputSizesByFormat: Map<Int, CameraOutputSize>,
    val flashAvailable: Boolean?,
    val focalLengthsMm: FloatArray?,
    val sensorOrientationDegrees: Int?,
    val keysNeedingPermission: Set<String> = emptySet(),
)

/**
 * Platform-independent exception wrapping [CameraAccessException] so unit tests do not
 * invoke unmocked Android framework stub methods.
 */
class CameraAccessFailureException(
    val reasonCode: Int,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Abstraction over Android [CameraManager] enumeration so [CameraCapabilityScanner]
 * can be unit-tested without real camera hardware.
 */
interface CameraHardwareSource {
    fun getCameraIds(): List<String>
    fun getCameraCharacteristics(cameraId: String): RawCameraCharacteristics
}

/**
 * Checks whether CameraX runtime artifacts are actually integrated in this build
 * instead of inferring CameraX support from Android version or Camera2 presence.
 */
fun interface CameraXIntegrationChecker {
    fun checkIntegration(): CameraXIntegrationStatus
}

object ClasspathCameraXIntegrationChecker : CameraXIntegrationChecker {
    override fun checkIntegration(): CameraXIntegrationStatus {
        val hasCore = runCatching {
            Class.forName("androidx.camera.core.CameraXConfig")
        }.isSuccess
        val hasLifecycle = runCatching {
            Class.forName("androidx.camera.lifecycle.ProcessCameraProvider")
        }.isSuccess
        return if (hasCore && hasLifecycle) {
            CameraXIntegrationStatus.INTEGRATED
        } else {
            CameraXIntegrationStatus.NOT_INTEGRATED
        }
    }
}

/**
 * Read-only [CameraHardwareSource] backed by public [CameraManager] and [CameraCharacteristics].
 *
 * Never calls [CameraManager.openCamera] and never captures images.
 * Note: Android [CameraManager.getCameraIdList] and [CameraManager.getCameraCharacteristics]
 * do not require the CAMERA runtime permission on API 26+, though restricted keys on API 29+
 * (via [CameraCharacteristics.getKeysNeedingPermission]) or OEM device policies may still restrict access.
 */
class AndroidCameraHardwareSource(
    context: Context,
) : CameraHardwareSource {
    private val cameraManager = context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    override fun getCameraIds(): List<String> {
        val manager = cameraManager ?: throw IllegalStateException("CameraManager service unavailable.")
        return try {
            manager.cameraIdList.toList()
        } catch (e: CameraAccessException) {
            throw CameraAccessFailureException(e.reason, e.message, e)
        }
    }

    override fun getCameraCharacteristics(cameraId: String): RawCameraCharacteristics {
        val manager = cameraManager ?: throw IllegalStateException("CameraManager service unavailable.")
        val chars = try {
            manager.getCameraCharacteristics(cameraId)
        } catch (e: CameraAccessException) {
            throw CameraAccessFailureException(e.reason, e.message, e)
        }
        val streamConfig = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val formats = streamConfig?.outputFormats

        val maxSizes = buildMap {
            formats?.forEach { format ->
                val sizes = runCatching { streamConfig.getOutputSizes(format) }.getOrNull()
                val largest = sizes?.maxByOrNull { it.width.toLong() * it.height.toLong() }
                if (largest != null) {
                    put(format, CameraOutputSize(largest.width, largest.height))
                }
            }
        }

        val permissionKeys = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { chars.keysNeedingPermission.map { it.name }.toSet() }.getOrDefault(emptySet())
        } else {
            emptySet()
        }

        return RawCameraCharacteristics(
            cameraId = cameraId,
            lensFacing = chars.get(CameraCharacteristics.LENS_FACING),
            hardwareLevel = chars.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL),
            capabilities = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES),
            outputFormats = formats,
            maxOutputSizesByFormat = maxSizes,
            flashAvailable = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE),
            focalLengthsMm = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS),
            sensorOrientationDegrees = chars.get(CameraCharacteristics.SENSOR_ORIENTATION),
            keysNeedingPermission = permissionKeys,
        )
    }
}

/**
 * Enumerates available cameras and extracts Camera2 capabilities safely.
 */
class CameraCapabilityScanner(
    private val cameraSource: CameraHardwareSource,
    private val cameraXChecker: CameraXIntegrationChecker = ClasspathCameraXIntegrationChecker,
) {
    fun scan(): CameraScanResult {
        val cameraXStatus = cameraXChecker.checkIntegration()

        val cameraIds = try {
            cameraSource.getCameraIds()
        } catch (securityException: SecurityException) {
            return CameraScanResult(
                status = CameraScanStatus.LIMITED_ACCESS,
                cameras = emptyList(),
                cameraXIntegrationStatus = cameraXStatus,
                permissionRequired = true,
                diagnosticMessage = "Camera enumeration was restricted by system policy or permission (${securityException.message ?: "SecurityException"}).",
            )
        } catch (accessFailure: CameraAccessFailureException) {
            return CameraScanResult(
                status = CameraScanStatus.ERROR,
                cameras = emptyList(),
                cameraXIntegrationStatus = cameraXStatus,
                diagnosticMessage = "Camera2 service could not be accessed (reason=${accessFailure.reasonCode}).",
            )
        } catch (accessException: CameraAccessException) {
            val reason = runCatching { accessException.reason }.getOrNull()
            return CameraScanResult(
                status = CameraScanStatus.ERROR,
                cameras = emptyList(),
                cameraXIntegrationStatus = cameraXStatus,
                diagnosticMessage = "Camera2 service could not be accessed (reason=${reason ?: "unknown"}).",
            )
        } catch (illegalState: IllegalStateException) {
            return CameraScanResult(
                status = CameraScanStatus.UNAVAILABLE,
                cameras = emptyList(),
                cameraXIntegrationStatus = cameraXStatus,
                diagnosticMessage = illegalState.message ?: "CameraManager service is unavailable.",
            )
        } catch (throwable: Throwable) {
            return CameraScanResult(
                status = CameraScanStatus.ERROR,
                cameras = emptyList(),
                cameraXIntegrationStatus = cameraXStatus,
                diagnosticMessage = throwable.message ?: "Unexpected camera enumeration failure.",
            )
        }

        if (cameraIds.isEmpty()) {
            return CameraScanResult(
                status = CameraScanStatus.COMPLETED,
                cameras = emptyList(),
                cameraXIntegrationStatus = cameraXStatus,
                diagnosticMessage = "CameraManager reported 0 available camera IDs on this device.",
            )
        }

        val inspectedCameras = mutableListOf<CameraCapabilityDetail>()
        val perCameraErrors = mutableListOf<String>()
        var anyRestricted = false

        for (cameraId in cameraIds) {
            try {
                val raw = cameraSource.getCameraCharacteristics(cameraId)
                inspectedCameras += mapCharacteristics(raw)
            } catch (_: SecurityException) {
                anyRestricted = true
                perCameraErrors += "Camera $cameraId characteristics restricted by SecurityException."
            } catch (e: CameraAccessFailureException) {
                perCameraErrors += "Camera $cameraId characteristics unavailable (reason=${e.reasonCode})."
            } catch (e: CameraAccessException) {
                val reason = runCatching { e.reason }.getOrNull()
                perCameraErrors += "Camera $cameraId characteristics unavailable (reason=${reason ?: "unknown"})."
            } catch (e: IllegalArgumentException) {
                perCameraErrors += "Camera $cameraId reported invalid characteristics (${e.message})."
            } catch (t: Throwable) {
                perCameraErrors += "Camera $cameraId inspection failed (${t.message ?: t.javaClass.simpleName})."
            }
        }

        val finalStatus = when {
            anyRestricted && inspectedCameras.isEmpty() -> CameraScanStatus.LIMITED_ACCESS
            perCameraErrors.isNotEmpty() && inspectedCameras.isEmpty() -> CameraScanStatus.ERROR
            anyRestricted -> CameraScanStatus.LIMITED_ACCESS
            else -> CameraScanStatus.COMPLETED
        }

        return CameraScanResult(
            status = finalStatus,
            cameras = inspectedCameras,
            cameraXIntegrationStatus = cameraXStatus,
            permissionRequired = anyRestricted,
            diagnosticMessage = perCameraErrors.takeIf { it.isNotEmpty() }?.joinToString(" "),
        )
    }

    private fun mapCharacteristics(raw: RawCameraCharacteristics): CameraCapabilityDetail {
        val capabilitySet = raw.capabilities?.toSet()
        val capabilityNames = raw.capabilities
            ?.map(::mapCapabilityName)
            ?.distinct()
            .orEmpty()

        val outputFormatNames = raw.outputFormats
            ?.map(::mapImageFormatName)
            ?.distinct()
            .orEmpty()

        val maxSizesByName = raw.maxOutputSizesByFormat
            .mapKeys { (format, _) -> mapImageFormatName(format) }

        fun hasCapability(constant: Int): CapabilityAvailability = when {
            capabilitySet == null -> CapabilityAvailability.UNAVAILABLE
            constant in capabilitySet -> CapabilityAvailability.SUPPORTED
            else -> CapabilityAvailability.UNSUPPORTED
        }

        val flashState = when (raw.flashAvailable) {
            true -> CapabilityAvailability.SUPPORTED
            false -> CapabilityAvailability.UNSUPPORTED
            null -> CapabilityAvailability.UNAVAILABLE
        }

        return CameraCapabilityDetail(
            cameraId = raw.cameraId,
            lensFacing = mapLensFacing(raw.lensFacing),
            hardwareLevel = mapHardwareLevel(raw.hardwareLevel),
            availableCapabilities = capabilityNames,
            supportedOutputFormats = outputFormatNames,
            maxOutputSizesByFormat = maxSizesByName,
            flashAvailability = flashState,
            focalLengthsMm = raw.focalLengthsMm?.toList()?.distinct().orEmpty(),
            sensorOrientationDegrees = raw.sensorOrientationDegrees,
            rawCapture = hasCapability(CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW),
            manualSensor = hasCapability(CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR),
            manualPostProcessing = hasCapability(CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING),
            backwardCompatible = hasCapability(CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE),
            restrictedKeys = raw.keysNeedingPermission.toList().sorted(),
        )
    }

    private fun mapLensFacing(facing: Int?): CameraLensFacing = when (facing) {
        CameraMetadata.LENS_FACING_BACK -> CameraLensFacing.BACK
        CameraMetadata.LENS_FACING_FRONT -> CameraLensFacing.FRONT
        CameraMetadata.LENS_FACING_EXTERNAL -> CameraLensFacing.EXTERNAL
        else -> CameraLensFacing.UNKNOWN
    }

    private fun mapHardwareLevel(level: Int?): CameraHardwareLevel = when (level) {
        CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> CameraHardwareLevel.LEGACY
        CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> CameraHardwareLevel.LIMITED
        CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> CameraHardwareLevel.FULL
        CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> CameraHardwareLevel.LEVEL_3
        CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> CameraHardwareLevel.EXTERNAL
        else -> CameraHardwareLevel.UNKNOWN
    }

    private fun mapCapabilityName(capability: Int): String = when (capability) {
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE -> "BACKWARD_COMPATIBLE"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR -> "MANUAL_SENSOR"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING -> "MANUAL_POST_PROCESSING"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW -> "RAW"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_PRIVATE_REPROCESSING -> "PRIVATE_REPROCESSING"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_READ_SENSOR_SETTINGS -> "READ_SENSOR_SETTINGS"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE -> "BURST_CAPTURE"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_YUV_REPROCESSING -> "YUV_REPROCESSING"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT -> "DEPTH_OUTPUT"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO -> "HIGH_SPEED_VIDEO"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA -> "LOGICAL_MULTI_CAMERA"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_ULTRA_HIGH_RESOLUTION_SENSOR -> "ULTRA_HIGH_RES"
        CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT -> "10BIT_HDR"
        else -> "CAP_$capability"
    }

    private fun mapImageFormatName(format: Int): String = when (format) {
        PixelFormat.RGBA_8888 -> "RGBA_8888"
        ImageFormat.JPEG -> "JPEG"
        ImageFormat.YUV_420_888 -> "YUV_420_888"
        ImageFormat.RAW_SENSOR -> "RAW_SENSOR"
        ImageFormat.RAW_PRIVATE -> "RAW_PRIVATE"
        ImageFormat.RAW10 -> "RAW10"
        ImageFormat.RAW12 -> "RAW12"
        ImageFormat.PRIVATE -> "PRIVATE"
        ImageFormat.DEPTH16 -> "DEPTH16"
        ImageFormat.DEPTH_POINT_CLOUD -> "DEPTH_POINT_CLOUD"
        ImageFormat.HEIC -> "HEIC"
        54 -> "YCBCR_P010"
        else -> "FORMAT_$format"
    }
}
