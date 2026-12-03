package com.featureback.app.domain.models

/**
 * Associates a specific [RestorationFeatureType] with a preferred [OSExperienceProfile]
 * and documents restoration scope, APIs, permissions, reversibility, and limitations.
 */
data class FeatureVersionMapping(
    val feature: RestorationFeatureType,
    val preferredExperience: OSExperienceProfile,
    val requestedExperienceSummary: String,
    val restorationMethod: RestorationMethod,
    val whatCanBeRestored: List<String>,
    val whatCannotBeRestored: List<String>,
    val involvedApis: List<String>,
    val requiredPermissions: List<String>,
    val reversibilitySummary: String,
    val rollbackProcedure: String,
    val knownLimitations: List<String>,
    val historicalVerificationStatus: String,
)
