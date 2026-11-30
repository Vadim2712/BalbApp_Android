package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.models.CardType
import ru.nickzhirnoff2.bulbapp.ui.components.GooeyShape
import ru.nickzhirnoff2.bulbapp.ui.components.gooeyLayer
import ru.nickzhirnoff2.bulbapp.ui.components.rememberMultitouchState
import ru.nickzhirnoff2.bulbapp.ui.components.multitouch

/** Round timings of the touch game. */
private const val MINIMUM_PLAYERS = 2
private const val HOLD_MILLIS = 1500L
private const val COUNTDOWN_STEP_MILLIS = 1000L

/**
 * The multitouch game: everyone holds a finger on the screen, the gooey
 * circles fuse with the header and the timer button, the countdown picks a
 * random loser to take the challenge.
 */
@Composable
fun TouchGameScreen(deck: ChallengeDeck, onDismiss: () -> Unit) {
    val haptics = LocalHaptics.current
    val multitouch = rememberMultitouchState()
    var countdown by remember { mutableIntStateOf(0) }
    var winnerPointerId by remember { mutableStateOf<PointerId?>(null) }
    var previousFingerCount by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val circleRadius = with(density) { 50.dp.toPx() }
    val headerCornerRadius = with(density) { 32.dp.toPx() }

    // A soft tap for every new finger, same as the reference.
    LaunchedEffect(Unit) {
        snapshotFlowCompat { multitouch.circles.size }.collect { count ->
            if (count > previousFingerCount) {
                haptics.impact(ImpactStrength.MEDIUM, 0.5f)
            }
            previousFingerCount = count
        }
    }

    // The round: two fingers held for a moment, then 3-2-1, then a random
    // loser. Everything resets as soon as any finger lifts.
    LaunchedEffect(multitouch.circles.size, winnerPointerId) {
        val fingerCount = multitouch.circles.size
        if (fingerCount < MINIMUM_PLAYERS || winnerPointerId != null) {
            if (fingerCount == 0) {
                winnerPointerId = null
                countdown = 0
            }
            return@LaunchedEffect
        }
        delay(HOLD_MILLIS)
        if (multitouch.circles.size < MINIMUM_PLAYERS || winnerPointerId != null) return@LaunchedEffect

        haptics.impact(ImpactStrength.MEDIUM)
        countdown = 3
        while (countdown > 0) {
            delay(COUNTDOWN_STEP_MILLIS)
            if (multitouch.circles.size < MINIMUM_PLAYERS) {
                countdown = 0
                return@LaunchedEffect
            }
            countdown -= 1
            if (countdown > 0) haptics.impact(ImpactStrength.MEDIUM)
        }
        val ids = multitouch.circles.keys.toList()
        if (ids.isNotEmpty()) {
            winnerPointerId = ids.random()
            haptics.success()
        }
    }

    val winnerRadius by animateFloatAsState(
        targetValue = if (winnerPointerId != null) circleRadius * 1.68f else circleRadius,
        animationSpec = tween(500, easing = EaseOutBack),
        label = "winnerCircle",
    )

    ChallengeGameScreen(deck = deck, onDismiss = onDismiss) { context ->
        val palette = rememberGamePalette(deck.currentChallenge?.type ?: CardType.DARE)
        // Full-screen layers: touch coordinates and the chrome frames line up.
        Box(
            Modifier
                .fillMaxSize()
                .gooeyLayer(
                    shapes = { buildList {
                        context.headerRect?.let { rect ->
                            add(GooeyShape.RoundedPanel(rect, headerCornerRadius))
                        }
                        val attachment = context.attachmentRect
                        if (attachment != null && !context.isPhotoExpanded) {
                            add(
                                GooeyShape.RoundedPanel(
                                    attachment,
                                    attachment.height / 2f,
                                )
                            )
                        }
                        for (circle in multitouch.circles.values) {
                            val isWinner = circle.pointerId == winnerPointerId
                            add(
                                GooeyShape.Circle(
                                    center = circle.position,
                                    radius = if (isWinner) winnerRadius else circleRadius,
                                )
                            )
                        }
                    } },
                    color = palette.chrome,
                )
                .multitouch(multitouch)
        ) {
            if (countdown > 0) {
                Text(
                    countdown.toString(),
                    fontSize = 80.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.chrome.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

/** snapshotFlow without importing compose runtime at every call site. */
private fun <T> snapshotFlowCompat(block: () -> T) =
    androidx.compose.runtime.snapshotFlow(block)

/** Chromed color helper for the countdown text (kept for clarity). */
private fun chromeColor(color: Color, alpha: Float): Color = color.copy(alpha = alpha)
