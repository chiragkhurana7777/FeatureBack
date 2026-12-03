package com.featureback.app.domain.models

/**
 * Outcome of submitting a [RestorationPlan] to [com.featureback.app.core.restoration.RestorationEngine].
 */
sealed interface RestorationResult {
    data class PreferenceSaved(
        val historyEntry: RestorationHistoryEntry,
        val message: String,
    ) : RestorationResult

    data class Cancelled(
        val historyEntry: RestorationHistoryEntry,
        val reason: String,
    ) : RestorationResult

    data class BlockedUnsupported(
        val historyEntry: RestorationHistoryEntry,
        val reason: String,
    ) : RestorationResult

    data class Failed(
        val reason: String,
    ) : RestorationResult
}

/**
 * Outcome of rolling back a previously applied preference or restoring defaults.
 */
sealed interface RollbackResult {
    data class Success(
        val updatedEntry: RestorationHistoryEntry?,
        val restoredPreference: ActiveRestorationPreference?,
        val message: String,
    ) : RollbackResult

    data class NotEligible(
        val reason: String,
    ) : RollbackResult

    data class Failed(
        val reason: String,
    ) : RollbackResult
}
