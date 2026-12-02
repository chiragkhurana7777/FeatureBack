package com.featureback.app.domain.models

/**
 * Lifecycle stage for a FeatureBack restoration module.
 *
 * Stage 1 uses these statuses to communicate module readiness honestly without
 * claiming unimplemented functionality is active.
 */
enum class FeatureStatus(val label: String) {
    COMING_SOON("Coming Soon"),
    EXPERIMENTAL("Experimental"),
}
