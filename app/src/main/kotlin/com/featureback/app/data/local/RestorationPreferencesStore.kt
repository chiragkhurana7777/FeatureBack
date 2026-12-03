package com.featureback.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.featureback.app.domain.models.ActiveRestorationPreference
import com.featureback.app.domain.models.CompatibilityStatus
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationHistoryEntry
import com.featureback.app.domain.models.RestorationMethod
import com.featureback.app.domain.models.RestorationOperationState
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local-only persistence contract for Stage 3 user preferences and restoration history.
 */
interface RestorationPreferencesStore {
    fun loadPreferredVersion(defaultVersion: Int): Int
    fun savePreferredVersion(versionNumber: Int)
    fun loadActivePreferences(): Map<RestorationFeatureType, ActiveRestorationPreference>
    fun saveActivePreferences(preferences: Map<RestorationFeatureType, ActiveRestorationPreference>)
    fun loadHistory(): List<RestorationHistoryEntry>
    fun saveHistory(entries: List<RestorationHistoryEntry>)
}

/**
 * Private [SharedPreferences] + JSON implementation with zero cloud storage, analytics, or tracking.
 */
class SharedPreferencesRestorationStore(
    context: Context,
) : RestorationPreferencesStore {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override fun loadPreferredVersion(defaultVersion: Int): Int {
        return prefs.getInt(KEY_PREFERRED_VERSION, defaultVersion)
    }

    override fun savePreferredVersion(versionNumber: Int) {
        prefs.edit().putInt(KEY_PREFERRED_VERSION, versionNumber).apply()
    }

    override fun loadActivePreferences(): Map<RestorationFeatureType, ActiveRestorationPreference> {
        val raw = prefs.getString(KEY_ACTIVE_PREFS, null) ?: return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            buildMap {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val pref = decodePreference(item) ?: continue
                    put(pref.feature, pref)
                }
            }
        }.getOrDefault(emptyMap())
    }

    override fun saveActivePreferences(preferences: Map<RestorationFeatureType, ActiveRestorationPreference>) {
        val array = JSONArray()
        preferences.values.forEach { pref ->
            array.put(encodePreference(pref))
        }
        prefs.edit().putString(KEY_ACTIVE_PREFS, array.toString()).apply()
    }

    override fun loadHistory(): List<RestorationHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    decodeHistoryEntry(array.getJSONObject(i))?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveHistory(entries: List<RestorationHistoryEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(encodeHistoryEntry(entry))
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    private fun encodePreference(pref: ActiveRestorationPreference): JSONObject = JSONObject().apply {
        put("preferredVersionNumber", pref.preferredVersionNumber)
        put("feature", pref.feature.name)
        put("method", pref.method.name)
        put("updatedAtEpochMs", pref.updatedAtEpochMs)
    }

    private fun decodePreference(obj: JSONObject): ActiveRestorationPreference? {
        val feature = runCatching { RestorationFeatureType.valueOf(obj.getString("feature")) }.getOrNull()
            ?: return null
        val method = runCatching { RestorationMethod.valueOf(obj.getString("method")) }.getOrNull()
            ?: return null
        return ActiveRestorationPreference(
            preferredVersionNumber = obj.getInt("preferredVersionNumber"),
            feature = feature,
            method = method,
            updatedAtEpochMs = obj.getLong("updatedAtEpochMs"),
        )
    }

    private fun encodeHistoryEntry(entry: RestorationHistoryEntry): JSONObject = JSONObject().apply {
        put("entryId", entry.entryId)
        put("timestampEpochMs", entry.timestampEpochMs)
        put("feature", entry.feature.name)
        put("preferredVersionNumber", entry.preferredVersionNumber)
        put("preferredVersionLabel", entry.preferredVersionLabel)
        put("deviceOsLabel", entry.deviceOsLabel)
        put("method", entry.method.name)
        put("compatibilityStatus", entry.compatibilityStatus.name)
        put("state", entry.state.name)
        put("previousPreference", entry.previousPreference?.let(::encodePreference) ?: JSONObject.NULL)
        put("appliedPreference", entry.appliedPreference?.let(::encodePreference) ?: JSONObject.NULL)
        put("summaryMessage", entry.summaryMessage)
        put("rollbackProcedure", entry.rollbackProcedure)
        put("rolledBackAtEpochMs", entry.rolledBackAtEpochMs ?: JSONObject.NULL)
    }

    private fun decodeHistoryEntry(obj: JSONObject): RestorationHistoryEntry? {
        val feature = runCatching { RestorationFeatureType.valueOf(obj.getString("feature")) }.getOrNull()
            ?: return null
        val method = runCatching { RestorationMethod.valueOf(obj.getString("method")) }.getOrNull()
            ?: return null
        val compatibility = runCatching {
            CompatibilityStatus.valueOf(obj.getString("compatibilityStatus"))
        }.getOrNull() ?: return null
        val state = runCatching {
            RestorationOperationState.valueOf(obj.getString("state"))
        }.getOrNull() ?: return null

        val prevObj = obj.optJSONObject("previousPreference")
        val appliedObj = obj.optJSONObject("appliedPreference")
        val rolledBackAt = if (obj.isNull("rolledBackAtEpochMs")) null else obj.optLong("rolledBackAtEpochMs")

        return RestorationHistoryEntry(
            entryId = obj.getString("entryId"),
            timestampEpochMs = obj.getLong("timestampEpochMs"),
            feature = feature,
            preferredVersionNumber = obj.getInt("preferredVersionNumber"),
            preferredVersionLabel = obj.getString("preferredVersionLabel"),
            deviceOsLabel = obj.getString("deviceOsLabel"),
            method = method,
            compatibilityStatus = compatibility,
            state = state,
            previousPreference = prevObj?.let(::decodePreference),
            appliedPreference = appliedObj?.let(::decodePreference),
            summaryMessage = obj.getString("summaryMessage"),
            rollbackProcedure = obj.getString("rollbackProcedure"),
            rolledBackAtEpochMs = rolledBackAt,
        )
    }

    private companion object {
        const val PREFS_NAME = "featureback_restoration_prefs"
        const val KEY_PREFERRED_VERSION = "preferred_os_version"
        const val KEY_ACTIVE_PREFS = "active_preferences_json"
        const val KEY_HISTORY = "restoration_history_json"
    }
}
