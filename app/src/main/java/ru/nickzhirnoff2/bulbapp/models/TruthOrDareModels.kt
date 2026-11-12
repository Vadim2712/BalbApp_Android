package ru.nickzhirnoff2.bulbapp.models

import java.util.UUID

/**
 * A portion of cards from a game session. `hasMore == false` — the deck is over.
 */
data class TruthOrDareBatch(
    /** An empty deck arrives with `session_id: ""` — there is no session then. */
    val sessionId: String?,
    val cards: List<Card> = emptyList(),
    val hasMore: Boolean,
)

data class CardsPage(
    val cards: List<Card>,
    val total: Int,
)

/** What a player did with a card — the backend rates cards by these events. */
enum class CardEventAction(val raw: String) {
    PLAY("play"),
    SKIP("skip"),
}

data class CardEvent(
    val cardId: String,
    val action: CardEventAction,
    val sessionId: String?,
)

/** Picture to attach to a card; the backend takes JPEG, PNG and WebP up to 5 MB. */
class CardImage(
    val data: ByteArray,
    val mimeType: String,
) {
    companion object {
        const val MAX_SIZE: Int = 5 * 1024 * 1024
    }
}

/** Session id for mocks and tests. */
fun randomSessionId(): String = UUID.randomUUID().toString()
