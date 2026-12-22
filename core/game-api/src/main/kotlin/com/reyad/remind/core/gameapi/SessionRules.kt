package com.reyad.remind.core.gameapi

public enum class CheckPolicy { SOLUTION, RULES, OFF }

/** Rules frozen when a session is created. Later settings changes never affect it. */
public data class SessionRules(
    val modeId: String,
    val checkPolicy: CheckPolicy,
    /** Null means unlimited mistakes. */
    val mistakeLimit: Int?,
    val autoCleanNotes: Boolean,
    val hintsAllowed: Boolean,
) {
    init {
        require(modeId.isNotBlank()) { "modeId is blank" }
        require(mistakeLimit == null || mistakeLimit > 0) { "mistakeLimit must be positive: $mistakeLimit" }
        require(mistakeLimit == null || checkPolicy != CheckPolicy.OFF) {
            "A mistake limit needs a check policy"
        }
    }
}
