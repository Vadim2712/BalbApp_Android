package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.data.api.ApiError
import ru.nickzhirnoff2.bulbapp.data.service.TestsService
import ru.nickzhirnoff2.bulbapp.models.TestAnswer
import ru.nickzhirnoff2.bulbapp.models.TestDefinition
import ru.nickzhirnoff2.bulbapp.models.TestQuestion
import ru.nickzhirnoff2.bulbapp.models.TestResult
import ru.nickzhirnoff2.bulbapp.models.TestReview
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.tests.TestsErrorState
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings

/**
 * Per-question state of the tests game. The answer is the horizontal slider
 * position from -1 (disagree) to +1 (agree); 0 is the untouched neutral.
 */
class TestGameSession(questions: List<TestQuestion>) {
    var questions by mutableStateOf(questions)
    var index by mutableIntStateOf(0)
    var answers by mutableStateOf(List(questions.size) { 0f })

    val current: TestQuestion get() = questions[index]
    val progressText: String get() = "${index + 1}/${questions.size}"
    val canGoBack: Boolean get() = index > 0
    val isLast: Boolean get() = index == questions.size - 1
    val currentAnswer: Float get() = answers[index]

    fun goBack() {
        if (canGoBack) index -= 1
    }

    /** Returns false when the game is over. */
    fun goNext(): Boolean {
        if (!isLast) {
            index += 1
            return true
        }
        return false
    }

    fun setAnswer(value: Float) {
        answers = answers.toMutableList().also { it[index] = value }
    }

    /** Back to the first question with a clean answer sheet. */
    fun reset() {
        index = 0
        answers = List(questions.size) { 0f }
    }

    /** The answer sheet for the backend: one value per question, -1..+1. */
    fun answersForSubmit(): List<TestAnswer> = questions.mapIndexed { index, question ->
        TestAnswer(questionId = question.id, value = answers[index].toDouble())
    }
}

/**
 * Tests: a statement and the horizontal slider over the dot field, exactly
 * like the web build — the knob only moves left and right, the label above
 * names the zone the knob is in, and the dots light up around it.
 * The deck comes from the backend catalog; failures show a styled error
 * with a retry instead of falling back to offline mocks.
 */
