package com.reyad.remind.core.model

/**
 * Interface language. [storageKey] is persisted and must stay stable.
 * [localeTag] is null when the device language decides.
 */
public enum class AppLanguage(public val storageKey: String, public val localeTag: String?) {
    /** `nu-latn` keeps formatted numbers in ASCII digits, so [DigitStyle] alone decides how digits look. */
    ARABIC("ar", "ar-u-nu-latn"),
    ENGLISH("en", "en"),
    SYSTEM("system", null),
    ;

    public companion object {
        /** Arabic on first run, whatever the device language is (ADR-006). */
        public val DEFAULT: AppLanguage = ARABIC

        /** Missing or unknown keys resolve to [DEFAULT]. */
        public fun fromStorageKey(key: String?): AppLanguage =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
