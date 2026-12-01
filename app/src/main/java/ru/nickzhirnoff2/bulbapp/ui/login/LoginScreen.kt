package ru.nickzhirnoff2.bulbapp.ui.login

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.components.GooeyShape
import ru.nickzhirnoff2.bulbapp.ui.components.gooeyLayer
import ru.nickzhirnoff2.bulbapp.ui.components.rememberMultitouchState
import ru.nickzhirnoff2.bulbapp.ui.components.multitouch
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
import ru.nickzhirnoff2.bulbapp.ui.theme.BackMain
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe

/**
 * Start screen: the violet canvas where every finger melts into gooey white
 * circles, a typing headline above and the sign-in panel below.
 */
@Composable
fun LoginScreen(
    onOpenAuthFlow: () -> Unit,
    isDebug: Boolean = false,
    useMockBackend: Boolean = false,
    onToggleMock: () -> Unit = {},
    isObscured: Boolean = false,
) {
    val strings = bulbStrings()
    val haptics = LocalHaptics.current
    val multitouch = rememberMultitouchState()
    var panelTopPx by remember { mutableStateOf<Float?>(null) }
    var previousFingerCount by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val gooeyCircleRadius = with(density) { 50.dp.toPx() }
    val panelRadius = with(density) { 36.dp.toPx() }

    // A soft tap for every finger that lands on the canvas.
    LaunchedEffect(Unit) {
        snapshotFlow { multitouch.circles.size }.collect { count ->
            if (count > previousFingerCount) {
                haptics.impact(ImpactStrength.MEDIUM, 0.5f)
            }
            previousFingerCount = count
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(StartAccent)
            .multitouch(multitouch)
    ) {
        // Full-screen layer so touch coordinates and the panel frame line up.
        Box(
            Modifier
                .fillMaxSize()
                .gooeyLayer(
                    shapes = { buildList {
                        val top = panelTopPx
                        if (top != null) {
                            add(
                                GooeyShape.TopRoundedPanel(
                                    rect = Rect(0f, top, 10000f, 10000f),
                                    cornerRadius = panelRadius,
                                )
                            )
                        }
                        for (circle in multitouch.circles.values) {
                            add(GooeyShape.Circle(circle.position, radius = gooeyCircleRadius))
                        }
                    } },
                    color = BackMain,
                )
        )

        Column(Modifier.fillMaxSize().topSafe()) {
            TypingHeader(Modifier.padding(top = 80.dp).fillMaxWidth(), isObscured = isObscured)
            Spacer(Modifier.weight(1f))

            // The sign-in panel; measured in root coords to feed the gooey anchor.
            Column(
                Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { panelTopPx = it.positionInRoot().y }
                    .background(
                        BackMain,
                        RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
                    )
            ) {
                BulbButton(
                    title = strings.continueWithEmail,
                    onClick = onOpenAuthFlow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp)
                        .padding(top = 26.dp)
                        .padding(bottom = 44.dp),
                )
            }
        }

        if (isDebug) {
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .topSafe()
                    .padding(top = 40.dp, end = 16.dp)
                    .clickable(onClick = onToggleMock)
                    .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    if (useMockBackend) "mock: on" else "mock: off",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** Types the ice-breaking phrases character by character, cursor blinking. */
@Composable
private fun TypingHeader(modifier: Modifier = Modifier, isObscured: Boolean = false) {
    val strings = bulbStrings()
    var displayed by remember { mutableStateOf("") }
    var cursorVisible by remember { mutableStateOf(true) }

    LaunchedEffect(strings, isObscured) {
        if (isObscured) return@LaunchedEffect
        while (true) {
            for (phrase in strings.typingPhrases) {
                for (end in 1..phrase.length) {
                    displayed = phrase.take(end)
                    delay(70)
                }
                delay(1500)
                displayed = ""
                delay(300)
            }
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(530)
            cursorVisible = !cursorVisible
        }
    }

    Row(modifier, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
        Text(displayed, style = Type.typingHeader, color = Color.White)
        Text(
            "|",
            fontSize = 45.sp,
            fontWeight = FontWeight.Thin,
            color = Color.White.copy(alpha = if (cursorVisible) 1f else 0f),
        )
    }
}
