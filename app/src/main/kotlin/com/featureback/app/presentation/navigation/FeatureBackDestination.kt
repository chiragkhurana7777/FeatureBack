package com.featureback.app.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Top-level navigation destinations for FeatureBack Stage 1.
 */
sealed interface FeatureBackDestination : NavKey {
    @Serializable
    data object Home : FeatureBackDestination

    @Serializable
    data object Features : FeatureBackDestination

    @Serializable
    data object Diagnostics : FeatureBackDestination

    @Serializable
    data object Device : FeatureBackDestination

    @Serializable
    data object Settings : FeatureBackDestination

    @Serializable
    data class Restoration(val featureId: String? = null) : FeatureBackDestination
}
