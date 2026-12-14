package ru.nickzhirnoff2.bulbapp.models

/** A test from the backend catalog, ready to be taken. */
data class TestDefinition(
    val id: Long,
    val version: Int,
    val title: String,
    val description: String? = null,
    val estimatedMinutes: Int? = null,
    /** Localized category titles, in the backend's order. */
    val categories: List<String> = emptyList(),
    val questions: List<TestQuestion>,
)

/** One row of the catalog search. */
data class TestSummary(
    val id: Long,
    val title: String,
    val description: String? = null,
    /** Presigned production URL; loads as-is through Coil. */
    val imageUrl: String? = null,
    val estimatedMinutes: Int? = null,
)

/** An answer to submit: the slider position from -1 (disagree) to +1 (agree). */
data class TestAnswer(
    val questionId: Long,
    val value: Double,
)

/** One scale of the scored attempt; [score] is normalized 0..100, 50 = neutral. */
data class TestScaleScore(
    val key: String,
    val title: String,
    val score: Int,
)

/** The server-scored attempt. */
data class TestResult(
    val attemptId: Long,
    val testTitle: String,
    val completedAt: String?,
    val scores: List<TestScaleScore>,
) {
    /** The average across the scales, 0..100 with 50 as the neutral point. */
    val overall: Int
        get() = if (scores.isEmpty()) 50 else scores.sumOf { it.score } / scores.size
}

/** One memorable answer the LLM picked out of the attempt. */
data class TestReviewObservation(
    val question: String,
    val agreement: Double,
    val contrastQuestion: String,
    val contrastAgreement: Double,
)

/** The LLM breakdown of one attempt: a short summary plus notable answers. */
data class TestReview(
    val summary: String,
    val observations: List<TestReviewObservation>,
)

/** One cross-test axis of the profile assessment, 0..100. */
data class ProfileAxis(
    val axis: String,
    val score: Int,
    val lowConfidence: Boolean = false,
)

/** The psychological assessment shown on the profile screen. */
data class ProfileAssessment(
    val axes: List<ProfileAxis>,
    /** The saved AI narrative paragraphs; empty until generated. */
    val analysisParagraphs: List<String>,
    /** False when the backend says there is not enough data yet. */
    val canRegenerate: Boolean = true,
)
