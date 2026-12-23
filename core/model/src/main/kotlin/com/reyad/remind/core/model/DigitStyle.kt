package com.reyad.remind.core.model

/**
 * Display numeral system for digits shown in the UI and on game boards.
 * Canonical numeric values remain ASCII/numeric in storage and engines.
 * [storageKey] is persisted and must stay stable.
 */
public enum class DigitStyle(public val storageKey: String) {
    WESTERN("western"),
    EASTERN_ARABIC("eastern_arabic"),
    ;

    /** Maps ASCII digits '0'..'9' in [input] to the selected display numerals. */
    public fun format(input: String): String = when (this) {
        WESTERN -> input
        EASTERN_ARABIC -> buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') {
                    append(('٠'.code + (ch - '0')).toChar())
                } else {
                    append(ch)
                }
            }
        }
    }

    /** Formats a single integer using the selected display numerals. */
    public fun format(value: Int): String = format(value.toString())

    public companion object {
        /** Western digits by default for both Arabic and English locales (docs/09). */
        public val DEFAULT: DigitStyle = WESTERN

        /** Missing or unknown keys resolve to [DEFAULT]. */
        public fun fromStorageKey(key: String?): DigitStyle =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
