package ru.nickzhirnoff2.bulbapp.models

import java.util.UUID
import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

/**
 * Truth-or-dare card (`CardResponse` / `FeedCard` in the API). Dates only
 * arrive in the "my cards" list, the game feed omits them.
 */
data class Card(
    val id: String = UUID.randomUUID().toString(),
    val type: CardType,
    val intensity: CardIntensity = CardIntensity.SAFE,
    val text: String,
    /** Signed MinIO link with a limited time-to-live. */
    val mediaUrl: String? = null,
    val createdAt: String? = null,
    /**
     * Backend moderation lifecycle: 1 not_requested, 2 pending, 3 approved,
     * 4 rejected. Null on the wire (old payload) — then intensity decides.
     */
    val moderationStatus: Int? = null,
) {
    /** Still under moderation: in games only the author sees it. */
    val isPendingModeration: Boolean
        get() = intensity == CardIntensity.PENDING

    companion object {
        /** Fixed deck for previews and the mock environment, in the app language. */
        fun mocks(): List<Card> {
            val s = currentStrings()
            return listOf(
                Card(type = CardType.DARE, text = s.mockCardDareDance),
                Card(type = CardType.TRUTH, text = s.mockCardTruthVersion),
                Card(type = CardType.TRUTH, intensity = CardIntensity.PENDING, text = s.mockCardTruthCall),
                Card(type = CardType.DARE, intensity = CardIntensity.WILD, text = s.mockCardDareQuestions),
                Card(
                    type = CardType.TRUTH,
                    intensity = CardIntensity.PENDING,
                    moderationStatus = 4,
                    text = s.mockCardTruthCall,
                ),
            )
        }
    }
}
