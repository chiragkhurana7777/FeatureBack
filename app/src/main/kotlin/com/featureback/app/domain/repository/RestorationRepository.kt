package com.featureback.app.domain.repository

import com.featureback.app.domain.models.ActiveRestorationPreference
import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationHistoryEntry
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository for Stage 3 OS Experience profiles, isolated user preferences, and restoration history.
 *
 * All data is stored locally on-device with zero cloud storage, analytics, or tracking.
 */
interface RestorationRepository {
    val selectedPreferredVersion: StateFlow<Int>
    val activePreferences: StateFlow<Map<RestorationFeatureType, ActiveRestorationPreference>>
    val history: StateFlow<List<RestorationHistoryEntry>>

    fun getOsExperienceCatalogue(): List<OSExperienceProfile>
    fun getOsExperienceProfile(versionNumber: Int): OSExperienceProfile

    suspend fun setSelectedPreferredVersion(versionNumber: Int)
    suspend fun saveActivePreference(preference: ActiveRestorationPreference)
    suspend fun removeActivePreference(feature: RestorationFeatureType)
    suspend fun restoreDefaultPreferences(): Map<RestorationFeatureType, ActiveRestorationPreference>

    suspend fun appendHistoryEntry(entry: RestorationHistoryEntry)
    suspend fun updateHistoryEntry(entry: RestorationHistoryEntry)
}
