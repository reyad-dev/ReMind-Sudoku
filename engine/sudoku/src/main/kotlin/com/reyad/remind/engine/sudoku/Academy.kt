package com.reyad.remind.engine.sudoku

/**
 * Academy lesson schema and practice record model (M3-01, docs/05 & docs/08).
 * Each enabled technique maps to localized string keys (`explanationKey`) and structured practice items.
 */
public data class AcademyLesson(
    val technique: Technique,
    val titleKey: String = "${technique.explanationKey}_title",
    val summaryKey: String = "${technique.explanationKey}_summary",
    val difficulty: Difficulty = technique.difficultyTier,
    val requiredPracticeCount: Int = DEFAULT_PRACTICE_COUNT,
) {
    public companion object {
        public const val DEFAULT_PRACTICE_COUNT: Int = 3

        /** Generates canonical lesson descriptors for every enabled technique in priority order. */
        public fun allLessons(): List<AcademyLesson> = Technique.entries.map { AcademyLesson(it) }
    }
}

public data class AcademyPracticeRecord(
    val techniqueId: String,
    val completedExamples: Int,
    val lastPracticedAt: Long,
) {
    public fun isMastered(required: Int = AcademyLesson.DEFAULT_PRACTICE_COUNT): Boolean =
        completedExamples >= required
}
