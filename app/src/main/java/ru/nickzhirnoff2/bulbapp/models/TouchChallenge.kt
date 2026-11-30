package ru.nickzhirnoff2.bulbapp.models

import java.util.UUID
import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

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

        /** Offline deck for previews, in the app language. */
        fun fixed(): List<TouchChallenge> {
            val s = currentStrings()
            return listOf(
                TouchChallenge(type = CardType.DARE, text = s.mockCardDareDance, attachment = timer()),
                TouchChallenge(type = CardType.TRUTH, text = s.mockCardTruthVersion, attachment = timer()),
                TouchChallenge(
                    type = CardType.DARE,
                    text = s.mockCardDareRecreatePhoto,
                    attachment = ChallengeAttachment.Photo(ChallengeImage.Asset("challenge_1")),
                ),
                TouchChallenge(type = CardType.TRUTH, text = s.mockCardTruthCall, attachment = timer()),
                TouchChallenge(
                    type = CardType.DARE,
                    text = s.mockCardDareCopyPose,
                    attachment = ChallengeAttachment.Photo(ChallengeImage.Asset("challenge_2")),
                ),
                TouchChallenge(type = CardType.DARE, text = s.mockCardDareQuestions, attachment = timer()),
            )
        }
    }
}
