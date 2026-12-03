package com.featureback.app.core.restoration

import com.featureback.app.domain.models.ActiveRestorationPreference
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationPlan
import com.featureback.app.domain.repository.RestorationRepository

/**
 * Manages isolated, app-level restoration preferences inside FeatureBack while preserving
 * the previous snapshot before every state change.
 */
class RestorationStateManager(
    private val repository: RestorationRepository,
    private val timeProviderMs: () -> Long = System::currentTimeMillis,
) {
    fun getPreviousPreference(feature: RestorationFeatureType): ActiveRestorationPreference? {
        return repository.activePreferences.value[feature]
    }

    suspend fun applyPlanPreference(plan: RestorationPlan): Pair<ActiveRestorationPreference?, ActiveRestorationPreference> {
        val previous = repository.activePreferences.value[plan.feature]
        val applied = ActiveRestorationPreference(
            preferredVersionNumber = plan.preferredExperience.versionNumber,
            feature = plan.feature,
            method = plan.proposedMethod,
            updatedAtEpochMs = timeProviderMs(),
        )
        repository.setSelectedPreferredVersion(plan.preferredExperience.versionNumber)
        repository.saveActivePreference(applied)
        return previous to applied
    }

    suspend fun restoreFeaturePreference(
        feature: RestorationFeatureType,
        previousPreference: ActiveRestorationPreference?,
    ) {
        if (previousPreference == null) {
            repository.removeActivePreference(feature)
        } else {
            repository.saveActivePreference(previousPreference)
            repository.setSelectedPreferredVersion(previousPreference.preferredVersionNumber)
        }
    }

    suspend fun restoreDefaults(): Map<RestorationFeatureType, ActiveRestorationPreference> {
        return repository.restoreDefaultPreferences()
    }
}
