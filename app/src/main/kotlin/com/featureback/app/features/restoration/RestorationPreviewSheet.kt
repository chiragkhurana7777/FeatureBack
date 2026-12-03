package com.featureback.app.features.restoration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.featureback.app.domain.models.RestorationPlan
import com.featureback.app.presentation.components.CompatibilityBadge

/**
 * Explicit approval preview sheet showing exactly what will change, what remains untouched,
 * required permissions, and rollback/uninstall impact before any preference is saved.
 */
@Composable
fun RestorationPreviewSheetContent(
    plan: RestorationPlan,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Restoration Preview",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${plan.preferredExperience.versionLabel} • ${plan.feature.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CompatibilityBadge(status = plan.compatibilityStatus)
        }

        PreviewSection(
            title = "What Would Change",
            lines = plan.whatWouldChange,
            accent = MaterialTheme.colorScheme.primary,
        )

        PreviewSection(
            title = "What Remains Unchanged",
            lines = plan.whatRemainsUnchanged,
            accent = MaterialTheme.colorScheme.secondary,
        )

        PreviewSection(
            title = "Required Permissions",
            lines = if (plan.requiredPermissions.isEmpty()) {
                listOf("No runtime permissions required in Stage 3.")
            } else {
                plan.requiredPermissions
            },
            accent = MaterialTheme.colorScheme.onSurface,
        )

        PreviewSection(
            title = "Reversibility & Uninstall Note",
            lines = listOf(plan.reversibilityInfo, plan.rollbackProcedure, plan.uninstallImpactNote),
            accent = MaterialTheme.colorScheme.tertiary,
        )

        if (plan.knownRisks.isNotEmpty()) {
            PreviewSection(
                title = "Known Risks & Verification Notes",
                lines = plan.knownRisks,
                accent = MaterialTheme.colorScheme.error,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text("Cancel")
            }
            Button(
                onClick = onConfirm,
                enabled = plan.canApplyPreference,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(if (plan.canApplyPreference) "Continue" else "Unsupported")
            }
        }
    }
}

@Composable
private fun PreviewSection(
    title: String,
    lines: List<String>,
    accent: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
            lines.forEach { line ->
                Text(
                    text = if (lines.size > 1) "• $line" else line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
