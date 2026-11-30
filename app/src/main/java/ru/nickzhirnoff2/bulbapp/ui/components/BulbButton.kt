package ru.nickzhirnoff2.bulbapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.pressScale
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.Type

/**
 * The violet capsule call-to-action ("Continue", "start", "publish"): filled
 * accent, inner volume shadows, a soft drop shadow and a spinner while the
 * request is in flight.
 */
@Composable
fun BulbButton(
    title: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    isLoading: Boolean = false,
    height: Dp = 56.dp,
    iconRes: Int? = null,
    container: Color = StartAccent,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val radius = height / 2
    Box(
        modifier = modifier
            .pressScale(interactionSource = interaction)
            .alpha(if (enabled || isLoading) 1f else 0.45f)
            .softDropShadow(cornerRadius = radius, alpha = 0.15f, offsetY = 4.dp, blur = 7.5.dp)
            .background(container, CircleShape)
            .glossyInnerShadows(cornerRadius = radius, depth = 4.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !isLoading,
                onClick = onClick,
            )
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (iconRes != null) {
                    Icon(
                        painterResource(iconRes),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(title, style = Type.capsuleButton, color = Color.White, maxLines = 1)
            }
        }
    }
}
