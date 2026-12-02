package com.featureback.app.data.repository

import com.featureback.app.domain.models.FeatureCategory
import kotlinx.coroutines.flow.Flow

/**
 * Contract for accessing the catalogue of FeatureBack restoration modules.
 */
interface FeatureCatalogueRepository {
    /** Emits the available Stage 1 feature categories in display order. */
    fun observeFeatureCategories(): Flow<List<FeatureCategory>>
}
