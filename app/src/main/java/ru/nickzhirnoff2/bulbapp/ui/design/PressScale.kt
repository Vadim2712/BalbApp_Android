package ru.nickzhirnoff2.bulbapp.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Press feedback used across the app: the whole control shrinks to
 * [pressedScale] while touched and springs back on release.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Convenience overload for pressables that own their interaction source. */
fun Modifier.rememberPressScale(pressedScale: Float = 0.97f): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    pressScale(source, pressedScale)
}

/**
 * Consumes taps that land on the overlay itself, so they never fall through
 * to the screen underneath (full-screen covers must trap the empty space).
 */
fun Modifier.blockOverflowTaps(): Modifier = composed {
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
    ) { /* just swallow */ }
}
