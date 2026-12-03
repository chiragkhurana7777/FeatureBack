package com.featureback.app.core.restoration

import com.featureback.app.domain.models.DeviceDiagnosticsSnapshot
import com.featureback.app.domain.models.DeviceProfile
import com.featureback.app.domain.models.OSExperienceProfile
import com.featureback.app.domain.models.RestorationFeatureType
import com.featureback.app.domain.models.RestorationHistoryEntry
import com.featureback.app.domain.models.RestorationOperationState
import com.featureback.app.domain.models.RestorationPlan
import com.featureback.app.domain.models.RestorationResult
import com.featureback.app.domain.models.RollbackResult
import com.featureback.app.domain.repository.RestorationRepository
import java.util.UUID

/**
 * Central Stage 3 orchestrator enforcing plan-before-execution, explicit user approval,
 * Stage 2 compatibility verification, isolated preference persistence, and rollback.
 */
class RestorationEngine(
    private val repository: RestorationRepository,
    private val planner: RestorationPlanner = RestorationPlanner(),
    private val stateManager: RestorationStateManager = RestorationStateManager(repository),
    private val rollbackManager: RollbackManager = RollbackManager(repository, stateManager),
    private val timeProviderMs: () -> Long = System::currentTimeMillis,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) {
    fun createPlan(
        preferredVersionNumber: Int,
        feature: RestorationFeatureType,
        fallbackDeviceProfile: DeviceProfile,
        diagnosticsSnapshot: DeviceDiagnosticsSnapshot?,
    ): RestorationPlan {
        val profile: OSExperienceProfile = repository.getOsExperienceProfile(preferredVersionNumber)
        return planner.buildPlan(
            preferredExperience = profile,
            feature = feature,
            fallbackDeviceProfile = fallbackDeviceProfile,
            diagnosticsSnapshot = diagnosticsSnapshot,
        )
    }

    /**
     * Executes a previously generated [RestorationPlan] ONLY when [userApproved] is true
     * and the plan is supported in non-root mode.
     */
    suspend fun executePlan(
        plan: RestorationPlan,
        userApproved: Boolean,
    ): RestorationResult {
        val now = timeProviderMs()

        if (!userApproved) {
            val cancelledEntry = RestorationHistoryEntry(
                entryId = idGenerator(),
                timestampEpochMs = now,
                feature = plan.feature,
                preferredVersionNumber = plan.preferredExperience.versionNumber,
                preferredVersionLabel = plan.preferredExperience.versionLabel,
                deviceOsLabel = plan.currentDeviceOsLabel,
                method = plan.proposedMethod,
                compatibilityStatus = plan.compatibilityStatus,
                state = RestorationOperationState.CANCELLED,
                previousPreference = stateManager.getPreviousPreference(plan.feature),
                appliedPreference = null,
                summaryMessage = "User cancelled ${plan.preferredExperience.versionLabel} • ${plan.feature.displayName} plan before any preference changed.",
                rollbackProcedure = "No changes were applied.",
            )
            repository.appendHistoryEntry(cancelledEntry)
            return RestorationResult.Cancelled(
                historyEntry = cancelledEntry,
                reason = "Cancelled by user prior to execution.",
            )
        }

        if (!plan.canApplyPreference) {
            val blockedEntry = RestorationHistoryEntry(
                entryId = idGenerator(),
                timestampEpochMs = now,
                feature = plan.feature,
                preferredVersionNumber = plan.preferredExperience.versionNumber,
                preferredVersionLabel = plan.preferredExperience.versionLabel,
                deviceOsLabel = plan.currentDeviceOsLabel,
                method = plan.proposedMethod,
                compatibilityStatus = plan.compatibilityStatus,
                state = RestorationOperationState.BLOCKED_UNSUPPORTED,
                previousPreference = stateManager.getPreviousPreference(plan.feature),
                appliedPreference = null,
                summaryMessage = "Blocked unsupported restoration request (${plan.proposedMethod.label}, ${plan.compatibilityStatus.label}).",
                rollbackProcedure = plan.rollbackProcedure,
            )
            repository.appendHistoryEntry(blockedEntry)
            return RestorationResult.BlockedUnsupported(
                historyEntry = blockedEntry,
                reason = plan.compatibilitySummary,
            )
        }

        return runCatching {
            val (previous, applied) = stateManager.applyPlanPreference(plan)
            val entry = RestorationHistoryEntry(
                entryId = idGenerator(),
                timestampEpochMs = now,
                feature = plan.feature,
                preferredVersionNumber = plan.preferredExperience.versionNumber,
                preferredVersionLabel = plan.preferredExperience.versionLabel,
                deviceOsLabel = plan.currentDeviceOsLabel,
                method = plan.proposedMethod,
                compatibilityStatus = plan.compatibilityStatus,
                state = RestorationOperationState.PREFERENCE_APPLIED,
                previousPreference = previous,
                appliedPreference = applied,
                summaryMessage = "Saved isolated ${plan.preferredExperience.versionLabel} preference for ${plan.feature.displayName} (${plan.proposedMethod.label}). Stage 4 module execution not yet implemented.",
                rollbackProcedure = plan.rollbackProcedure,
            )
            repository.appendHistoryEntry(entry)
            RestorationResult.PreferenceSaved(
                historyEntry = entry,
                message = "Saved ${plan.preferredExperience.versionLabel} preference for ${plan.feature.displayName}. You can roll back or restore defaults at any time.",
            )
        }.getOrElse { throwable ->
            RestorationResult.Failed(throwable.message ?: "Failed to save restoration preference.")
        }
    }

    suspend fun rollbackEntry(entryId: String): RollbackResult = rollbackManager.rollbackEntry(entryId)

    suspend fun restoreDefaults(deviceOsLabel: String): RollbackResult =
        rollbackManager.restoreDefaults(deviceOsLabel)
}
