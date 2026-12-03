package com.featureback.app.features.restoration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.featureback.app.data.repository.DiagnosticsRepositoryImpl
import com.featureback.app.data.repository.RestorationRepositoryImpl
import com.featureback.app.domain.models.ActiveRestorationPreference
import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationMethod
import com.featureback.app.domain.models.RestorationPlan
import com.featureback.app.presentation.components.CompatibilityBadge
import com.featureback.app.presentation.components.toImageVector

/**
 * Stage 3 OS Experience Restoration Framework host screen containing:
 * - Current OS vs Preferred OS distinction
 * - OS Experience Selector (Android 8–16)
 * - Feature Selector (Camera, Launcher, Gallery, Battery)
 * - Restoration Details & Stage 2 Compatibility integration
 * - Explicit Restoration Preview sheet
 * - Restoration History & Rollback
 */
@Composable
fun RestorationScreen(
    onBackClick: () -> Unit,
    initialFeature: RestorationFeatureType = RestorationFeatureType.CAMERA,
    modifier: Modifier = Modifier,
    viewModel: RestorationViewModel? = null,
) {
    val context = LocalContext.current
    val resolvedViewModel = viewModel ?: viewModel(key = "restoration_${initialFeature.id}") {
        RestorationViewModel(
            restorationRepository = RestorationRepositoryImpl.getInstance(context),
            diagnosticsRepository = DiagnosticsRepositoryImpl.getInstance(context),
            initialFeature = initialFeature,
        )
    }
    val uiState by resolvedViewModel.uiState.collectAsStateWithLifecycle()

    RestorationContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onSelectTab = resolvedViewModel::selectTab,
        onSelectVersion = resolvedViewModel::selectPreferredVersion,
        onSelectFeature = resolvedViewModel::selectFeature,
        onRunScan = resolvedViewModel::runCompatibilityScan,
        onOpenPreview = resolvedViewModel::openPreview,
        onCancelPreview = resolvedViewModel::cancelPreview,
        onConfirmPreview = resolvedViewModel::confirmPreview,
        onRollbackEntry = resolvedViewModel::rollbackHistoryEntry,
        onRestoreDefaults = resolvedViewModel::restoreDefaults,
        onDismissBanner = resolvedViewModel::dismissBanner,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RestorationContent(
    uiState: RestorationUiState,
    onBackClick: () -> Unit,
    onSelectTab: (RestorationSectionTab) -> Unit,
    onSelectVersion: (Int) -> Unit,
    onSelectFeature: (RestorationFeatureType) -> Unit,
    onRunScan: () -> Unit,
    onOpenPreview: () -> Unit,
    onCancelPreview: () -> Unit,
    onConfirmPreview: () -> Unit,
    onRollbackEntry: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedProfile = uiState.osProfiles.firstOrNull {
        it.versionNumber == uiState.selectedPreferredVersion
    } ?: uiState.osProfiles.firstOrNull()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .testTag("restoration_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OS Experience Restoration",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Stage 3 • Non-Root Experience Planning & Preferences",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "section_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RestorationSectionTab.entries.forEach { tab ->
                        FilterChip(
                            selected = uiState.activeTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = {
                                val text = if (tab == RestorationSectionTab.HISTORY) {
                                    "${tab.label} (${uiState.history.size})"
                                } else {
                                    tab.label
                                }
                                Text(text)
                            },
                        )
                    }
                }
            }

            uiState.statusBannerMessage?.let { message ->
                item(key = "status_banner") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onDismissBanner) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            item(key = "os_comparison_banner") {
                InstalledVsPreferredOsBanner(
                    installedAndroidRelease = uiState.currentDeviceProfile.formattedAndroidVersion,
                    installedApiLevel = uiState.currentDeviceProfile.formattedApiLevel,
                    preferredProfile = selectedProfile,
                )
            }

            if (uiState.activeTab == RestorationSectionTab.PLANNER) {
                item(key = "os_selector") {
                    OsExperienceSelectorSection(
                        profiles = uiState.osProfiles,
                        selectedVersion = uiState.selectedPreferredVersion,
                        selectedProfile = selectedProfile,
                        onSelectVersion = onSelectVersion,
                    )
                }

                item(key = "feature_selector") {
                    FeatureSelectorSection(
                        selectedFeature = uiState.selectedFeature,
                        activePreferences = uiState.activePreferences,
                        onSelectFeature = onSelectFeature,
                    )
                }

                uiState.currentPlan?.let { plan ->
                    item(key = "restoration_details") {
                        RestorationDetailsSection(
                            plan = plan,
                            isDiagnosticsScanned = uiState.isDiagnosticsScanned,
                            isScanningDiagnostics = uiState.isScanningDiagnostics,
                            onRunScan = onRunScan,
                            onOpenPreview = onOpenPreview,
                        )
                    }
                }
            } else {
                item(key = "history_section") {
                    RestorationHistorySection(
                        activePreferences = uiState.activePreferences,
                        history = uiState.history,
                        onRollbackEntry = onRollbackEntry,
                        onRestoreDefaults = onRestoreDefaults,
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    uiState.previewPlan?.let { plan ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCancelPreview,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            RestorationPreviewSheetContent(
                plan = plan,
                onCancel = onCancelPreview,
                onConfirm = onConfirmPreview,
            )
        }
    }
}

@Composable
private fun InstalledVsPreferredOsBanner(
    installedAndroidRelease: String,
    installedApiLevel: String,
    preferredProfile: OSExperienceProfile?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Current Installed OS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$installedAndroidRelease ($installedApiLevel)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Unchanged on device",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Preferred Experience",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = preferredProfile?.let { "${it.versionLabel} (API ${it.apiLevel})" } ?: "None",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Preference target only",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = "Experience preferences never downgrade, flash, or alter your installed Android OS.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OsExperienceSelectorSection(
    profiles: List<OSExperienceProfile>,
    selectedVersion: Int,
    selectedProfile: OSExperienceProfile?,
    onSelectVersion: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "1. OS Experience Selector",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = profiles,
                key = { it.versionNumber },
            ) { profile ->
                val isSelected = profile.versionNumber == selectedVersion
                Card(
                    onClick = { onSelectVersion(profile.versionNumber) },
                    modifier = Modifier.width(154.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = profile.versionLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = "API ${profile.apiLevel} • ${profile.releaseName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        selectedProfile?.let { profile ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${profile.versionLabel} (${profile.releaseName}, API ${profile.apiLevel})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Modules: ${profile.availableModules.joinToString(", ") { it.shortLabel }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    profile.restorationPossibilities.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = profile.historicalVerificationNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureSelectorSection(
    selectedFeature: RestorationFeatureType,
    activePreferences: Map<RestorationFeatureType, ActiveRestorationPreference>,
    onSelectFeature: (RestorationFeatureType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "2. Feature Selector",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val features = RestorationFeatureType.entries
            val cols = if (maxWidth >= 600.dp) 4 else 2
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                features.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { feature ->
                            val isSelected = feature == selectedFeature
                            val savedPref = activePreferences[feature]
                            Card(
                                onClick = { onSelectFeature(feature) },
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = feature.iconKey.toImageVector(),
                                            contentDescription = feature.shortLabel,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        if (savedPref != null) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Preference saved",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = feature.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = savedPref?.let { "Saved: Android ${it.preferredVersionNumber}" } ?: "Not configured",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestorationDetailsSection(
    plan: RestorationPlan,
    isDiagnosticsScanned: Boolean,
    isScanningDiagnostics: Boolean,
    onRunScan: () -> Unit,
    onOpenPreview: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "3. Restoration Details",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${plan.preferredExperience.versionLabel} • ${plan.feature.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = plan.mapping.requestedExperienceSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CompatibilityBadge(status = plan.compatibilityStatus)
                }

                MethodPill(method = plan.proposedMethod)

                if (!isDiagnosticsScanned) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Stage 2 compatibility scan not yet run on this session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = onRunScan,
                                enabled = !isScanningDiagnostics,
                            ) {
                                if (isScanningDiagnostics) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Radar,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Scan Now")
                                }
                            }
                        }
                    }
                }

                DetailBlock("Compatibility Assessment", listOf(plan.compatibilitySummary))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                DetailBlock("What Can Be Restored", plan.mapping.whatCanBeRestored)
                DetailBlock("What Cannot Be Restored", plan.mapping.whatCannotBeRestored)
                DetailBlock("Public APIs & Requirements", plan.mapping.involvedApis + plan.requiredCapabilities)
                DetailBlock("Required Permissions", plan.requiredPermissions)
                DetailBlock("Reversibility & Rollback", listOf(plan.reversibilityInfo, plan.rollbackProcedure))
                DetailBlock("Known Limitations", plan.mapping.knownLimitations)

                Button(
                    onClick = onOpenPreview,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text("Review Restoration Preview")
                }
            }
        }
    }
}

@Composable
private fun MethodPill(method: RestorationMethod) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = "Method: ${method.label}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = method.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailBlock(
    title: String,
    items: List<String>,
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        items.forEach { item ->
            Text(
                text = if (items.size > 1) "• $item" else item,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
