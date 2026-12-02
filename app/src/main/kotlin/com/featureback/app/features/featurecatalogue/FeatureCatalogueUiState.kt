package com.featureback.app.features.featurecatalogue

import com.featureback.app.domain.models.FeatureCategory
import com.featureback.app.domain.models.FeatureStatus

/**
 * UI state for the Feature Catalogue screen.
 */
data class FeatureCatalogueUiState(
    val allCategories: List<FeatureCategory> = emptyList(),
    val selectedFilter: FeatureStatus? = null,
    val isLoading: Boolean = true,
) {
    val visibleCategories: List<FeatureCategory>
        get() = if (selectedFilter == null) {
            allCategories
        } else {
            allCategories.filter { it.status == selectedFilter }
        }
}
