package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics

/**
 * Spin the bottle. The drag anywhere on the canvas spins a 2D bottle with
 * the same physics as the reference: a few random full turns plus a swipe
 * boost, easing out over three seconds.
 */
@Composable
fun SpinGameScreen(deck: ChallengeDeck, onDismiss: () -> Unit) {
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val angle = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }

    ChallengeGameScreen(deck = deck, onDismiss = onDismiss) { _ ->
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragTotalX = 0f
                    var dragTotalY = 0f
                    detectDragGestures(
                        onDragStart = { dragTotalX = 0f; dragTotalY = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragTotalX += dragAmount.x
                            dragTotalY += dragAmount.y
                        },
                        onDragEnd = {
                            if (isSpinning) return@detectDragGestures
                            val magnitude = maxOf(kotlin.math.abs(dragTotalX), kotlin.math.abs(dragTotalY))
                            val direction = if (dragTotalX >= 0) 1f else -1f
                            // At least four full turns, a sharp swipe adds up to three.
                            val fullSpins = 4f + 2f * kotlin.random.Random.nextFloat()
                            val swipeBoost = (magnitude / 150f).coerceAtMost(3f)
                            val extraAngle = 2f * Math.PI.toFloat() * kotlin.random.Random.nextFloat()
                            val totalDelta =
                                ((fullSpins + swipeBoost) * 2f * Math.PI.toFloat() + extraAngle) * direction

                            isSpinning = true
                            haptics.impact(ImpactStrength.MEDIUM)

                            scope.launch {
                                angle.animateTo(
                                    targetValue = angle.value + totalDelta,
                                    animationSpec = tween(3000, easing = EaseOutCubic),
                                )
                                isSpinning = false
                                haptics.success()
                            }
                        },
                        onDragCancel = { dragTotalX = 0f; dragTotalY = 0f },
                    )
                }
        ) {
            Image(
                painterResource(R.drawable.bottle),
                contentDescription = "Bottle",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(420.dp)
                    .align(Alignment.Center)
                    .graphicsLayer { rotationZ = angle.value },
            )
        }
    }
}
