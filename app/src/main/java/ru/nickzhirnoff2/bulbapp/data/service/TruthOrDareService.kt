package ru.nickzhirnoff2.bulbapp.data.service

import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import ru.nickzhirnoff2.bulbapp.data.api.ApiClient
import ru.nickzhirnoff2.bulbapp.data.api.CardEventDto
import ru.nickzhirnoff2.bulbapp.data.api.CardsPageDto
import ru.nickzhirnoff2.bulbapp.data.api.EventsRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.StartSessionRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.TruthOrDareBatchDto
import ru.nickzhirnoff2.bulbapp.data.api.apiCall
import ru.nickzhirnoff2.bulbapp.models.Card
import ru.nickzhirnoff2.bulbapp.models.CardEvent
import ru.nickzhirnoff2.bulbapp.models.CardImage
import ru.nickzhirnoff2.bulbapp.models.CardIntensity
import ru.nickzhirnoff2.bulbapp.models.CardLocale
import ru.nickzhirnoff2.bulbapp.models.CardType
import ru.nickzhirnoff2.bulbapp.models.CardsPage
import ru.nickzhirnoff2.bulbapp.models.TruthOrDareBatch
import ru.nickzhirnoff2.bulbapp.models.TouchChallenge
import ru.nickzhirnoff2.bulbapp.models.randomSessionId

/** Backend limits for cards. */
object CardLimits {
    const val TEXT_MIN = 3
    const val TEXT_MAX = 500
    /** How many events a single `POST /events` accepts. */
    const val EVENTS_PER_REQUEST = 100
    const val IMAGE_MAX_BYTES = 5 * 1024 * 1024
}

/** Truth-or-dare service (`/api/v1/tod`). */
interface TruthOrDareService {
    // Own cards
    suspend fun createCard(text: String, type: CardType, image: CardImage?, locale: CardLocale): Card
    /** Sends the card to moderation (status «на проверке»). */
    suspend fun submitCard(id: String)
    suspend fun myCards(limit: Int, offset: Int): CardsPage
    suspend fun deleteCard(id: String)

    // Game: the server assembles the deck and hands it out in portions
    suspend fun startSession(type: CardType?, intensities: List<CardIntensity>): TruthOrDareBatch
    suspend fun nextBatch(sessionId: String): TruthOrDareBatch
    suspend fun endSession(sessionId: String)
    suspend fun reportEvents(events: List<CardEvent>)
}

private interface TodApi {
    @Multipart
    @POST("tod/cards")
    suspend fun createCard(
        @Part("text") text: RequestBody,
        @Part("type") type: RequestBody,
        @Part("locale") locale: RequestBody,
        @Part("duration") duration: RequestBody,
        @Part image: MultipartBody.Part?,
    ): ru.nickzhirnoff2.bulbapp.data.api.CardResponseDto

    @GET("tod/cards")
    suspend fun myCards(@Query("limit") limit: Int, @Query("offset") offset: Int): CardsPageDto

    @POST("tod/cards/{id}/submit")
    suspend fun submitCard(@Path("id") id: String)

    @DELETE("tod/cards/{id}")
    suspend fun deleteCard(@Path("id") id: String)

    @POST("tod/sessions")
    suspend fun startSession(@Body body: StartSessionRequestDto): TruthOrDareBatchDto

    @GET("tod/sessions/{id}/next")
    suspend fun nextBatch(@Path("id") sessionId: String): TruthOrDareBatchDto

    @DELETE("tod/sessions/{id}")
    suspend fun endSession(@Path("id") sessionId: String)

    @POST("tod/events")
    suspend fun reportEvents(@Body body: EventsRequestDto)
}

class LiveTruthOrDareService(api: ApiClient) : TruthOrDareService {

    private val api = api.createService(TodApi::class.java)

    override suspend fun createCard(text: String, type: CardType, image: CardImage?, locale: CardLocale): Card {
        fun field(value: String) =
            RequestBody.create("text/plain".toMediaType(), value)

        val part = image?.let {
            MultipartBody.Part.createFormData(
                name = "image",
                filename = "card",
                body = RequestBody.create(it.mimeType.toMediaType(), it.data),
            )
        }
        val dto = apiCall {
            api.createCard(
                text = field(text),
                type = field(type.value.toString()),
                // Players write in the app language; the backend saves
                // anything else as English.
                locale = field(locale.raw),
                // The backend requires a timer duration (seconds) per card.
                duration = field(TouchChallenge.DEFAULT_TIMER_SECONDS.toString()),
                image = part,
            )
        }
        return dto.toModel()
    }

    override suspend fun submitCard(id: String) {
        apiCall { api.submitCard(id.lowercase()) }
    }

    override suspend fun myCards(limit: Int, offset: Int): CardsPage {
        return apiCall { api.myCards(limit, offset).toModel() }
    }

    override suspend fun deleteCard(id: String) {
        apiCall { api.deleteCard(id.lowercase()) }
    }

    override suspend fun startSession(type: CardType?, intensities: List<CardIntensity>): TruthOrDareBatch {
        val body = StartSessionRequestDto(
            type = type?.value,
            intensities = intensities.map { it.value },
        )
        return apiCall { api.startSession(body).toModel() }
    }

    override suspend fun nextBatch(sessionId: String): TruthOrDareBatch {
        return apiCall { api.nextBatch(sessionId.lowercase()).toModel() }
    }

    override suspend fun endSession(sessionId: String) {
        apiCall { api.endSession(sessionId.lowercase()) }
    }

    override suspend fun reportEvents(events: List<CardEvent>) {
        val dtos = events.map(CardEventDto::from)
        for (chunk in dtos.indices step CardLimits.EVENTS_PER_REQUEST) {
            val slice = dtos.subList(chunk, minOf(chunk + CardLimits.EVENTS_PER_REQUEST, dtos.size))
            apiCall { api.reportEvents(EventsRequestDto(slice)) }
        }
    }
}

/** Mock for previews and the offline environment: fixed cards, no network. */
class MockTruthOrDareService(private val artificialDelayMs: Long = 300) : TruthOrDareService {

    override suspend fun createCard(text: String, type: CardType, image: CardImage?, locale: CardLocale): Card {
        delay(artificialDelayMs)
        return Card(type = type, intensity = CardIntensity.PENDING, text = text)
    }

    override suspend fun submitCard(id: String) {
        delay(artificialDelayMs)
    }

    override suspend fun myCards(limit: Int, offset: Int): CardsPage {
        delay(artificialDelayMs)
        val mocks = Card.mocks()
        return CardsPage(cards = mocks, total = mocks.size)
    }

    override suspend fun deleteCard(id: String) {
        delay(artificialDelayMs)
    }

    override suspend fun startSession(type: CardType?, intensities: List<CardIntensity>): TruthOrDareBatch {
        delay(artificialDelayMs)
        val cards = Card.mocks().filter { type == null || it.type == type }
        return TruthOrDareBatch(sessionId = randomSessionId(), cards = cards, hasMore = false)
    }

    override suspend fun nextBatch(sessionId: String): TruthOrDareBatch {
        return TruthOrDareBatch(sessionId = sessionId, cards = emptyList(), hasMore = false)
    }

    override suspend fun endSession(sessionId: String) = Unit

    override suspend fun reportEvents(events: List<CardEvent>) = Unit
}
