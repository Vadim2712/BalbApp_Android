package ru.nickzhirnoff2.bulbapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.models.Avatar
import ru.nickzhirnoff2.bulbapp.models.AvatarColor
import ru.nickzhirnoff2.bulbapp.models.AvatarIcon
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows

private fun AvatarIcon.drawableRes(): Int = when (this) {
    AvatarIcon.WALKER -> R.drawable.avatar_walker
    AvatarIcon.SURFBOARD -> R.drawable.avatar_surfboard
    AvatarIcon.ALIEN -> R.drawable.avatar_alien
    AvatarIcon.TEDDY -> R.drawable.avatar_teddy
    AvatarIcon.DAISY -> R.drawable.avatar_daisy
    AvatarIcon.MUSHROOM -> R.drawable.avatar_mushroom
    AvatarIcon.MANEKI -> R.drawable.avatar_maneki
}

private fun AvatarColor.composeColor(): Color = Color(this.hex)

/**
 * The round avatar: colored backdrop with the icon filling most of it,
 * inner volume shadows for the glossy look.
 */
@Composable
fun AvatarView(avatar: Avatar, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(avatar.color.composeColor())
            .glossyInnerShadows(cornerRadius = size / 2, depth = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(avatar.icon.drawableRes()),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size * 56f / 82f),
        )
    }
}
