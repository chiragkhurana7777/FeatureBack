package com.featureback.app.core.camera

import android.graphics.ImageFormat
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraMetadata
import com.featureback.app.domain.models.CameraHardwareLevel
import com.featureback.app.domain.models.CameraLensFacing
import com.featureback.app.domain.models.CameraOutputSize
import com.featureback.app.domain.models.CameraScanStatus
import com.featureback.app.domain.models.CameraXIntegrationStatus
import com.featureback.app.domain.models.CapabilityAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCapabilityScannerTest {

    @Test
    fun scan_parsesMultiCameraCapabilitiesAndMaxSizesWithoutHardware() {
        val scanner = CameraCapabilityScanner(
            cameraSource = object : CameraHardwareSource {
                override fun getCameraIds() = listOf("0", "1")

                override fun getCameraCharacteristics(cameraId: String): RawCameraCharacteristics {
                    return if (cameraId == "0") {
                        RawCameraCharacteristics(
                            cameraId = "0",
                            lensFacing = CameraMetadata.LENS_FACING_BACK,
                            hardwareLevel = CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_3,
                            capabilities = intArrayOf(
                                CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE,
                                CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR,
                                CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING,
                                CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW,
                            ),
                            outputFormats = intArrayOf(ImageFormat.JPEG, ImageFormat.RAW_SENSOR),
                            maxOutputSizesByFormat = mapOf(
                                ImageFormat.JPEG to CameraOutputSize(4096, 3072),
                                ImageFormat.RAW_SENSOR to CameraOutputSize(4096, 3072),
                            ),
                            flashAvailable = true,
                            focalLengthsMm = floatArrayOf(5.59f),
                            sensorOrientationDegrees = 90,
                        )
                    } else {
                        RawCameraCharacteristics(
                            cameraId = "1",
                            lensFacing = CameraMetadata.LENS_FACING_FRONT,
                            hardwareLevel = CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED,
                            capabilities = intArrayOf(
                                CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE,
                            ),
                            outputFormats = intArrayOf(ImageFormat.JPEG),
                            maxOutputSizesByFormat = mapOf(
                                ImageFormat.JPEG to CameraOutputSize(3264, 2448),
                            ),
                            flashAvailable = false,
                            focalLengthsMm = floatArrayOf(3.1f),
                            sensorOrientationDegrees = 270,
                        )
                    }
                }
            },
            cameraXChecker = { CameraXIntegrationStatus.NOT_INTEGRATED },
        )

        val result = scanner.scan()

        assertEquals(CameraScanStatus.COMPLETED, result.status)
        assertEquals(CameraXIntegrationStatus.NOT_INTEGRATED, result.cameraXIntegrationStatus)
        assertEquals(2, result.totalCameras)
        assertEquals(1, result.backCameraCount)
        assertEquals(1, result.frontCameraCount)
        assertTrue(result.anyRawSupported)
        assertTrue(result.anyManualSensorSupported)
        assertTrue(result.anyManualPostProcessingSupported)
        assertTrue(result.anyFlashSupported)

        val back = result.cameras[0]
        assertEquals(CameraLensFacing.BACK, back.lensFacing)
        assertEquals(CameraHardwareLevel.LEVEL_3, back.hardwareLevel)
        assertEquals("4096x3072", back.maxOutputSizesByFormat["JPEG"]?.formatted)

        val front = result.cameras[1]
        assertEquals(CapabilityAvailability.UNSUPPORTED, front.rawCapture)
        assertEquals(CapabilityAvailability.UNSUPPORTED, front.flashAvailability)
    }

    @Test
    fun scan_handlesSecurityExceptionWithLimitedAccessResult() {
        val scanner = CameraCapabilityScanner(
            cameraSource = object : CameraHardwareSource {
                override fun getCameraIds(): List<String> {
                    throw SecurityException("Camera policy restricted")
                }

                override fun getCameraCharacteristics(cameraId: String): RawCameraCharacteristics {
                    error("Unreachable")
                }
            },
            cameraXChecker = { CameraXIntegrationStatus.NOT_INTEGRATED },
        )

        val result = scanner.scan()

        assertEquals(CameraScanStatus.LIMITED_ACCESS, result.status)
        assertTrue(result.permissionRequired)
        assertTrue(result.cameras.isEmpty())
        assertTrue(result.diagnosticMessage?.contains("SecurityException") == false || result.diagnosticMessage != null)
    }

    @Test
    fun scan_handlesPartialSecurityExceptionPerCameraGracefully() {
        val scanner = CameraCapabilityScanner(
            cameraSource = object : CameraHardwareSource {
                override fun getCameraIds() = listOf("0", "2")

                override fun getCameraCharacteristics(cameraId: String): RawCameraCharacteristics {
                    if (cameraId == "2") throw SecurityException("Auxiliary sensor restricted")
                    return RawCameraCharacteristics(
                        cameraId = "0",
                        lensFacing = CameraMetadata.LENS_FACING_BACK,
                        hardwareLevel = CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_FULL,
                        capabilities = null,
                        outputFormats = null,
                        maxOutputSizesByFormat = emptyMap(),
                        flashAvailable = null,
                        focalLengthsMm = null,
                        sensorOrientationDegrees = null,
                    )
                }
            },
            cameraXChecker = { CameraXIntegrationStatus.NOT_INTEGRATED },
        )

        val result = scanner.scan()

        assertEquals(CameraScanStatus.LIMITED_ACCESS, result.status)
        assertEquals(1, result.totalCameras)
        assertEquals(CapabilityAvailability.UNAVAILABLE, result.cameras[0].flashAvailability)
        assertEquals(CapabilityAvailability.UNAVAILABLE, result.cameras[0].rawCapture)
    }

    @Test
    fun scan_handlesCameraAccessExceptionWithoutCrashing() {
        val scanner = CameraCapabilityScanner(
            cameraSource = object : CameraHardwareSource {
                override fun getCameraIds(): List<String> {
                    throw CameraAccessFailureException(
                        reasonCode = CameraAccessException.CAMERA_DISABLED,
                        message = "Disabled by policy",
                    )
                }

                override fun getCameraCharacteristics(cameraId: String): RawCameraCharacteristics {
                    error("Unreachable")
                }
            },
            cameraXChecker = { CameraXIntegrationStatus.NOT_INTEGRATED },
        )

        val result = scanner.scan()

        assertEquals(CameraScanStatus.ERROR, result.status)
        assertFalse(result.permissionRequired)
        assertTrue(result.cameras.isEmpty())
    }
}
