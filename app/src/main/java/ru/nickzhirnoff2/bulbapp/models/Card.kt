package ru.nickzhirnoff2.bulbapp.models

import java.util.UUID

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
) {
    /** Still under moderation: in games only the author sees it. */
    val isPendingModeration: Boolean
        get() = intensity == CardIntensity.PENDING

    companion object {
        /** Fixed deck for previews and the mock environment. */
        val mocks: List<Card> = listOf(
            Card(type = CardType.DARE, text = "Dance like trump 30 seconds"),
            Card(
                type = CardType.TRUTH,
                text = "What's a version of yourself you quietly gave up on, " +
                    "and do you actually miss that person or are you relieved they're gone?"
            ),
            Card(
                type = CardType.TRUTH,
                intensity = CardIntensity.PENDING,
                text = "Who in this room would you call at 3 a.m. and why?"
            ),
            Card(
                type = CardType.DARE,
                intensity = CardIntensity.WILD,
                text = "Talk only in questions for 30 seconds"
            ),
        )
    }
}
