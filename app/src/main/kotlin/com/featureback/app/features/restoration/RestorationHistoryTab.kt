package com.featureback.app.features.restoration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.featureback.app.domain.models.ActiveRestorationPreference
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationHistoryEntry
import com.featureback.app.domain.models.RestorationOperationState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * History and Rollback view for Stage 3 restoration preferences.
 */
@Composable
fun RestorationHistorySection(
    activePreferences: Map<RestorationFeatureType, ActiveRestorationPreference>,
    history: List<RestorationHistoryEntry>,
    onRollbackEntry: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Active Saved Preferences",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedButton(
                        onClick = onRestoreDefaults,
                        enabled = activePreferences.isNotEmpty(),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text("Restore Defaults")
                    }
                }

                if (activePreferences.isEmpty()) {
                    Text(
                        text = "No isolated restoration preferences are currently saved (using Stage 3 defaults).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    activePreferences.values.forEach { pref ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = pref.feature.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Preferred: Android ${pref.preferredVersionNumber} • ${pref.method.label}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Restoration History (${history.size})",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        if (history.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = "No restoration operations recorded yet. Review a plan in Experience Planner to save or cancel a preference.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            history.forEach { entry ->
                HistoryEntryCard(
                    entry = entry,
                    canRollbackThis = entry.isRollbackEligible &&
                        activePreferences[entry.feature] == entry.appliedPreference,
                    onRollback = { onRollbackEntry(entry.entryId) },
                )
            }
        }
    }
}

@Composable
private fun HistoryEntryCard(
    entry: RestorationHistoryEntry,
    canRollbackThis: Boolean,
    onRollback: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }
    val timeLabel = remember(entry.timestampEpochMs) {
        formatter.format(Date(entry.timestampEpochMs))
    }

    val badgeColor = when (entry.state) {
        RestorationOperationState.PREFERENCE_APPLIED -> MaterialTheme.colorScheme.secondaryContainer
        RestorationOperationState.ROLLED_BACK -> MaterialTheme.colorScheme.primaryContainer
        RestorationOperationState.CANCELLED -> MaterialTheme.colorScheme.surfaceContainerHighest
        RestorationOperationState.BLOCKED_UNSUPPORTED -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeTextColor = when (entry.state) {
        RestorationOperationState.PREFERENCE_APPLIED -> MaterialTheme.colorScheme.onSecondaryContainer
        RestorationOperationState.ROLLED_BACK -> MaterialTheme.colorScheme.onPrimaryContainer
        RestorationOperationState.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
        RestorationOperationState.BLOCKED_UNSUPPORTED -> MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entry.preferredVersionLabel} • ${entry.feature.shortLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor,
                ) {
                    Text(
                        text = entry.state.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = entry.summaryMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "$timeLabel • Device: ${entry.deviceOsLabel} • ${entry.method.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (canRollbackThis) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onRollback,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Text("Rollback")
                    }
                }
            }
        }
    }
}
