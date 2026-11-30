package ru.nickzhirnoff2.bulbapp.ui.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent

/** Selection glow strength for start-screen options. */
enum class OptionGlow {
    /** No glow, plain fill with volume. */
    None,

    /** Narrow purple inset glow used by Truth/Dare rows and Safe/Wild pills. */
    Soft,

    /** Wider inset glow used by the Touch/Spin tiles. */
    Strong,
}

private val GlowTight = Color(0xFF9A6ADB)
private val GlowWide = StartAccent.copy(alpha = 0.55f)

/** Accent wash laid over the selected surface. */
private val SelectedTint = StartAccent.copy(alpha = 0.16f)

/**
 * Background of selectable options on the start screen: plain fill, inner
 * volume shadows and, when selected, an unmistakable accent state — a violet
 * halo bleeding past the edges, a light accent wash on the surface and a
 * bright rim along the edge, so the choice reads in both themes. [glowStrength]
 * animates 0..1 for the appear/disappear transition.
 */
fun Modifier.optionBackground(
    fill: Color,
    cornerRadius: Dp,
    glow: OptionGlow = OptionGlow.None,
    glowStrength: Float = 1f,
): Modifier = drawBehind {
    val r = cornerRadius.toPx()
    val strength = glowStrength.coerceIn(0f, 1f)
    val selected = glow != OptionGlow.None && strength > 0f

    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(0f, 0f, size.width, size.height),
                cornerRadius = CornerRadius(r),
            )
        )
    }

    if (selected) {
        // Outer halo drawn first: the fill covers its center, the bleed
        // around the edges stays visible on any backdrop.
        val haloSpread = if (glow == OptionGlow.Strong) 5.dp.toPx() else 2.5.dp.toPx()
        val haloAlpha = if (glow == OptionGlow.Strong) 0.9f else 0.65f
        drawRoundRect(
            color = GlowWide.copy(alpha = GlowWide.alpha * haloAlpha * strength),
            topLeft = Offset(-haloSpread, -haloSpread),
            size = Size(size.width + haloSpread * 2, size.height + haloSpread * 2),
            cornerRadius = CornerRadius(r + haloSpread),
        )
    }

    drawRoundRect(color = fill, cornerRadius = CornerRadius(r))

    if (selected) {
        clipPath(path) {
            // Accent wash so the selected surface itself changes color.
            drawRoundRect(
                color = SelectedTint.copy(alpha = SelectedTint.alpha * strength),
                cornerRadius = CornerRadius(r),
            )
            // Bright rim just inside the edge.
            drawRoundRect(
                color = GlowTight.copy(alpha = 0.95f * strength),
                cornerRadius = CornerRadius(r),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }

    // Volume on top of everything, same as the design stacks it.
    val d = 3.dp.toPx()
    clipPath(path) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.4f), Color.Transparent),
                startY = 0f,
                endY = d,
            ),
            size = Size(size.width, d),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f)),
                startY = size.height - d,
                endY = size.height,
            ),
            topLeft = Offset(0f, size.height - d),
            size = Size(size.width, d),
        )
    }
}
