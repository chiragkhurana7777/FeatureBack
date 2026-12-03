package com.featureback.app.features.compatibility

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.featureback.app.domain.models.CompatibilityReport
import com.featureback.app.presentation.components.CompatibilityBadge
import com.featureback.app.presentation.components.toImageVector

/**
 * Detailed breakdown sheet explaining why a FeatureBack module received its compatibility rating.
 */
@Composable
fun CompatibilityDetailSheetContent(
    report: CompatibilityReport,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = report.iconKey.toImageVector(),
                            contentDescription = null,
                        )
                    }
                }
                Text(
                    text = report.featureName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            CompatibilityBadge(status = report.status)
        }

        DetailSectionCard(
            title = "Why It Has This Status",
            lines = listOf(report.shortExplanation),
            accentColor = MaterialTheme.colorScheme.primary,
        )

        if (report.detectedItems.isNotEmpty()) {
            DetailSectionCard(
                title = "What Was Detected",
                lines = report.detectedItems,
                accentColor = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (report.supportingEvidence.isNotEmpty()) {
            DetailSectionCard(
                title = "What Is Supported",
                lines = report.supportingEvidence,
                accentColor = MaterialTheme.colorScheme.secondary,
            )
        }

        if (report.missingRequirements.isNotEmpty()) {
            DetailSectionCard(
                title = "What Is Missing",
                lines = report.missingRequirements,
                accentColor = MaterialTheme.colorScheme.error,
            )
        }

        if (report.limitations.isNotEmpty()) {
            DetailSectionCard(
                title = "Known Limitations",
                lines = report.limitations,
                accentColor = MaterialTheme.colorScheme.tertiary,
            )
        }

        DetailSectionCard(
            title = "Suggested Next Action",
            lines = listOf(report.suggestedNextAction),
            accentColor = MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    lines: List<String>,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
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
