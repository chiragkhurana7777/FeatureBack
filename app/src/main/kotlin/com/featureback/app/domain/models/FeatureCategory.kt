package com.featureback.app.domain.models

/**
 * Presentation-agnostic icon identifier for a feature restoration category.
 */
enum class FeatureIconKey {
    CAMERA,
    LAUNCHER,
    GALLERY,
    BATTERY,
}

/**
 * Describes a planned or experimental FeatureBack restoration module.
 */
data class FeatureCategory(
    val id: String,
    val name: String,
    val shortDescription: String,
    val restorationApproach: String,
    val targetApiScope: String,
    val iconKey: FeatureIconKey,
    val status: FeatureStatus,
)
