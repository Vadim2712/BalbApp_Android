package ru.nickzhirnoff2.bulbapp.data.service

import kotlinx.coroutines.delay
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguageHolder
import ru.nickzhirnoff2.bulbapp.data.api.ApiClient
import ru.nickzhirnoff2.bulbapp.data.api.ExplanationResultDto
import ru.nickzhirnoff2.bulbapp.data.api.ProfileDto
import ru.nickzhirnoff2.bulbapp.data.api.TestAnswerDto
import ru.nickzhirnoff2.bulbapp.data.api.TestAnswersRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.TestDto
import ru.nickzhirnoff2.bulbapp.data.api.TestResultDto
import ru.nickzhirnoff2.bulbapp.data.api.TestReviewDto
import ru.nickzhirnoff2.bulbapp.data.api.TestsPageDto
import ru.nickzhirnoff2.bulbapp.data.api.apiCall
import ru.nickzhirnoff2.bulbapp.data.api.toModel
import ru.nickzhirnoff2.bulbapp.models.ProfileAssessment
import ru.nickzhirnoff2.bulbapp.models.ProfileAxis
import ru.nickzhirnoff2.bulbapp.models.TestAnswer
import ru.nickzhirnoff2.bulbapp.models.TestDefinition
import ru.nickzhirnoff2.bulbapp.models.TestQuestion
import ru.nickzhirnoff2.bulbapp.models.TestResult
import ru.nickzhirnoff2.bulbapp.models.TestReview
import ru.nickzhirnoff2.bulbapp.models.TestReviewObservation
import ru.nickzhirnoff2.bulbapp.models.TestScaleScore
import ru.nickzhirnoff2.bulbapp.models.TestSummary
import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

/**
 * Tests service (`/api/v1/tests`): the catalog, a test to take, the
 * server-side scoring, the LLM review of an attempt and the cross-test
 * profile assessment. Browsing and scoring previews are public; submitting,
 * reviews and the profile require the session.
 */
interface TestsService {
    /** The catalog page in the app language; [query] filters by title. */
    suspend fun listTests(query: String? = null, limit: Int = 20, offset: Int = 0): List<TestSummary>

    suspend fun fetchTest(id: Long): TestDefinition

    /** Submits the answer sheet, returns the server-scored result. */
    suspend fun submitAnswers(testId: Long, testVersion: Int?, answers: List<TestAnswer>): TestResult

    /** The LLM breakdown of one saved attempt (limited, user-initiated). */
    suspend fun requestReview(attemptId: Long): TestReview

    /** Cross-test assessment: visible axes plus the saved AI narrative. */
    suspend fun fetchProfile(): ProfileAssessment

    /** Asks the backend to regenerate the profile narrative. */
    suspend fun refreshProfileExplanation(): ProfileAssessment

    /** Tells the profile pipeline the UI language changed. */
    suspend fun updateLanguage(locale: String)
}

private interface TestsApi {
    @GET("tests")
    suspend fun search(
        @Query("q") query: String? = null,
        @Query("locale") locale: String? = null,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
    ): TestsPageDto

    @GET("tests/{id}")
    suspend fun get(@Path("id") id: Long): TestDto

    @POST("tests/{id}/results")
    suspend fun submit(
        @Path("id") id: Long,
        @Query("locale") locale: String?,
        @Body body: TestAnswersRequestDto,
    ): TestResultDto

    @POST("tests/me/results/{attempt_id}/review")
    suspend fun review(
        @Path("attempt_id") attemptId: Long,
        @Query("locale") locale: String?,
    ): TestReviewDto

    @GET("tests/me/profile")
    suspend fun profile(): ProfileDto

    @POST("tests/me/profile/explanation")
    suspend fun regenerateExplanation(): ExplanationResultDto

    @PUT("tests/me/profile/language")
    suspend fun setLanguage(@Body body: LanguageBody)
}

@kotlinx.serialization.Serializable
private data class LanguageBody(val locale: String)

class LiveTestsService(api: ApiClient) : TestsService {

    private val api = api.createService(TestsApi::class.java)

    /** The in-app language, so the titles follow the profile switch. */
    private fun locale(): String = AppLanguageHolder.locale.language

    override suspend fun listTests(query: String?, limit: Int, offset: Int): List<TestSummary> {
        val page = apiCall { api.search(query = query, locale = locale(), limit = limit, offset = offset) }
        return page.tests.map { it.toModel() }
    }

    override suspend fun fetchTest(id: Long): TestDefinition {
        return apiCall { api.get(id).toModel() }
    }

