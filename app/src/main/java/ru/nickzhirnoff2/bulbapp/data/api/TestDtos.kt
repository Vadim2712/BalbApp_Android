package ru.nickzhirnoff2.bulbapp.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.nickzhirnoff2.bulbapp.models.TestAnswer
import ru.nickzhirnoff2.bulbapp.models.TestDefinition
import ru.nickzhirnoff2.bulbapp.models.TestQuestion
import ru.nickzhirnoff2.bulbapp.models.TestResult
import ru.nickzhirnoff2.bulbapp.models.TestScaleScore
import ru.nickzhirnoff2.bulbapp.models.TestSummary

// Tests service (`/api/v1/tests`): the catalog, the definitions and the
// server-side scoring. Wire shapes mirror the backend `dto` package. The
// newer backend adds descriptions, categories, methodology and a preview —
// the client ignores what it does not render yet (`ignoreUnknownKeys`).

// ---- Requests ----

@Serializable
data class TestAnswersRequestDto(
    /** Pins the taken version; the backend falls back to the latest one. */
    @SerialName("test_version") val testVersion: Int? = null,
    val answers: List<TestAnswerDto>,
)

@Serializable
data class TestAnswerDto(
    @SerialName("question_id") val questionId: Long,
    /** The stick position from -1 (against) to +1 (supportive); 0 is neutral. */
    val value: Double,
) {
    companion object {
        fun from(answer: TestAnswer) = TestAnswerDto(answer.questionId, answer.value)
    }
}

// ---- Responses ----

@Serializable
data class TestsPageDto(
    val tests: List<TestSummaryDto> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class TestSummaryDto(
    val id: Long,
    val title: String,
    val description: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    val locale: String? = null,
) {
    fun toModel() = TestSummary(
        id = id,
        title = title,
        description = description,
        imageUrl = imageUrl,
        estimatedMinutes = estimatedMinutes,
    )
}

@Serializable
data class TestDto(
    val id: Long,
    val version: Int = 0,
    val title: String,
    val description: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    val locale: String? = null,
    val categories: List<TestCategoryDto> = emptyList(),
    val scales: List<TestScaleDto> = emptyList(),
    val questions: List<TestQuestionDto> = emptyList(),
)

@Serializable
data class TestCategoryDto(
    val id: Long,
    val title: String,
)

@Serializable
data class TestScaleDto(
    val key: String,
    val title: String,
)

@Serializable
data class TestQuestionDto(
    val id: Long,
    val position: Int = 0,
    val text: String,
)

/**
 * The scored attempt; weights are never exposed, scores are server-computed.
 * The new backend embeds a public preview (sources, methodology) — ignored
 * here until the UI grows into it.
 */
@Serializable
data class TestResultDto(
    @SerialName("attempt_id") val attemptId: Long = 0,
    @SerialName("test_id") val testId: Long = 0,
    @SerialName("test_version") val testVersion: Int = 0,
    @SerialName("test_title") val testTitle: String,
    val locale: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    val scores: List<TestScoreDto> = emptyList(),
)

@Serializable
data class TestScoreDto(
    val key: String,
    val title: String,
    /** Normalized 0..100 with 50 as the neutral point. */
    @SerialName("normalized_score") val normalizedScore: Double,
)

// ---- Mappers ----

/** Catalog order is the backend's; the questions come in position order. */
fun TestDto.toModel() = TestDefinition(
    id = id,
    version = version,
    title = title,
    description = description,
    estimatedMinutes = estimatedMinutes,
    categories = categories.map { it.title },
    questions = questions
        .sortedBy { it.position }
        .map { TestQuestion(id = it.id, text = it.text) },
)

fun TestResultDto.toModel() = TestResult(
    attemptId = attemptId,
    testTitle = testTitle,
    completedAt = completedAt,
    scores = scores.map { TestScaleScore(it.key, it.title, it.normalizedScore.roundToIntClamped()) },
)

private fun Double.roundToIntClamped(): Int = this.coerceIn(0.0, 100.0).let { Math.round(it).toInt() }

// ---- Profile assessment and AI review (tests service) ----

/** One profile axis of `GET /tests/me/profile`; only `visible` ones are shown. */
@Serializable
data class ProfileAxisDto(
    val axis: String,
    val score: Double = 0.0,
    val level: String? = null,
    val n: Int = 0,
    @SerialName("low_confidence") val lowConfidence: Boolean = false,
    val visible: Boolean = true,
)

/** Saved AI narrative: the profile screen shows the paragraph texts. */
@Serializable
data class NarrativeDto(val paragraphs: List<NarrativeParagraphDto> = emptyList())

@Serializable
data class NarrativeParagraphDto(val text: String)

@Serializable
data class ProfileDto(
    val status: String? = null,
    val axes: List<ProfileAxisDto> = emptyList(),
    val explanation: NarrativeDto? = null,
    @SerialName("pending_tests") val pendingTests: Int = 0,
)

/** `POST /tests/me/profile/explanation`: either a fresh text or not enough data. */
@Serializable
data class ExplanationResultDto(
    val source: String? = null,
    val text: NarrativeDto? = null,
)

/** `POST /tests/me/results/{attempt_id}/review`: the LLM breakdown of one test. */
@Serializable
data class TestReviewDto(
    val locale: String? = null,
    val summary: String = "",
    val observations: List<TestReviewObservationDto> = emptyList(),
)

@Serializable
data class TestReviewObservationDto(
    @SerialName("question_id") val questionId: Long = 0,
    val question: String? = null,
    @SerialName("agreement_hundredths") val agreementHundredths: Int = 0,
    val category: String? = null,
    val contrast: TestReviewContrastDto? = null,
)

@Serializable
data class TestReviewContrastDto(
    @SerialName("question_id") val questionId: Long = 0,
    val question: String? = null,
    @SerialName("agreement_hundredths") val agreementHundredths: Int = 0,
)
