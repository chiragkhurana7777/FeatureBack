package com.featureback.app.domain.models

/**
 * Classification of how a requested Android experience can be approached in non-root user space.
 */
enum class RestorationMethod(
    val label: String,
    val description: String,
) {
    ALTERNATIVE_APPLICATION(
        label = "Alternative Application",
        description = "An independently installed or user-selected app providing a comparable experience.",
    ),
    PUBLIC_API_RECREATION(
        label = "Public API Recreation",
        description = "Recreates selected functionality strictly using public Android SDK APIs.",
    ),
    REVERSIBLE_CONFIGURATION(
        label = "Reversible Configuration",
        description = "Optional app-level configuration isolated inside FeatureBack that can be rolled back.",
    ),
    UNSUPPORTED_SYSTEM_COMPONENT(
        label = "Unsupported System Component",
        description = "Requires privileged OEM or system-level access that cannot be modified safely without root.",
    ),
}
