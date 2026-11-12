package ru.nickzhirnoff2.bulbapp.models

import java.util.UUID

/** Challenge picture: from app assets (previews) or a backend link. */
sealed interface ChallengeImage {
    data class Asset(val name: String) : ChallengeImage
    data class Remote(val url: String) : ChallengeImage
}

/** What is shown under the challenge text — a timer or a photo. */
sealed interface ChallengeAttachment {
    data class Timer(val seconds: Int) : ChallengeAttachment
    data class Photo(val image: ChallengeImage) : ChallengeAttachment
}

/**
 * A challenge in the game: the task text plus the attachment under it.
 */
data class TouchChallenge(
    val id: String = UUID.randomUUID().toString(),
    val type: CardType,
    val text: String,
    val attachment: ChallengeAttachment,
) {
    companion object {
        const val DEFAULT_TIMER_SECONDS = 30

        private fun timer(seconds: Int = DEFAULT_TIMER_SECONDS) =
            ChallengeAttachment.Timer(seconds)

        /** Cards with a picture show the photo, cards without one get a timer. */
        fun fromCard(card: Card): TouchChallenge = TouchChallenge(
            id = card.id,
            type = card.type,
            text = card.text,
            attachment = card.mediaUrl
                ?.let { ChallengeAttachment.Photo(ChallengeImage.Remote(it)) }
                ?: timer(),
        )

        /** Offline deck for previews. */
        val fixed: List<TouchChallenge> = listOf(
            TouchChallenge(
                type = CardType.DARE,
                text = "Dance like trump 30 seconds",
                attachment = timer(),
            ),
            TouchChallenge(
                type = CardType.TRUTH,
                text = "What's a version of yourself you quietly gave up on, " +
                    "and do you actually miss that person or are you relieved they're gone?",
                attachment = timer(),
            ),
            TouchChallenge(
                type = CardType.DARE,
                text = "Recreate this photo with the person to your left",
                attachment = ChallengeAttachment.Photo(ChallengeImage.Asset("challenge_1")),
            ),
            TouchChallenge(
                type = CardType.TRUTH,
                text = "Who in this room would you call at 3 a.m. and why?",
                attachment = timer(),
            ),
            TouchChallenge(
                type = CardType.DARE,
                text = "Copy this pose and hold it until your next turn",
                attachment = ChallengeAttachment.Photo(ChallengeImage.Asset("challenge_2")),
            ),
            TouchChallenge(
                type = CardType.DARE,
                text = "Talk only in questions for 30 seconds",
                attachment = timer(),
            ),
        )
    }
}
