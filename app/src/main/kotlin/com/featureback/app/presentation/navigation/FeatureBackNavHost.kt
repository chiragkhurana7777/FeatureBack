package com.featureback.app.presentation.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.features.dashboard.DashboardScreen
import com.featureback.app.features.deviceinfo.DeviceInfoScreen
import com.featureback.app.features.diagnostics.DiagnosticsScreen
import com.featureback.app.features.featurecatalogue.FeatureCatalogueScreen
import com.featureback.app.features.restoration.RestorationScreen
import com.featureback.app.features.settings.SettingsScreen

/**
 * Root navigation container pairing a Material 3 [NavigationBar] with Navigation 3's [NavDisplay].
 */
@Composable
fun FeatureBackNavHost(
    isDarkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(FeatureBackDestination.Home)
    val currentDestination = backStack.lastOrNull() ?: FeatureBackDestination.Home

    fun navigateToTopLevel(destination: FeatureBackDestination) {
        if (currentDestination == destination) return
        // Keep Home anchored at the root so system back returns to Home before exiting.
        while (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
        if (destination != FeatureBackDestination.Home) {
            backStack.add(destination)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                BottomNavItem.entries.forEach { item ->
                    val isSelected = currentDestination == item.destination ||
                        (currentDestination is FeatureBackDestination.Restoration && item == BottomNavItem.FEATURES)
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { navigateToTopLevel(item.destination) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                            )
                        },
                        label = {
                            Text(
                                text = item.label,
                                maxLines = 1,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavDisplay(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeLastOrNull()
                }
            },
            entryProvider = entryProvider {
                entry<FeatureBackDestination.Home> {
                    DashboardScreen(
                        onNavigateToFeatures = { navigateToTopLevel(FeatureBackDestination.Features) },
                        onNavigateToDiagnostics = { navigateToTopLevel(FeatureBackDestination.Diagnostics) },
                        onNavigateToRestoration = { backStack.add(FeatureBackDestination.Restoration()) },
                        onNavigateToDevice = { navigateToTopLevel(FeatureBackDestination.Device) },
                        onNavigateToSettings = { navigateToTopLevel(FeatureBackDestination.Settings) },
                    )
                }
                entry<FeatureBackDestination.Features> {
                    FeatureCatalogueScreen(
                        onNavigateToRestoration = { featureId ->
                            backStack.add(FeatureBackDestination.Restoration(featureId))
                        },
                        onNavigateToSettings = { navigateToTopLevel(FeatureBackDestination.Settings) },
                    )
                }
                entry<FeatureBackDestination.Diagnostics> {
                    DiagnosticsScreen(
                        onNavigateToSettings = { navigateToTopLevel(FeatureBackDestination.Settings) },
                    )
                }
                entry<FeatureBackDestination.Restoration> { key ->
                    val initial = RestorationFeatureType.entries.firstOrNull { it.id == key.featureId }
                        ?: RestorationFeatureType.CAMERA
                    RestorationScreen(
                        initialFeature = initial,
                        onBackClick = { backStack.removeLastOrNull() },
                    )
                }
                entry<FeatureBackDestination.Device> {
                    DeviceInfoScreen(
                        onNavigateToSettings = { navigateToTopLevel(FeatureBackDestination.Settings) },
                    )
                }
                entry<FeatureBackDestination.Settings> {
                    SettingsScreen(
                        isDarkTheme = isDarkTheme,
                        onDarkThemeChange = onDarkThemeChange,
                    )
                }
            },
        )
    }
}
