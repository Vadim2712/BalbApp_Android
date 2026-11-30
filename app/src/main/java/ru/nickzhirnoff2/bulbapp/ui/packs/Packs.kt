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
import ru.nickzhirnoff2.bulbapp.ui.i18n.Strings
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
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

/** Offline packs while the packs API does not exist yet, in the app language. */
fun mockPacks(s: Strings): List<CommunityPack> = listOf(
    CommunityPack(
        title = s.packIcebreaker,
        author = "@balb.team",
        truths = s.packIcebreakerTruths,
        dares = s.packIcebreakerDares,
        cover = listOf(Color(0xFF8A5ACA), Color(0xFF5EA8F5)),
    ),
    CommunityPack(
        title = s.packMovie,
        author = "@filmbuffs",
        truths = s.packMovieTruths,
        dares = s.packMovieDares,
        cover = listOf(Color(0xFFE0995C), Color(0xFFDB3345)),
    ),
    CommunityPack(
        title = s.packDeep,
        author = "@late.dial",
        truths = s.packDeepTruths,
        dares = s.packDeepDares,
        cover = listOf(Color(0xFF14141A), Color(0xFF8A5ACA)),
    ),
    CommunityPack(
        title = s.packSpicy,
        author = "@after.dark",
        truths = s.packSpicyTruths,
        dares = s.packSpicyDares,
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
    val strings = bulbStrings()
    val packs = remember(strings) { mockPacks(strings) }
    Column(modifier) {
        Text(
            strings.communityPacks,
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
            items(packs.size) { index ->
                PackCard(pack = packs[index], onClick = { onPlay(packs[index]) })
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
                    bulbStrings().cardsCount(pack.size),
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
                contentDescription = bulbStrings().play,
                tint = Color.White,
                modifier = Modifier
                    .size(34.dp)
                    .background(Color.Black.copy(alpha = 0.28f), CircleShape)
                    .padding(8.dp),
            )
        }
    }
}
