package ru.nickzhirnoff2.bulbapp.data.service

import kotlinx.coroutines.delay
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguageHolder
import ru.nickzhirnoff2.bulbapp.data.api.ApiClient
import ru.nickzhirnoff2.bulbapp.data.api.TestAnswerDto
import ru.nickzhirnoff2.bulbapp.data.api.TestAnswersRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.TestDto
import ru.nickzhirnoff2.bulbapp.data.api.TestResultDto
import ru.nickzhirnoff2.bulbapp.data.api.TestsPageDto
import ru.nickzhirnoff2.bulbapp.data.api.apiCall
import ru.nickzhirnoff2.bulbapp.data.api.toModel
import ru.nickzhirnoff2.bulbapp.models.TestAnswer
import ru.nickzhirnoff2.bulbapp.models.TestDefinition
import ru.nickzhirnoff2.bulbapp.models.TestQuestion
import ru.nickzhirnoff2.bulbapp.models.TestResult
import ru.nickzhirnoff2.bulbapp.models.TestScaleScore
import ru.nickzhirnoff2.bulbapp.models.TestSummary
import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

/**
 * Tests service (`/api/v1/tests`): the catalog, a test to take and the
 * server-side scoring. Browsing is public; submitting requires the session.
 */
interface TestsService {
    /** The catalog page in the app language; used to pick the default test. */
    suspend fun listTests(limit: Int = 10, offset: Int = 0): List<TestSummary>

    suspend fun fetchTest(id: Long): TestDefinition

    /** Submits the answer sheet, returns the server-scored result. */
    suspend fun submitAnswers(testId: Long, testVersion: Int?, answers: List<TestAnswer>): TestResult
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
    suspend fun submit(@Path("id") id: Long, @Body body: TestAnswersRequestDto): TestResultDto
}

class LiveTestsService(api: ApiClient) : TestsService {

    private val api = api.createService(TestsApi::class.java)

    /** The in-app language, so the titles follow the profile switch. */
    private fun locale(): String = AppLanguageHolder.locale.language

    override suspend fun listTests(limit: Int, offset: Int): List<TestSummary> {
        val page = apiCall { api.search(locale = locale(), limit = limit, offset = offset) }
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
        return apiCall { api.submit(testId, body).toModel() }
    }
}

/**
 * Mock for the offline environment: an empty catalog (the screen falls back
 * to the bundled statements) and a locally-scored result that mirrors the
 * server normalization, so the live UI path is exercised without a backend.
 */
class MockTestsService(private val artificialDelayMs: Long = 300) : TestsService {

    override suspend fun listTests(limit: Int, offset: Int): List<TestSummary> {
        delay(artificialDelayMs)
        return emptyList()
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
            attemptId = 0,
            testTitle = "",
            completedAt = null,
            scores = currentStrings().scaleLabels.mapIndexed { index, title ->
                TestScaleScore(key = "scale$index", title = title, score = fakeBreakdown(score, index))
            },
        )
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
