package com.featureback.app.domain.models

/**
 * Tri-state / diagnostic availability classification that explicitly distinguishes
 * unsupported hardware or APIs from unavailable, restricted, or untested items.
 */
enum class CapabilityAvailability(val label: String) {
    SUPPORTED("Supported"),
    UNSUPPORTED("Unsupported"),
    UNAVAILABLE("Unavailable"),
    ACCESS_DENIED("Restricted"),
    NOT_TESTED("Not Tested"),
}
