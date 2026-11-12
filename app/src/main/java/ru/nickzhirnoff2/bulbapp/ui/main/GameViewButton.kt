package ru.nickzhirnoff2.bulbapp.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.pressScale
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.theme.BackgroundButCateg
import ru.nickzhirnoff2.bulbapp.ui.theme.TextPrimary

/** A game category tile with the artwork floating at its mockup position. */
@Composable
fun GameViewButton(
    title: String,
    imageRes: Int,
    // Artwork placement from the mockup, relative to the 170pt reference card.
    imageOffsetX: Dp,
    imageOffsetY: Dp,
    imageRotation: Float,
    imageSize: Dp,
    mirrorHorizontally: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(32.dp)

    Box(
        modifier
            .aspectRatio(170f / 145f)
            .softDropShadow(cornerRadius = 32.dp)
            .clip(shape)
            .background(BackgroundButCateg)
            .glossyInnerShadows(cornerRadius = 32.dp, depth = 3.dp)
            .pressScale(interactionSource = interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(18.dp),
        )
        Image(
            painterResource(imageRes),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = imageOffsetX, y = imageOffsetY)
                .graphicsLayer {
                    rotationZ = imageRotation
                    scaleX = if (mirrorHorizontally) -1f else 1f
                }
                .size(imageSize),
        )
    }
}
