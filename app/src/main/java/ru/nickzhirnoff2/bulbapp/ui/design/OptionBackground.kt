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

private val GlowTight = Color(0xFF9A6ADB).copy(alpha = 0.95f)
private val GlowWide = StartAccent.copy(alpha = 0.6f)

/**
 * Background of selectable options on the start screen: plain fill, inner
 * volume shadows and, when selected, a purple inset glow. The strong variant
 * pushes the glow deeper into the shape, matching the tile styling.
 */
fun Modifier.optionBackground(
    fill: Color,
    cornerRadius: Dp,
    glow: OptionGlow = OptionGlow.None,
): Modifier = drawBehind {
    val r = cornerRadius.toPx()
    drawRoundRect(color = fill, cornerRadius = CornerRadius(r))

    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(0f, 0f, size.width, size.height),
                cornerRadius = CornerRadius(r),
            )
        )
    }

    if (glow != OptionGlow.None) {
        val tightFeather = 4.dp.toPx()
        val wideFeather = 45.dp.toPx()
        val tightSpread = if (glow == OptionGlow.Strong) 4.dp.toPx() else 0f
        val wideSpread = if (glow == OptionGlow.Strong) 10.dp.toPx() else 0f
        val radius = maxOf(size.width, size.height)

        clipPath(path) {
            // Wide soft halo.
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        GlowWide,
                    ),
                    center = center,
                    radius = radius,
                ),
                topLeft = androidx.compose.ui.geometry.Offset(-wideSpread, -wideSpread),
                size = Size(size.width + wideSpread * 2, size.height + wideSpread * 2),
                cornerRadius = CornerRadius(r + wideSpread),
                alpha = wideFeather / radius,
            )
            // Tight bright rim.
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        GlowTight,
                    ),
                    center = center,
                    radius = radius,
                ),
                topLeft = androidx.compose.ui.geometry.Offset(-tightSpread, -tightSpread),
                size = Size(size.width + tightSpread * 2, size.height + tightSpread * 2),
                cornerRadius = CornerRadius(r + tightSpread),
                alpha = tightFeather / radius,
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
            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - d),
            size = Size(size.width, d),
        )
    }
}
