package ru.nickzhirnoff2.bulbapp.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.nickzhirnoff2.bulbapp.models.Card
import ru.nickzhirnoff2.bulbapp.models.CardEvent
import ru.nickzhirnoff2.bulbapp.models.CardEventAction
import ru.nickzhirnoff2.bulbapp.models.CardIntensity
import ru.nickzhirnoff2.bulbapp.models.CardType
import ru.nickzhirnoff2.bulbapp.models.CardsPage
import ru.nickzhirnoff2.bulbapp.models.TruthOrDareBatch
import ru.nickzhirnoff2.bulbapp.models.UserProfile

// ---- Requests ----

@Serializable
data class EmailRequestDto(val email: String)

@Serializable
data class ConfirmRequestDto(val email: String, val code: String)

@Serializable
data class CompleteRequestDto(
    @SerialName("setup_token") val setupToken: String,
    val username: String,
    val password: String,
)

@Serializable
data class LoginRequestDto(val email: String, val password: String)

@Serializable
data class RefreshRequestDto(@SerialName("refresh_token") val refreshToken: String)

/** PATCH /me: every provided field is updated, omitted ones stay untouched. */
@Serializable
data class UpdateProfileRequestDto(
    val username: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("address_form") val addressForm: String? = null,
    @SerialName("avatar_index") val avatarIndex: Int? = null,
    @SerialName("background_index") val backgroundIndex: Int? = null,
)

@Serializable
data class StartSessionRequestDto(
    val type: Int? = null,
    val intensities: List<Int>,
    /** Mix the player's own cards into the deck, including unreviewed ones. */
    @SerialName("shuffle_your_cards") val shuffleYourCards: Boolean = true,
)

@Serializable
data class EventsRequestDto(val events: List<CardEventDto>)

// ---- Responses ----

@Serializable
data class TokensResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("is_new") val isNew: Boolean? = null,
)

@Serializable
data class SetupTokenResponseDto(
    @SerialName("setup_token") val setupToken: String,
    @SerialName("expires_in") val expiresIn: Int? = null,
)

@Serializable
data class MessageResponseDto(val message: String? = null)

@Serializable
data class UserResponseDto(
    val id: String,
    val username: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("address_form") val addressForm: String? = null,
    val email: String? = null,
    @SerialName("avatar_index") val avatarIndex: Int? = null,
    @SerialName("background_index") val backgroundIndex: Int? = null,
    @SerialName("is_verified") val isVerified: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toModel() = UserProfile(
        id = id,
        username = username,
        displayName = displayName,
        addressForm = addressForm,
        email = email,
        avatarIndex = avatarIndex ?: 1,
        backgroundIndex = backgroundIndex ?: 1,
        isVerified = isVerified ?: false,
        createdAt = createdAt,
    )
}

@Serializable
data class CardResponseDto(
    val id: String,
    val type: Int,
    val intensity: Int? = null,
    val text: String,
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("moderation_status") val moderationStatus: Int? = null,
) {
    fun toModel() = Card(
        id = id,
        type = CardType.from(type) ?: CardType.TRUTH,
        // Missing or unknown intensity counts as "under moderation".
        intensity = intensity?.let(CardIntensity::from) ?: CardIntensity.PENDING,
        text = text,
        mediaUrl = mediaUrl,
        createdAt = createdAt,
        moderationStatus = moderationStatus,
    )
}

@Serializable
data class TruthOrDareBatchDto(
    @SerialName("session_id") val sessionId: String? = null,
    val cards: List<CardResponseDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean,
) {
    fun toModel() = TruthOrDareBatch(
        // An empty deck arrives with an empty session id — no session then.
        sessionId = sessionId?.takeIf { it.isNotBlank() },
        cards = cards.map { it.toModel() },
        hasMore = hasMore,
    )
}

@Serializable
data class CardsPageDto(
    val cards: List<CardResponseDto> = emptyList(),
    val total: Int = 0,
) {
    fun toModel() = CardsPage(cards = cards.map { it.toModel() }, total = total)
}

@Serializable
data class CardEventDto(
    @SerialName("card_id") val cardId: String,
    val action: String,
    @SerialName("session_id") val sessionId: String? = null,
) {
    companion object {
        fun from(event: CardEvent) = CardEventDto(
            cardId = event.cardId.lowercase(),
            action = event.action.raw,
            sessionId = event.sessionId?.lowercase(),
        )
    }
}