    override suspend fun submitAnswers(testId: Long, testVersion: Int?, answers: List<TestAnswer>): TestResult {
        val body = TestAnswersRequestDto(
            testVersion = testVersion?.takeIf { it > 0 },
            answers = answers.map(TestAnswerDto::from),
        )
        return apiCall { api.submit(testId, locale(), body).toModel() }
    }

    override suspend fun requestReview(attemptId: Long): TestReview {
        val dto = apiCall { api.review(attemptId, locale()) }
        return TestReview(
            summary = dto.summary,
            observations = dto.observations.map { observation ->
                TestReviewObservation(
                    question = observation.question.orEmpty(),
                    agreement = observation.agreementHundredths / 100.0,
                    contrastQuestion = observation.contrast?.question.orEmpty(),
                    contrastAgreement = (observation.contrast?.agreementHundredths ?: 0) / 100.0,
                )
            },
        )
    }

    override suspend fun fetchProfile(): ProfileAssessment {
        val dto = apiCall { api.profile() }
        val narrative = dto.explanation?.paragraphs.orEmpty().map { it.text }
        return ProfileAssessment(
            axes = dto.axes.filter { it.visible }.map { axis ->
                ProfileAxis(
                    axis = axis.axis,
                    score = Math.round(axis.score.coerceIn(0.0, 100.0)).toInt(),
                    lowConfidence = axis.lowConfidence,
                )
            },
            analysisParagraphs = narrative,
            canRegenerate = dto.status != "insufficient_data",
        )
    }

    override suspend fun refreshProfileExplanation(): ProfileAssessment {
        val dto = apiCall { api.regenerateExplanation() }
        val insufficient = dto.source == "insufficient_data"
        val narrative = dto.text?.paragraphs.orEmpty().map { it.text }
        return ProfileAssessment(
            axes = emptyList(),
            analysisParagraphs = narrative,
            canRegenerate = !insufficient,
        )
    }

    override suspend fun updateLanguage(locale: String) {
        apiCall { api.setLanguage(LanguageBody(locale)) }
    }
}

/**
 * Mock for the offline environment: an empty catalog (the screen shows the
 * error state) and a locally-scored result that mirrors the server
 * normalization, so the live UI path is exercised without a backend.
 */
class MockTestsService(private val artificialDelayMs: Long = 300) : TestsService {

    override suspend fun listTests(query: String?, limit: Int, offset: Int): List<TestSummary> {
        delay(artificialDelayMs)
        // Demo cards so the catalog and the slider stay walkable offline.
        val demo = List(3) { index ->
            TestSummary(
                id = index + 1L,
                title = "${currentStrings().testsCatalogTitle} ${index + 1}",
                estimatedMinutes = 5,
            )
        }
        return demo.filter {
            query.isNullOrBlank() || it.title.contains(query, ignoreCase = true)
        }
    }

    override suspend fun fetchTest(id: Long): TestDefinition {
        delay(artificialDelayMs)
        return TestDefinition(id = 0, version = 0, title = "", questions = TestQuestion.mocks())
    }

    override suspend fun submitAnswers(testId: Long, testVersion: Int?, answers: List<TestAnswer>): TestResult {
        delay(artificialDelayMs)
        val score = if (answers.isEmpty()) 50
        else answers.sumOf { localScore(it.value).toDouble() }.toInt() / answers.size
        return TestResult(
            attemptId = 1,
            testTitle = "",
            completedAt = null,
            scores = currentStrings().scaleLabels.mapIndexed { index, title ->
                TestScaleScore(key = "scale$index", title = title, score = fakeBreakdown(score, index))
            },
        )
    }

    override suspend fun requestReview(attemptId: Long): TestReview {
        delay(artificialDelayMs)
        val s = currentStrings()
        return TestReview(
            summary = s.analysisText,
            observations = emptyList(),
        )
    }

    override suspend fun fetchProfile(): ProfileAssessment {
        delay(artificialDelayMs)
        val s = currentStrings()
        return ProfileAssessment(
            axes = s.scaleLabels.mapIndexed { index, title ->
                ProfileAxis(axis = title, score = fakeBreakdown(55, index))
            },
            analysisParagraphs = listOf(s.analysisText),
            canRegenerate = true,
        )
    }

    override suspend fun refreshProfileExplanation(): ProfileAssessment {
        delay(artificialDelayMs)
        return fetchProfile()
    }

    override suspend fun updateLanguage(locale: String) {
        delay(artificialDelayMs)
    }

    private fun localScore(value: Double): Int = (50.0 + value * 50.0).let { Math.round(it).toInt() }

    private fun fakeBreakdown(score: Int, index: Int): Int = when (index) {
        0 -> (score - 62).coerceIn(0, 100)
        1 -> score
        2 -> 0
        3 -> (score * 0.8f).toInt()
        else -> (score * 0.36f).toInt()
    }
}
