package ru.nickzhirnoff2.bulbapp.ui.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Figma-style inner shadows: a light edge fading in along the top and a soft
 * dark edge along the bottom, both spanning [depth]. The reference design
 * blurs these edges by a couple of pixels; at such small depths a linear
 * falloff is visually equivalent.
 */
fun Modifier.glossyInnerShadows(
    cornerRadius: Dp,
    depth: Dp = 3.dp,
    topColor: Color = Color.White.copy(alpha = 0.4f),
    bottomColor: Color = Color.Black.copy(alpha = 0.25f),
): Modifier = drawBehind {
    val d = depth.toPx()
    if (d <= 0f || size.width <= 0f || size.height <= 0f) return@drawBehind
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(0f, 0f, size.width, size.height),
                cornerRadius = CornerRadius(cornerRadius.toPx()),
            )
        )
    }
    clipPath(path) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, Color.Transparent),
                startY = 0f,
                endY = d,
            ),
            topLeft = androidx.compose.ui.geometry.Offset.Zero,
            size = Size(size.width, d),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, bottomColor),
                startY = size.height - d,
                endY = size.height,
            ),
            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - d),
            size = Size(size.width, d),
        )
    }
}

/**
 * The subtle outer shadow used by buttons and cards: black at 10% alpha,
 * small radius, shifted down a couple of points.
 */
fun Modifier.softDropShadow(
    cornerRadius: Dp,
    alpha: Float = 0.1f,
    offsetY: Dp = 2.dp,
    blur: Dp = 4.dp,
): Modifier = drawBehind {
    val r = cornerRadius.toPx()
    val spread = blur.toPx()
    val dy = offsetY.toPx()
    val shadowColor = Color.Black.copy(alpha = alpha)
    // Three stacked translucent layers approximate the blurred edge.
    for (i in 0..2) {
        val inflate = spread * (i + 1) / 3f
        drawRoundRect(
            color = shadowColor.copy(alpha = shadowColor.alpha / 3f),
            topLeft = androidx.compose.ui.geometry.Offset(inflate / 2f, dy + inflate / 2f),
            size = Size(
                width = size.width + spread - inflate,
                height = size.height + spread - inflate,
            ),
            cornerRadius = CornerRadius(r + inflate / 2f),
        )
    }
}
