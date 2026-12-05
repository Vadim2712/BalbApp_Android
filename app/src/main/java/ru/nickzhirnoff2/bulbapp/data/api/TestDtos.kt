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
// server-side scoring. Wire shapes mirror the backend `dto` package.

// ---- Requests ----

@Serializable
data class TestAnswersRequestDto(val answers: List<TestAnswerDto>)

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
    @SerialName("image_url") val imageUrl: String? = null,
    val locale: String? = null,
) {
    fun toModel() = TestSummary(id = id, title = title)
}

@Serializable
data class TestDto(
    val id: Long,
    val version: Int = 0,
    val title: String,
    @SerialName("image_url") val imageUrl: String? = null,
    val locale: String? = null,
    val scales: List<TestScaleDto> = emptyList(),
    val questions: List<TestQuestionDto> = emptyList(),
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

/** The scored attempt; weights are never exposed, scores are server-computed. */
@Serializable
data class TestResultDto(
    @SerialName("attempt_id") val attemptId: Long,
    @SerialName("test_id") val testId: Long,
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
