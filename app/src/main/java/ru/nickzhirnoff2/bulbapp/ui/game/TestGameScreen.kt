package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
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
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.R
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

            DotJoystickField(
                value = game.currentAnswer,
                onValueChange = game::setAnswer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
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
fun DotJoystickField(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val strings = bulbStrings()
    val density = LocalDensity.current
    val simulation = remember { DotFieldSimulation(density.density) }
    val tickHaptics = remember { DotTouchHaptics() }
    val haptics = LocalHaptics.current
    var fieldSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    var frameTick by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }

    // The simulation advances only while something actually moves; when
    // settled the loop spins on frames without invalidating the drawing.
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0f
                else min((nanos - lastNanos) / 1_000_000_000f, 1f / 30f)
                lastNanos = nanos
                if (simulation.isPulling || simulation.isMoving) {
                    simulation.step(dt)
                    frameTick++
                }
            }
        }
    }

    LaunchedEffect(fieldSize) {
        if (fieldSize.width > 0) {
            simulation.configure(fieldSize)
            frameTick++
        }
    }

    val zone = when {
        value <= -0.6f -> 0
        value <= -0.2f -> 1
        value < 0.2f -> 2
        value < 0.6f -> 3
        else -> 4
    }
    val zoneLabel = when (zone) {
        0 -> strings.sliderDisagree
        1 -> strings.sliderMostlyDisagree
        2 -> strings.sliderNotSure
        3 -> strings.sliderMostlyAgree
        else -> strings.sliderAgree
    }

    Column(modifier) {
        Text(
            zoneLabel,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = StartAccent,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        )

        Box(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .onSizeChanged { fieldSize = androidx.compose.ui.geometry.Size(it.width.toFloat(), it.height.toFloat()) }
        ) {
            val dotColor = if (bulbColors().isDark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f)
            else androidx.compose.ui.graphics.Color(173f / 255f, 173f / 255f, 173f / 255f, 0.6f)

            Canvas(Modifier.fillMaxSize()) {
                frameTick
                for (dot in simulation.dots) {
                    val stretch = min(dot.displacement / simulation.maxPull, 1f)
                    drawCircle(
                        color = dotColor,
                        radius = simulation.dotDiameterPx * (1f + stretch * 0.45f) / 2f,
                        center = dot.position,
                    )
                }
            }

            val center = Offset(fieldSize.width / 2f, fieldSize.height / 2f)
            val knobRadiusPx = with(density) { KNOB_DIAMETER.toPx() } / 2f
            val knobSizeDp = KNOB_DIAMETER
            // Fresh values inside the gesture handlers: pointerInput keeps the
            // stale capture otherwise.
            val currentValue = rememberUpdatedState(value)
            val startValue = remember { mutableFloatStateOf(0f) }
            val draggedX = remember { mutableFloatStateOf(0f) }

            Box(
                Modifier
                    .offset {
                        // The knob rides the centerline only: x from the value,
                        // y locked to the middle of the field.
                        IntOffset(
                            (center.x + value * simulation.maxDx - knobRadiusPx).roundToInt(),
                            (center.y - knobRadiusPx).roundToInt(),
                        )
                    }
                    .size(knobSizeDp)
                    .scale(if (isDragging) 1.06f else 1f)
                    .softDropShadow(cornerRadius = knobSizeDp / 2, alpha = 0.1f, offsetY = 2.dp, blur = 4.05.dp)
                    .background(androidx.compose.ui.graphics.Color(248, 248, 248), CircleShape)
                    .glossyInnerShadows(cornerRadius = knobSizeDp / 2, depth = 2.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { _ ->
                                startValue.floatValue = currentValue.value
                                draggedX.floatValue = 0f
                                isDragging = true
                                simulation.isPulling = true
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                draggedX.floatValue += dragAmount.x
                                if (simulation.maxDx > 0f) {
                                    val newValue = (startValue.floatValue + draggedX.floatValue / simulation.maxDx)
                                        .coerceIn(-1f, 1f)
                                    simulation.knob = Offset(
                                        simulation.centerX + newValue * simulation.maxDx,
                                        simulation.centerY,
                                    )
                                    onValueChange(newValue)
                                    tickHaptics.update(haptics, simulation.dotsTouched(simulation.knob))
                                }
                            },
                            onDragEnd = {
                                isDragging = false
                                simulation.isPulling = false
                                tickHaptics.reset()
                            },
                            onDragCancel = {
                                isDragging = false
                                simulation.isPulling = false
                                tickHaptics.reset()
                            },
                        )
                    }
            )
        }
    }
}

private val KNOB_DIAMETER = 77.dp

/** Tick haptics for the dots the knob edge currently touches. */
private class DotTouchHaptics {
    private var touching = setOf<Int>()
    private var lastFireAt = 0L

    fun update(haptics: ru.nickzhirnoff2.bulbapp.core.haptics.Haptics, current: Set<Int>) {
        val entered = current.count { it !in touching }
        touching = current
        if (entered == 0) return
        val now = System.currentTimeMillis()
        if (now - lastFireAt < TICK_MIN_INTERVAL_MS) return
        lastFireAt = now
        haptics.impact(ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength.LIGHT, 0.4f)
    }

    fun reset() {
        touching = emptySet()
        lastFireAt = 0L
    }

    private companion object {
        const val TICK_MIN_INTERVAL_MS = 33L
    }
}

