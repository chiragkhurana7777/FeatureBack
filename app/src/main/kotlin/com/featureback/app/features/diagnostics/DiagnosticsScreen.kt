package com.featureback.app.features.diagnostics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.featureback.app.data.repository.DiagnosticsRepositoryImpl
import com.featureback.app.domain.models.CameraCapabilityDetail
import com.featureback.app.domain.models.CameraScanResult
import com.featureback.app.domain.models.CapabilityAvailability
import com.featureback.app.domain.models.CompatibilityReport
import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.features.compatibility.CompatibilityDetailSheetContent
import com.featureback.app.presentation.components.CompatibilityBadge
import com.featureback.app.presentation.components.FeatureBackTopHeader
import com.featureback.app.presentation.components.toImageVector

/**
 * Stage 2 Device Diagnostics & Compatibility screen.
 */
@Composable
fun DiagnosticsScreen(
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiagnosticsViewModel? = null,
) {
    val context = LocalContext.current
    val resolvedViewModel = viewModel ?: viewModel {
        DiagnosticsViewModel(DiagnosticsRepositoryImpl.getInstance(context))
    }
    val uiState by resolvedViewModel.uiState.collectAsStateWithLifecycle()

    DiagnosticsContent(
        uiState = uiState,
        onScanDeviceClick = { resolvedViewModel.runScan(forceRefresh = true) },
        onSelectReport = resolvedViewModel::selectReport,
        onDismissReport = resolvedViewModel::clearSelectedReport,
        onNavigateToSettings = onNavigateToSettings,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiagnosticsContent(
    uiState: DiagnosticsUiState,
    onScanDeviceClick: () -> Unit,
    onSelectReport: (CompatibilityReport) -> Unit,
    onDismissReport: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = uiState.snapshot

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                FeatureBackTopHeader(onSettingsClick = onNavigateToSettings)
            }

            item(key = "scan_banner") {
                ScanActionCard(
                    isScanning = uiState.isScanning,
                    scanDurationMs = snapshot?.scanDurationMs,
                    onScanClick = onScanDeviceClick,
                )
            }

            uiState.errorMessage?.let { message ->
                item(key = "error_banner") {
                    ErrorNoticeCard(message = message)
                }
            }

            if (snapshot == null && uiState.isScanning) {
                item(key = "initial_scanning") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Inspecting hardware, Camera2 characteristics, and Android APIs...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (snapshot != null) {
                item(key = "compatibility_overview") {
                    CompatibilityOverviewCard(snapshot = snapshot)
                }

                item(key = "feature_compatibility_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Feature Compatibility",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Tap any module to inspect detected evidence, missing requirements, and limitations.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "feature_compatibility_list") {
                    CompatibilityReportsGrid(
                        reports = snapshot.compatibilityReports,
                        onReportClick = onSelectReport,
                    )
                }

                item(key = "camera_diagnostics") {
                    CameraDiagnosticsSection(cameraScan = snapshot.cameraScanResult)
                }

                item(key = "hardware_information") {
                    HardwareInformationSection(snapshot = snapshot)
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    uiState.selectedReport?.let { report ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissReport,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            CompatibilityDetailSheetContent(
                report = report,
                onDismiss = onDismissReport,
            )
        }
    }
}

@Composable
private fun ScanActionCard(
    isScanning: Boolean,
    scanDurationMs: Long?,
    onScanClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Device Diagnostics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isScanning) {
                            "Running live Camera2 & platform capability inspection..."
                        } else if (scanDurationMs != null) {
                            "Last diagnostic scan completed in ${scanDurationMs}ms using public Android APIs."
                        } else {
                            "Inspect hardware flags, Camera2 characteristics, and feature compatibility."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onScanClick,
                enabled = !isScanning,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Scanning Device...")
                } else {
                    Icon(
                        imageVector = if (scanDurationMs == null) Icons.Rounded.Radar else Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Scan Device")
                }
            }

            AnimatedVisibility(visible = isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ErrorNoticeCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CompatibilityOverviewCard(snapshot: DeviceDiagnosticsSnapshot) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Compatibility Overview",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${snapshot.compatibilityReports.size} modules evaluated for ${snapshot.deviceProfile.manufacturer} ${snapshot.deviceProfile.model} (${snapshot.deviceProfile.formattedAndroidVersion}, ${snapshot.deviceProfile.formattedApiLevel}).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusCountTile(
                    label = "Compatible",
                    count = snapshot.compatibleCount,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                StatusCountTile(
                    label = "Limited",
                    count = snapshot.limitedCount,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusCountTile(
                    label = "Experimental",
                    count = snapshot.experimentalCount,
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
                StatusCountTile(
                    label = "Unsupported",
                    count = snapshot.unsupportedCount,
                    accent = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatusCountTile(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CompatibilityReportsGrid(
    reports: List<CompatibilityReport>,
    onReportClick: (CompatibilityReport) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useTwoColumns = maxWidth >= 600.dp
        if (useTwoColumns) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                reports.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { report ->
                            CompatibilityReportCard(
                                report = report,
                                onClick = { onReportClick(report) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                reports.forEach { report ->
                    CompatibilityReportCard(
                        report = report,
                        onClick = { onReportClick(report) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompatibilityReportCard(
    report: CompatibilityReport,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = report.iconKey.toImageVector(),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                CompatibilityBadge(status = report.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = report.featureName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = report.shortExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tap for evidence & limitations",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CameraDiagnosticsSection(cameraScan: CameraScanResult) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = "Camera Diagnostics (Camera2)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Status: ${cameraScan.status.label} • CameraX: ${cameraScan.cameraXIntegrationStatus.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniSpecBox("Total", "${cameraScan.totalCameras}", Modifier.weight(1f))
                MiniSpecBox("Back", "${cameraScan.backCameraCount}", Modifier.weight(1f))
                MiniSpecBox("Front", "${cameraScan.frontCameraCount}", Modifier.weight(1f))
                MiniSpecBox("External", "${cameraScan.externalCameraCount}", Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniSpecBox("RAW", if (cameraScan.anyRawSupported) "Yes" else "No", Modifier.weight(1f))
                MiniSpecBox("Manual", if (cameraScan.anyManualSensorSupported) "Yes" else "No", Modifier.weight(1f))
                MiniSpecBox("Flash", if (cameraScan.anyFlashSupported) "Yes" else "No", Modifier.weight(1f))
            }

            if (cameraScan.cameras.isEmpty()) {
                Text(
                    text = cameraScan.diagnosticMessage ?: "No camera characteristics available.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                cameraScan.cameras.forEach { camera ->
                    CameraUnitCard(camera = camera)
                }
            }
        }
    }
}

@Composable
private fun CameraUnitCard(camera: CameraCapabilityDetail) {
    val maxJpeg = camera.maxOutputSizesByFormat["JPEG"]?.formatted ?: "N/A"
    val maxRaw = camera.maxOutputSizesByFormat["RAW_SENSOR"]?.formatted
    val focalText = if (camera.focalLengthsMm.isEmpty()) {
        "Unavailable"
    } else {
        camera.focalLengthsMm.joinToString(", ") { "${it}mm" }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Camera ${camera.cameraId} (${camera.lensFacing.label})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = camera.hardwareLevel.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = "RAW: ${camera.rawCapture.label} • Manual Sensor: ${camera.manualSensor.label} • Manual Post: ${camera.manualPostProcessing.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Flash: ${camera.flashAvailability.label} • Focal: $focalText • Orientation: ${camera.sensorOrientationDegrees?.let { "${it}°" } ?: "Unavailable"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = buildString {
                    append("Max JPEG: $maxJpeg")
                    if (maxRaw != null) append(" • Max RAW: $maxRaw")
                    if (camera.supportedOutputFormats.isNotEmpty()) {
                        append(" • Formats: ${camera.supportedOutputFormats.joinToString(", ")}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun HardwareInformationSection(snapshot: DeviceDiagnosticsSnapshot) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "Hardware & Platform Signals",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            val deviceRows = listOf(
                "Manufacturer" to snapshot.deviceProfile.manufacturer,
                "Model" to snapshot.deviceProfile.model,
                "Android Version" to snapshot.deviceProfile.formattedAndroidVersion,
                "SDK Version" to snapshot.deviceProfile.formattedApiLevel,
                "OEM Family" to snapshot.oemProfile.oemFamily,
                "SoC / Hardware" to "${snapshot.oemProfile.socManufacturer} ${snapshot.oemProfile.socModel}".trim(),
            )

            deviceRows.forEachIndexed { index, (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (index < deviceRows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Inspected Hardware Features",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            snapshot.hardwareProfile.inspectedFeatures.forEach { feature ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = feature.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = feature.availability.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = when (feature.availability) {
                            CapabilityAvailability.SUPPORTED -> MaterialTheme.colorScheme.secondary
                            CapabilityAvailability.UNSUPPORTED -> MaterialTheme.colorScheme.onSurfaceVariant
                            CapabilityAvailability.ACCESS_DENIED,
                            CapabilityAvailability.UNAVAILABLE,
                            -> MaterialTheme.colorScheme.error
                            CapabilityAvailability.NOT_TESTED -> MaterialTheme.colorScheme.tertiary
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSpecBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