@Composable
fun TestGameScreen(tests: TestsService, testId: Long, onDismiss: () -> Unit) {
    val strings = bulbStrings()

    var definition by remember { mutableStateOf<TestDefinition?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(tests, testId, reloadKey) {
        loadError = null
        try {
            definition = tests.fetchTest(testId)
        } catch (e: ApiError) {
            loadError = e.displayMessage()
        } catch (_: Exception) {
            loadError = strings.errNetwork
        }
    }

    var showResult by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TestResult?>(null) }
    var resultError by remember { mutableStateOf<String?>(null) }
    var review by remember { mutableStateOf<TestReview?>(null) }
    var reviewState by remember { mutableStateOf("idle") } // idle | loading | done | failed
    val scope = rememberCoroutineScope()

    val def = definition
    if (def == null) {
        if (loadError == null) {
            Box(Modifier.fillMaxSize().background(bulbColors().backMain))
        } else {
            TestsErrorState(message = loadError, onRetry = { reloadKey++ }, onExit = onDismiss)
        }
        return
    }
    if (def.questions.isEmpty()) {
        TestsErrorState(
            message = strings.errNotFound,
            onRetry = { reloadKey++ },
            onExit = onDismiss,
        )
        return
    }
    val game = remember(def) { TestGameSession(def.questions) }

    if (showResult) {
        TestResultScreen(
            result = result,
            review = review,
            reviewState = reviewState,
            onRequestReview = {
                val attempt = result?.attemptId
                if (attempt == null || attempt <= 0) return@TestResultScreen
                reviewState = "loading"
                scope.launch {
                    review = runCatching { tests.requestReview(attempt) }.getOrNull()
                    reviewState = if (review != null) "done" else "failed"
                }
            },
            onRetake = {
                game.reset()
                result = null
                review = null
                reviewState = "idle"
                showResult = false
            },
            onExit = onDismiss,
        )
        return
    }

    Box(Modifier.fillMaxSize().background(bulbColors().backMain).blockOverflowTaps()) {
        // The white haze under the buttons from the design — drawn behind them.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(124.dp)
                .background(
                    Brush.verticalGradient(
                        0f to bulbColors().backMain.copy(alpha = 0f),
                        0.38f to bulbColors().backMain.copy(alpha = 0.9f),
                        0.92f to bulbColors().backMain,
                    )
                )
        )

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .topSafe()
                    .padding(top = 2.dp)
                    .padding(horizontal = 20.dp)
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onDismiss),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_chevron_left),
                        contentDescription = strings.exit,
                        tint = bulbColors().text.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(3.dp))
                    Text(strings.exit, fontSize = 16.sp, color = bulbColors().text.copy(alpha = 0.7f))
                }
                Spacer(Modifier.weight(1f))
                Text(
                    game.progressText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = bulbColors().text,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            AnimatedContent(
                targetState = game.current,
                transitionSpec = {
                    androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
                },
                label = "question",
            ) { question ->
                Text(
                    question.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 30.sp,
                    color = bulbColors().text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 72.dp)
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 118.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            DotSliderField(
                value = game.currentAnswer,
                onValueChange = game::setAnswer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )

            Spacer(Modifier.height(28.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 29.dp)
                    .padding(bottom = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(30.dp),
            ) {
                val canGoBack = game.canGoBack
                Box(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .alpha(if (canGoBack) 1f else 0.5f)
                        .softDropShadow(cornerRadius = 26.dp)
                        .background(bulbColors().backMain, RoundedCornerShape(50))
                        .glossyInnerShadows(cornerRadius = 26.dp, depth = 4.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = canGoBack,
                        ) { game.goBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(R.drawable.ic_chevron_left),
                            contentDescription = null,
                            tint = bulbColors().text.copy(alpha = 0.51f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            strings.backButton,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium,
                            color = bulbColors().text.copy(alpha = 0.51f),
                        )
                    }
                }

                Box(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .alpha(if (submitting) 0.6f else 1f)
                        .softDropShadow(cornerRadius = 26.dp, alpha = 0.15f, offsetY = 4.dp, blur = 7.5.dp)
                        .background(StartAccent, RoundedCornerShape(50))
                        .glossyInnerShadows(cornerRadius = 26.dp, depth = 4.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = !submitting,
                        ) {
                            if (!game.goNext()) {
                                submitting = true
                                resultError = null
                                scope.launch {
                                    val outcome = runCatching {
                                        tests.submitAnswers(def.id, def.version, game.answersForSubmit())
                                    }
                                    submitting = false
                                    outcome.onSuccess {
                                        result = it
                                        review = null
                                        reviewState = "idle"
                                        showResult = true
                                    }.onFailure { e ->
                                        resultError = when (e) {
                                            is ApiError -> e.displayMessage()
                                            else -> strings.errNetwork
                                        }
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (game.isLast) strings.finishButton else strings.nextButton,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
            }

            resultError?.let { message ->
                Text(
                    message,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = androidx.compose.ui.graphics.Color(0xFFE06A6A),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 29.dp)
                        .padding(bottom = 12.dp),
                )
            }
        }
    }
}

/**
 * The horizontal answer slider over the hourglass dot field: the knob is
 * clamped to the centerline, the dots closest to it light up, and the label
 * above names the zone — Disagree … Not sure … Agree.
 */
@Composable
fun DotSliderField(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val strings = bulbStrings()
    val colors = bulbColors()
    val haptics = LocalHaptics.current
    var fieldWidth by remember { mutableFloatStateOf(0f) }
    var fieldHeight by remember { mutableFloatStateOf(0f) }

    val zone = when {
        value <= -0.6f -> 0
        value <= -0.2f -> 1
        value < 0.2f -> 2
        value < 0.6f -> 3
        else -> 4
    }
    LaunchedEffect(zone) { haptics.impact(ImpactStrength.LIGHT, 0.4f) }

    val zoneLabel = when (zone) {
        0 -> strings.sliderDisagree
        1 -> strings.sliderMostlyDisagree
        2 -> strings.sliderNotSure
        3 -> strings.sliderMostlyAgree
        else -> strings.sliderAgree
    }

    // The gesture handlers keep running across recompositions, so they read
    // the fresh value through a state holder instead of a stale closure.
    val currentValue = rememberUpdatedState(value)

    Column(modifier) {
        Text(
            zoneLabel,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = StartAccent,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        )

        val density = LocalDensity.current
        val knobRadius = with(density) { 44.dp.toPx() }
        val highlightRadius = with(density) { 64.dp.toPx() }

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .onSizeChanged {
                    fieldWidth = it.width.toFloat()
                    fieldHeight = it.height.toFloat()
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        if (fieldWidth > 0f) {
                            val x = pos.x.coerceIn(0f, fieldWidth)
                            onValueChange((x / fieldWidth) * 2f - 1f)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (fieldWidth > 0f) {
                            val currentX = (currentValue.value + 1f) / 2f * fieldWidth
                            val x = (currentX + dragAmount.x).coerceIn(0f, fieldWidth)
                            onValueChange((x / fieldWidth) * 2f - 1f)
                        }
                    }
                }
        ) {
            if (fieldWidth <= 0f) return@Canvas
            val centerY = fieldHeight / 2f
            val knobX = (value + 1f) / 2f * fieldWidth
            val dotRadius = 2.6.dp.toPx()
            val columns = 22
            val rows = 7

            val gray = colors.text.copy(alpha = 0.22f)
            val accent = StartAccent

            for (row in 0 until rows) {
                val rowOffset = kotlin.math.abs(row - (rows - 1) / 2f) / ((rows - 1) / 2f)
                val rowY = row * fieldHeight / (rows - 1)
                for (col in 0..columns) {
                    val xNorm = col / columns.toFloat() * 2f - 1f
                    // The hourglass: rows far from the centerline only keep
                    // their edge dots, like the web field.
                    val cutoff = rowOffset * rowOffset * 0.85f
                    if (kotlin.math.abs(xNorm) < cutoff) continue

                    val cx = col / columns.toFloat() * fieldWidth
                    val cy = rowY
                    val distance = kotlin.math.hypot((cx - knobX).toDouble(), (cy - centerY).toDouble())
                    val proximity = (1f - (distance / highlightRadius).toFloat()).coerceIn(0f, 1f)

                    if (proximity > 0f) {
                        drawCircle(
                            color = accent.copy(alpha = 0.25f + 0.6f * proximity),
                            radius = dotRadius * (1f + 1.6f * proximity),
                            center = Offset(cx, cy),
                        )
                    } else {
                        drawCircle(color = gray, radius = dotRadius, center = Offset(cx, cy))
                    }
                }
            }

            // The knob: a white circle with an accent ring, centerline-clamped.
            drawCircle(
                color = colors.card,
                radius = knobRadius,
                center = Offset(knobX, centerY),
            )
            drawCircle(
                color = accent.copy(alpha = 0.85f),
                radius = knobRadius,
                center = Offset(knobX, centerY),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}
