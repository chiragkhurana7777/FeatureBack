package com.featureback.app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Bottom navigation bar tabs for FeatureBack.
 */
enum class BottomNavItem(
    val destination: FeatureBackDestination,
    val label: String,
    val icon: ImageVector,
) {
    HOME(
        destination = FeatureBackDestination.Home,
        label = "Home",
        icon = Icons.Rounded.Home,
    ),
    FEATURES(
        destination = FeatureBackDestination.Features,
        label = "Features",
        icon = Icons.Rounded.Widgets,
    ),
    DIAGNOSTICS(
        destination = FeatureBackDestination.Diagnostics,
        label = "Compat",
        icon = Icons.AutoMirrored.Rounded.FactCheck,
    ),
    DEVICE(
        destination = FeatureBackDestination.Device,
        label = "Device",
        icon = Icons.Rounded.Smartphone,
    ),
    SETTINGS(
        destination = FeatureBackDestination.Settings,
        label = "Settings",
        icon = Icons.Rounded.Settings,
    ),
}
