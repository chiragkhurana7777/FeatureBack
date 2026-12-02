package com.featureback.app.features.featurecatalogue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.featureback.app.data.repository.FeatureCatalogueRepository
import com.featureback.app.data.repository.FeatureCatalogueRepositoryImpl
import com.featureback.app.domain.models.FeatureStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for browsing and filtering planned FeatureBack restoration categories.
 */
class FeatureCatalogueViewModel(
    featureCatalogueRepository: FeatureCatalogueRepository = FeatureCatalogueRepositoryImpl(),
) : ViewModel() {

    private val selectedFilter = MutableStateFlow<FeatureStatus?>(null)

    val uiState: StateFlow<FeatureCatalogueUiState> = combine(
        featureCatalogueRepository.observeFeatureCategories(),
        selectedFilter,
    ) { categories, filter ->
        FeatureCatalogueUiState(
            allCategories = categories,
            selectedFilter = filter,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FeatureCatalogueUiState(),
    )

    fun selectFilter(status: FeatureStatus?) {
        selectedFilter.value = status
    }
}
