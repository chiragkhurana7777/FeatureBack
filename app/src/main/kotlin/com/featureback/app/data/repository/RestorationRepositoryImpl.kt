package com.featureback.app.data.repository

import android.content.Context
import com.featureback.app.core.restoration.OSExperienceCatalogue
import com.featureback.app.data.local.RestorationPreferencesStore
import com.featureback.app.data.local.SharedPreferencesRestorationStore
import com.featureback.app.domain.models.ActiveRestorationPreference
import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationHistoryEntry
import com.featureback.app.domain.repository.RestorationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Local-first [RestorationRepository] managing preferred OS selection, isolated
 * feature preferences, and immutable operation history.
 */
class RestorationRepositoryImpl(
    private val store: RestorationPreferencesStore,
) : RestorationRepository {

    private val mutex = Mutex()

    private val _selectedPreferredVersion = MutableStateFlow(
        store.loadPreferredVersion(OSExperienceCatalogue.DEFAULT_PREFERRED_VERSION),
    )
    override val selectedPreferredVersion: StateFlow<Int> = _selectedPreferredVersion.asStateFlow()

    private val _activePreferences = MutableStateFlow(store.loadActivePreferences())
    override val activePreferences: StateFlow<Map<RestorationFeatureType, ActiveRestorationPreference>> =
        _activePreferences.asStateFlow()

    private val _history = MutableStateFlow(store.loadHistory())
    override val history: StateFlow<List<RestorationHistoryEntry>> = _history.asStateFlow()

    override fun getOsExperienceCatalogue(): List<OSExperienceProfile> = OSExperienceCatalogue.profiles

    override fun getOsExperienceProfile(versionNumber: Int): OSExperienceProfile =
        OSExperienceCatalogue.findByVersion(versionNumber)

    override suspend fun setSelectedPreferredVersion(versionNumber: Int) {
        mutex.withLock {
            val valid = OSExperienceCatalogue.findByVersion(versionNumber).versionNumber
            store.savePreferredVersion(valid)
            _selectedPreferredVersion.value = valid
        }
    }

    override suspend fun saveActivePreference(preference: ActiveRestorationPreference) {
        mutex.withLock {
            val updated = _activePreferences.value.toMutableMap().apply {
                put(preference.feature, preference)
            }
            store.saveActivePreferences(updated)
            _activePreferences.value = updated
        }
    }

    override suspend fun removeActivePreference(feature: RestorationFeatureType) {
        mutex.withLock {
            val updated = _activePreferences.value.toMutableMap().apply {
                remove(feature)
            }
            store.saveActivePreferences(updated)
            _activePreferences.value = updated
        }
    }

    override suspend fun restoreDefaultPreferences(): Map<RestorationFeatureType, ActiveRestorationPreference> {
        return mutex.withLock {
            val previous = _activePreferences.value
            store.savePreferredVersion(OSExperienceCatalogue.DEFAULT_PREFERRED_VERSION)
            _selectedPreferredVersion.value = OSExperienceCatalogue.DEFAULT_PREFERRED_VERSION
            store.saveActivePreferences(emptyMap())
            _activePreferences.value = emptyMap()
            previous
        }
    }

    override suspend fun appendHistoryEntry(entry: RestorationHistoryEntry) {
        mutex.withLock {
            val updated = listOf(entry) + _history.value
            store.saveHistory(updated)
            _history.value = updated
        }
    }

    override suspend fun updateHistoryEntry(entry: RestorationHistoryEntry) {
        mutex.withLock {
            val updated = _history.value.map { existing ->
                if (existing.entryId == entry.entryId) entry else existing
            }
            store.saveHistory(updated)
            _history.value = updated
        }
    }

    companion object {
        @Volatile
        private var sharedInstance: RestorationRepositoryImpl? = null

        fun getInstance(context: Context): RestorationRepositoryImpl {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: RestorationRepositoryImpl(
                    store = SharedPreferencesRestorationStore(context),
                ).also { sharedInstance = it }
            }
        }
    }
}
