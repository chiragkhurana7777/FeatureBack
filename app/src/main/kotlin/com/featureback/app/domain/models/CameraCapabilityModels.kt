package com.featureback.app.domain.models

enum class CameraLensFacing(val label: String) {
    BACK("Back"),
    FRONT("Front"),
    EXTERNAL("External"),
    UNKNOWN("Unknown"),
}

enum class CameraHardwareLevel(val label: String) {
    LEGACY("Legacy"),
    LIMITED("Limited"),
    FULL("Full"),
    LEVEL_3("Level 3"),
    EXTERNAL("External"),
    UNKNOWN("Unknown"),
}

enum class CameraXIntegrationStatus(val label: String) {
    INTEGRATED("Integrated"),
    NOT_INTEGRATED("Not Integrated"),
}

enum class CameraScanStatus(val label: String) {
    COMPLETED("Completed"),
    LIMITED_ACCESS("Limited / Restricted"),
    UNAVAILABLE("Unavailable"),
    ERROR("Scan Error"),
    NOT_TESTED("Not Tested"),
}

data class CameraOutputSize(
    val width: Int,
    val height: Int,
) {
    val megaPixels: Double
        get() = (width.toLong() * height.toLong()) / 1_000_000.0

    val formatted: String
        get() = "${width}x${height}"
}

data class CameraCapabilityDetail(
    val cameraId: String,
    val lensFacing: CameraLensFacing,
    val hardwareLevel: CameraHardwareLevel,
    val availableCapabilities: List<String>,
    val supportedOutputFormats: List<String>,
    val maxOutputSizesByFormat: Map<String, CameraOutputSize>,
    val flashAvailability: CapabilityAvailability,
    val focalLengthsMm: List<Float>,
    val sensorOrientationDegrees: Int?,
    val rawCapture: CapabilityAvailability,
    val manualSensor: CapabilityAvailability,
    val manualPostProcessing: CapabilityAvailability,
    val backwardCompatible: CapabilityAvailability,
    val restrictedKeys: List<String> = emptyList(),
)

data class CameraScanResult(
    val status: CameraScanStatus,
    val cameras: List<CameraCapabilityDetail>,
    val cameraXIntegrationStatus: CameraXIntegrationStatus,
    val permissionRequired: Boolean = false,
    val diagnosticMessage: String? = null,
) {
    val totalCameras: Int get() = cameras.size
    val backCameraCount: Int get() = cameras.count { it.lensFacing == CameraLensFacing.BACK }
    val frontCameraCount: Int get() = cameras.count { it.lensFacing == CameraLensFacing.FRONT }
    val externalCameraCount: Int get() = cameras.count { it.lensFacing == CameraLensFacing.EXTERNAL }
    val anyRawSupported: Boolean get() = cameras.any { it.rawCapture == CapabilityAvailability.SUPPORTED }
    val anyManualSensorSupported: Boolean get() = cameras.any { it.manualSensor == CapabilityAvailability.SUPPORTED }
    val anyManualPostProcessingSupported: Boolean get() = cameras.any { it.manualPostProcessing == CapabilityAvailability.SUPPORTED }
    val anyFlashSupported: Boolean get() = cameras.any { it.flashAvailability == CapabilityAvailability.SUPPORTED }
}