/**
 * Dots on springs — the restored web-style field: an "hourglass on its side"
 * cloud, the stick rides the centerline and nearby dots are pulled toward it,
 * released ones spring back.
 */
class DotFieldSimulation(private val scale: Float) {
    class Dot(
        val rest: Offset,
        var offsetX: Float = 0f,
        var offsetY: Float = 0f,
        var velocityX: Float = 0f,
        var velocityY: Float = 0f,
    ) {
        val position: Offset get() = Offset(rest.x + offsetX, rest.y + offsetY)
        val displacement: Float get() = hypot(offsetX, offsetY)
    }

    var dots: List<Dot> = emptyList()
        private set

    var knob = Offset.Zero
    var isPulling = false

    val maxPull = MAX_PULL_DP * scale
    val dotDiameterPx = DOT_DIAMETER_DP * scale

    private var fieldSize = androidx.compose.ui.geometry.Size.Zero
    val centerX: Float get() = fieldSize.width / 2f
    val centerY: Float get() = fieldSize.height / 2f
    private val outerDistance: Float get() = fieldSize.width / 2f - EDGE_INSET_DP * scale

    /** How far the stick may travel sideways, in px: the normalized +-1 span. */
    val maxDx: Float
        get() = maxOf(fieldSize.width / 2f - KNOB_DIAMETER.value * scale / 2f - 4f * scale, 0f)

    fun configure(size: androidx.compose.ui.geometry.Size) {
        if (size == fieldSize || size.width <= 0) return
        fieldSize = size
        knob = Offset(centerX, centerY)

        val columnsPerSide = maxOf(1, (outerDistance / (COLUMN_SPACING_DP * scale)).roundToInt())
        val spacing = outerDistance / columnsPerSide

        val result = mutableListOf<Dot>()
        for (column in -columnsPerSide..columnsPerSide) {
            val dx = column * spacing
            val halfHeight = halfHeightAt(abs(dx))
            for (row in 0 until ROWS_PER_COLUMN) {
                val t = row.toFloat() / (ROWS_PER_COLUMN - 1) * 2f - 1f
                result += Dot(Offset(centerX + dx, centerY + t * halfHeight))
            }
        }
        dots = result
    }

    /** Concave cloud: narrow in the middle, flaring out toward the screen edges. */
    fun halfHeightAt(distance: Float): Float {
        val t = (distance / maxOf(outerDistance, 1f)).coerceIn(0f, 1f)
        return INNER_HALF_HEIGHT_DP * scale +
            (OUTER_HALF_HEIGHT_DP - INNER_HALF_HEIGHT_DP) * scale * t.pow(FLARE_EXPONENT)
    }

    /** Dots the stick edge currently touches; the set is reused per call. */
    fun dotsTouched(knobPosition: Offset): Set<Int> {
        val radius = KNOB_DIAMETER.value * scale / 2f + 2f * scale
        touchedBuffer.clear()
        dots.forEachIndexed { index, dot ->
            if (hypot(dot.rest.x - knobPosition.x, dot.rest.y - knobPosition.y) < radius) {
                touchedBuffer += index
            }
        }
        return touchedBuffer
    }

    private val touchedBuffer = mutableSetOf<Int>()

    /** Any dot still moving or displaced away from its rest position. */
    var isMoving = false
        private set

    fun step(dt: Float) {
        if (dt <= 0f || dots.isEmpty()) return
        val substeps = 2
        val subDt = dt / substeps
        var moving = isPulling
        repeat(substeps) {
            for (index in dots.indices) {
                val dot = dots[index]
                val target = if (isPulling) pullOffset(dot.rest) else Offset.Zero
                val ax = STIFFNESS * (target.x - dot.offsetX) - DAMPING * dot.velocityX
                val ay = STIFFNESS * (target.y - dot.offsetY) - DAMPING * dot.velocityY
                dot.velocityX += ax * subDt
                dot.velocityY += ay * subDt
                dot.offsetX += dot.velocityX * subDt
                dot.offsetY += dot.velocityY * subDt
                if (!moving &&
                    (abs(dot.velocityX) > 0.5f || abs(dot.velocityY) > 0.5f ||
                        abs(dot.offsetX) > 0.5f || abs(dot.offsetY) > 0.5f)
                ) {
                    moving = true
                }
            }
        }
        isMoving = moving
    }

    /** The stick barely moves the dot under it; dots right behind its edge move the most. */
    private fun pullOffset(rest: Offset): Offset {
        val dx = knob.x - rest.x
        val dy = knob.y - rest.y
        val distance = hypot(dx, dy)
        if (distance < 0.001f) return Offset.Zero
        val r = distance / PULL_RADIUS
        val magnitude = min(maxPull * r * exp(0.5f * (1f - r * r)), distance)
        return Offset(dx / distance * magnitude, dy / distance * magnitude)
    }

    private companion object {
        const val MAX_PULL_DP = 14f
        const val DOT_DIAMETER_DP = 3.8f
        const val COLUMN_SPACING_DP = 16.54f
        const val EDGE_INSET_DP = 6.9f
        const val ROWS_PER_COLUMN = 5
        const val OUTER_HALF_HEIGHT_DP = 81.3f
        const val INNER_HALF_HEIGHT_DP = 32f
        const val FLARE_EXPONENT = 3.5f

        const val PULL_RADIUS = 48f * 2.625f
        const val STIFFNESS = 220f
        const val DAMPING = 16f
    }
}
