package com.featureback.app.core.restoration

import com.featureback.app.domain.models.CompatibilityStatus
import com.featureback.app.domain.models.RestorationHistoryEntry
import com.featureback.app.domain.models.RestorationMethod
import com.featureback.app.domain.models.RestorationOperationState
import com.featureback.app.domain.models.RollbackResult
import com.featureback.app.domain.repository.RestorationRepository
import java.util.UUID

/**
 * Executes reversible rollback of Stage 3 saved preferences and restores defaults safely.
 */
class RollbackManager(
    private val repository: RestorationRepository,
    private val stateManager: RestorationStateManager,
    private val timeProviderMs: () -> Long = System::currentTimeMillis,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun rollbackEntry(entryId: String): RollbackResult {
        val entry = repository.history.value.firstOrNull { it.entryId == entryId }
            ?: return RollbackResult.NotEligible("History entry '$entryId' was not found.")

        if (!entry.isRollbackEligible) {
            return RollbackResult.NotEligible(
                "Entry is in state '${entry.state.label}' and is not eligible for rollback.",
            )
        }

        val currentActive = repository.activePreferences.value[entry.feature]
        if (currentActive != null && currentActive != entry.appliedPreference) {
            return RollbackResult.NotEligible(
                "A newer preference is currently active for ${entry.feature.displayName}. Roll back the latest active entry or use Restore Defaults.",
            )
        }

        return runCatching {
            val now = timeProviderMs()
            stateManager.restoreFeaturePreference(
                feature = entry.feature,
                previousPreference = entry.previousPreference,
            )
            val updatedEntry = entry.copy(
                state = RestorationOperationState.ROLLED_BACK,
                rolledBackAtEpochMs = now,
            )
            repository.updateHistoryEntry(updatedEntry)
            val restoredLabel = entry.previousPreference?.let {
                "Android ${it.preferredVersionNumber} (${it.method.label})"
            } ?: "default (none)"
            RollbackResult.Success(
                updatedEntry = updatedEntry,
                restoredPreference = entry.previousPreference,
                message = "Rolled back ${entry.feature.displayName} preference to $restoredLabel.",
            )
        }.getOrElse { throwable ->
            RollbackResult.Failed(throwable.message ?: "Rollback failed unexpectedly.")
        }
    }

    suspend fun restoreDefaults(deviceOsLabel: String): RollbackResult {
        val activeBefore = repository.activePreferences.value
        val now = timeProviderMs()
        return runCatching {
            stateManager.restoreDefaults()
            val updatedEntries = repository.history.value.map { entry ->
                if (entry.isRollbackEligible) {
                    entry.copy(
                        state = RestorationOperationState.ROLLED_BACK,
                        rolledBackAtEpochMs = now,
                    )
                } else {
                    entry
                }
            }
            updatedEntries.forEach { updated ->
                if (updated.rolledBackAtEpochMs == now) {
                    repository.updateHistoryEntry(updated)
                }
            }

            if (activeBefore.isNotEmpty()) {
                val firstFeature = activeBefore.keys.first()
                repository.appendHistoryEntry(
                    RestorationHistoryEntry(
                        entryId = idGenerator(),
                        timestampEpochMs = now,
                        feature = firstFeature,
                        preferredVersionNumber = OSExperienceCatalogue.DEFAULT_PREFERRED_VERSION,
                        preferredVersionLabel = "Default (Android ${OSExperienceCatalogue.DEFAULT_PREFERRED_VERSION})",
                        deviceOsLabel = deviceOsLabel,
                        method = RestorationMethod.REVERSIBLE_CONFIGURATION,
                        compatibilityStatus = CompatibilityStatus.COMPATIBLE,
                        state = RestorationOperationState.ROLLED_BACK,
                        previousPreference = activeBefore[firstFeature],
                        appliedPreference = null,
                        summaryMessage = "Restored all FeatureBack experience preferences to Stage 3 defaults (${activeBefore.size} preference(s) cleared).",
                        rollbackProcedure = "Defaults restored; re-select an OS experience and feature to configure again.",
                        rolledBackAtEpochMs = now,
                    ),
                )
            }

            RollbackResult.Success(
                updatedEntry = null,
                restoredPreference = null,
                message = if (activeBefore.isEmpty()) {
                    "Preferences are already at defaults."
                } else {
                    "Restored FeatureBack preferences to defaults."
                },
            )
        }.getOrElse { throwable ->
            RollbackResult.Failed(throwable.message ?: "Unable to restore default preferences.")
        }
    }
}
