package ru.nickzhirnoff2.bulbapp.ui.packs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.models.Card
import ru.nickzhirnoff2.bulbapp.models.CardIntensity
import ru.nickzhirnoff2.bulbapp.models.CardType
import ru.nickzhirnoff2.bulbapp.models.TouchChallenge
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

/** A community card pack: cover gradient, author and the card counts. */
data class CommunityPack(
    val title: String,
    val author: String,
    val truths: List<String>,
    val dares: List<String>,
    val cover: List<Color>,
) {
    val size: Int get() = truths.size + dares.size
}

/** Offline packs while the packs API does not exist yet. */
val mockPacks: List<CommunityPack> = listOf(
    CommunityPack(
        title = "Icebreaker",
        author = "@balb.team",
        truths = listOf(
            "What's a version of yourself you quietly gave up on?",
            "Who in this room would you call at 3 a.m. and why?",
            "What was the best compliment you ever received?",
        ),
        dares = listOf(
            "Talk only in questions for 30 seconds",
            "Recreate the profile photo of the person to your left",
        ),
        cover = listOf(Color(0xFF8A5ACA), Color(0xFF5EA8F5)),
    ),
    CommunityPack(
        title = "Movie night",
        author = "@filmbuffs",
        truths = listOf(
            "Which character would you betray the group for?",
            "What movie ending would you rewrite?",
        ),
        dares = listOf(
            "Impersonate a famous actor until someone names them",
            "Give an Oscar speech for the snack you're holding",
        ),
        cover = listOf(Color(0xFFE0995C), Color(0xFFDB3345)),
    ),
    CommunityPack(
        title = "Deep talks",
        author = "@late.dial",
        truths = listOf(
            "Do you actually miss that person or are you relieved they're gone?",
            "What advice would you give yourself five years ago?",
            "When did you last change your mind about something big?",
        ),
        dares = listOf(
            "Share the last voice message you sent",
        ),
        cover = listOf(Color(0xFF14141A), Color(0xFF8A5ACA)),
    ),
    CommunityPack(
        title = "Spicy",
        author = "@after.dark",
        truths = listOf(
            "What's the boldest message you've ever sent?",
        ),
        dares = listOf(
            "Whisper something to the person on your right",
            "Hold eye contact for a full minute",
        ),
        cover = listOf(Color(0xFFDB3345), Color(0xFF8A5ACA)),
    ),
)

/** Builds an offline deck out of a pack. */
fun CommunityPack.toDeckChallenges(): List<TouchChallenge> =
    truths.map {
        TouchChallenge(
            type = CardType.TRUTH,
            text = it,
            attachment = ru.nickzhirnoff2.bulbapp.models.ChallengeAttachment.Timer(TouchChallenge.DEFAULT_TIMER_SECONDS),
        )
    } + dares.map {
        TouchChallenge(
            type = CardType.DARE,
            text = it,
            attachment = ru.nickzhirnoff2.bulbapp.models.ChallengeAttachment.Timer(TouchChallenge.DEFAULT_TIMER_SECONDS),
        )
    }

/** The "Community packs" rail on the home screen. */
@Composable
fun PacksRail(
    onPlay: (CommunityPack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = bulbColors()
    Column(modifier) {
        Text(
            "Community packs",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            modifier = Modifier.padding(horizontal = 30.dp),
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 30.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            items(mockPacks.size) { index ->
                PackCard(pack = mockPacks[index], onClick = { onPlay(mockPacks[index]) })
            }
        }
    }
}

/** A pack cover card: the gradient, the title, the author and the size chip. */
@Composable
private fun PackCard(pack: CommunityPack, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .width(230.dp)
            .softDropShadow(cornerRadius = 28.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(pack.cover))
            .glossyInnerShadows(cornerRadius = 28.dp, depth = 3.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .height(150.dp)
            .padding(18.dp)
    ) {
        Column(Modifier.align(Alignment.TopStart)) {
            Text(
                pack.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                pack.author,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.75f),
            )
        }

        Row(
            Modifier.align(Alignment.BottomStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .background(Color.Black.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "${pack.size} cards",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .background(Color.Black.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "${pack.truths.size} / ${pack.dares.size}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                painterResource(R.drawable.ic_play),
                contentDescription = "Play",
                tint = Color.White,
                modifier = Modifier
                    .size(34.dp)
                    .background(Color.Black.copy(alpha = 0.28f), CircleShape)
                    .padding(8.dp),
            )
        }
    }
}
