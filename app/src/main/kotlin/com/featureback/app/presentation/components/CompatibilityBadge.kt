package com.featureback.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.featureback.app.domain.models.CompatibilityStatus

/**
 * Pill badge rendering the Stage 2 [CompatibilityStatus] of a FeatureBack module.
 */
@Composable
fun CompatibilityBadge(
    status: CompatibilityStatus,
    modifier: Modifier = Modifier,
) {
    val style = when (status) {
        CompatibilityStatus.COMPATIBLE -> CompatibilityBadgeStyle(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
            icon = Icons.Rounded.CheckCircle,
        )
        CompatibilityStatus.LIMITED -> CompatibilityBadgeStyle(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
            icon = Icons.Rounded.Tune,
        )
        CompatibilityStatus.UNSUPPORTED -> CompatibilityBadgeStyle(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
            icon = Icons.Rounded.Cancel,
        )
        CompatibilityStatus.EXPERIMENTAL -> CompatibilityBadgeStyle(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
            icon = Icons.Rounded.Science,
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = style.containerColor,
        contentColor = style.contentColor,
        border = BorderStroke(1.dp, style.borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class CompatibilityBadgeStyle(
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color,
    val icon: ImageVector,
)
