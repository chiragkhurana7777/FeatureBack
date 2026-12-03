package com.featureback.app.domain.models

/**
 * Lifecycle state of a Stage 3 restoration plan action.
 */
enum class RestorationOperationState(val label: String) {
    PREFERENCE_APPLIED("Preference Saved"),
    ROLLED_BACK("Rolled Back"),
    CANCELLED("Cancelled"),
    BLOCKED_UNSUPPORTED("Blocked (Unsupported)"),
}

/**
 * Isolated app-level preference snapshot stored inside FeatureBack's private storage.
 */
data class ActiveRestorationPreference(
    val preferredVersionNumber: Int,
    val feature: RestorationFeatureType,
    val method: RestorationMethod,
    val updatedAtEpochMs: Long,
)

/**
 * Immutable audit record of a user-approved, cancelled, blocked, or rolled-back restoration plan.
 */
data class RestorationHistoryEntry(
    val entryId: String,
    val timestampEpochMs: Long,
    val feature: RestorationFeatureType,
    val preferredVersionNumber: Int,
    val preferredVersionLabel: String,
    val deviceOsLabel: String,
    val method: RestorationMethod,
    val compatibilityStatus: CompatibilityStatus,
    val state: RestorationOperationState,
    val previousPreference: ActiveRestorationPreference?,
    val appliedPreference: ActiveRestorationPreference?,
    val summaryMessage: String,
    val rollbackProcedure: String,
    val rolledBackAtEpochMs: Long? = null,
) {
    val isRollbackEligible: Boolean
        get() = state == RestorationOperationState.PREFERENCE_APPLIED && appliedPreference != null
}
