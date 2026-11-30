package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics

import kotlin.math.abs
import kotlin.math.exp
import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

/** How many degrees the bottle turns per dragged pixel. */
private const val DRAG_SENSITIVITY = 0.45f

/** Friction of the free spin: velocity multiplies by exp(-DECAY * dt). */
private const val DECAY = 1.9f

/** The spin keeps going until the velocity drops below this (deg/s). */
private const val STOP_VELOCITY = 60f

/**
 * Spin the bottle. The bottle follows the finger while it is dragged and, on
 * release, keeps spinning with the swipe impulse slowing down naturally.
 */
@Composable
fun SpinGameScreen(deck: ChallengeDeck, onDismiss: () -> Unit) {
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var rotation by remember { mutableFloatStateOf(0f) }
    var isDecaying by remember { mutableStateOf(false) }

    ChallengeGameScreen(deck = deck, onDismiss = onDismiss) { _ ->
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragTotalX = 0f
                    // Swipe samples to estimate the release velocity.
                    var samples = mutableListOf<Pair<Long, Float>>()

                    detectDragGestures(
                        onDragStart = { _ ->
                            if (isDecaying) return@detectDragGestures
                            dragTotalX = 0f
                            samples = mutableListOf(System.nanoTime() to 0f)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (isDecaying) return@detectDragGestures
                            dragTotalX += dragAmount.x
                            rotation += dragAmount.x * DRAG_SENSITIVITY
                            samples += System.nanoTime() to dragTotalX
                            // Keep roughly the last 120 ms of the swipe.
                            val cutoff = System.nanoTime() - 120_000_000L
                            samples.removeAll { it.first < cutoff }
                        },
                        onDragEnd = {
                            if (isDecaying) return@detectDragGestures
                            val velocityPxPerSec = releaseVelocityPxPerSec(samples, dragTotalX)
                            var velocityDegPerSec = velocityPxPerSec * DRAG_SENSITIVITY
                            // A sluggish swipe still deserves a proper spin.
                            if (abs(velocityDegPerSec) < 420f) {
                                velocityDegPerSec =
                                    if (velocityDegPerSec >= 0f || velocityPxPerSec == 0f) 420f else -420f
                            }
                            velocityDegPerSec = velocityDegPerSec.coerceIn(-3600f, 3600f)

                            isDecaying = true
                            if (abs(velocityDegPerSec) > 700f) {
                                haptics.impact(ImpactStrength.MEDIUM)
                            }
                            scope.launch {
                                var lastNanos = 0L
                                while (abs(velocityDegPerSec) > STOP_VELOCITY) {
                                    withFrameNanos { nanos ->
                                        val dt = if (lastNanos == 0L) 0f
                                        else ((nanos - lastNanos) / 1_000_000_000f).coerceAtMost(1f / 30f)
                                        rotation += velocityDegPerSec * dt
                                        velocityDegPerSec *= exp(-DECAY * dt)
                                        lastNanos = nanos
                                    }
                                }
                                isDecaying = false
                                haptics.success()
                            }
                        },
                        onDragCancel = { dragTotalX = 0f; samples.clear() },
                    )
                }
        ) {
            Image(
                painterResource(R.drawable.bottle),
                contentDescription = currentStrings().bottle,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(420.dp)
                    .align(Alignment.Center)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

/** Pixels per second of the swipe over the last ~120 ms of samples. */
private fun releaseVelocityPxPerSec(
    samples: List<Pair<Long, Float>>,
    totalX: Float,
): Float {
    if (samples.size < 2) return 0f
    val last = samples.last()
    val cutoff = last.first - 120_000_000L
    val reference = samples.lastOrNull { it.first <= cutoff } ?: samples.first()
    val dtSeconds = (last.first - reference.first) / 1_000_000_000f
    if (dtSeconds <= 0f) return 0f
    return (last.second - reference.second) / dtSeconds
}
