package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.data.service.TestsService
import ru.nickzhirnoff2.bulbapp.models.TestAnswer
import ru.nickzhirnoff2.bulbapp.models.TestDefinition
import ru.nickzhirnoff2.bulbapp.models.TestQuestion
import ru.nickzhirnoff2.bulbapp.models.TestResult
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings

/** Per-question state of the tests game. */
class TestGameSession(questions: List<TestQuestion>) {
    var questions by mutableStateOf(questions)
    var index by mutableStateOf(0)
    var answers by mutableStateOf(List(questions.size) { Offset.Zero })

    val current: TestQuestion get() = questions[index]
    val progressText: String get() = "${index + 1}/${questions.size}"
    val canGoBack: Boolean get() = index > 0
    val isLast: Boolean get() = index == questions.size - 1
    val currentAnswer: Offset get() = answers[index]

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

    fun setAnswer(value: Offset) {
        answers = answers.toMutableList().also { it[index] = value }
    }

    /** Back to the first question with a clean answer sheet. */
    fun reset() {
        index = 0
        answers = List(questions.size) { Offset.Zero }
    }

    /**
     * The answer sheet for the backend: stick positions as -1..1 values,
     * up (negative y) is supportive. The untouched stick is neutral.
     */
    fun answersForSubmit(): List<TestAnswer> = questions.mapIndexed { index, question ->
        val offset = answers[index]
        val value = if (offset == Offset.Zero) 0.0
        else (-offset.y / 600f).coerceIn(-1f, 1f).toDouble()
        TestAnswer(questionId = question.id, value = value)
    }
}

/**
 * Tests: a statement and the dot field where the answer is the stick position.
 * The deck comes from the backend catalog; when it is unreachable or empty the
 * bundled statements are used and the result stays a local estimate.
 */
@Composable
fun TestGameScreen(tests: TestsService, onDismiss: () -> Unit) {
    val strings = bulbStrings()

    // The backend deck when available, the bundled statements otherwise.
    var session by remember { mutableStateOf<TestGameSession?>(null) }
    var definition by remember { mutableStateOf<TestDefinition?>(null) }
    LaunchedEffect(tests, strings) {
        val remote = runCatching {
            tests.listTests(limit = 1).firstOrNull()?.let { tests.fetchTest(it.id) }
        }.getOrNull()
        definition = remote?.takeIf { it.questions.isNotEmpty() }
        session = TestGameSession(definition?.questions ?: TestQuestion.mocks())
    }

    var showResult by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TestResult?>(null) }
    val scope = rememberCoroutineScope()

    val game = session
    if (game == null) {
        // A brief blank frame while the deck is loading.
        Box(Modifier.fillMaxSize().background(bulbColors().backMain))
        return
    }

    if (showResult) {
        TestResultScreen(
            answers = game.answers,
            result = result,
            onStartAgain = {
                game.reset()
                result = null
                showResult = false
            },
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

            androidx.compose.animation.AnimatedContent(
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
                        .padding(top = 96.dp)
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 118.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            DotJoystickField(
                offset = game.currentAnswer,
                onOffsetChange = game::setAnswer,
                modifier = Modifier.fillMaxWidth().height(304.dp),
            )

            Spacer(Modifier.height(24.dp))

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
                                val def = definition
                                if (def == null) {
                                    // Offline: the result screen scores the sheet locally.
                                    showResult = true
                                } else {
                                    submitting = true
                                    scope.launch {
                                        // A failed submit keeps the local estimate.
                                        result = runCatching {
                                            tests.submitAnswers(def.id, def.version, game.answersForSubmit())
                                        }.getOrNull()
                                        submitting = false
                                        showResult = true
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
                        color = Color.White,
                    )
                }
            }
        }
    }
}

private const val TICK_MIN_INTERVAL_MS = 33L

/** Light ticks for the dots newly caught by the stick edge. */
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
        val intensity = (0.45f + entered * 0.1f).coerceAtMost(0.8f)
        haptics.impact(ImpactStrength.LIGHT, intensity)
    }

    fun reset() {
        touching = emptySet()
    }
}

/**
 * The dot field: the "hourglass on its side" cloud of dots with the stick in
 * the middle. The stick moves within the cloud; nearby dots are pulled toward
 * it while it is dragged, released ones spring back.
 */
@Composable
fun DotJoystickField(
    offset: Offset,
    onOffsetChange: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val simulation = remember { DotFieldSimulation(density.density) }
    val tickHaptics = remember { DotTouchHaptics() }
    val haptics = LocalHaptics.current
    var fieldSize by remember { mutableStateOf(Size.Zero) }
    var frameTick by remember { mutableStateOf(0) }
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
            frameTick++ // paint the settled field at once, the loop only wakes on touch
        }
    }

    Box(
        modifier.onSizeChanged { fieldSize = Size(it.width.toFloat(), it.height.toFloat()) }
    ) {
        val dotColor = if (bulbColors().isDark) Color.White.copy(alpha = 0.35f)
        else Color(173f / 255f, 173f / 255f, 173f / 255f, 0.6f)
        // Dots layer.
        Canvas(Modifier.fillMaxSize()) {
            frameTick // keep the redraw loop honest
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
    // Fresh values inside the gesture handlers: pointerInput keeps the stale
    // capture otherwise, and a second grab would reset the stick to center.
    val currentOffset by rememberUpdatedState(offset)
    val currentCenter by rememberUpdatedState(center)

    Box(
        Modifier
            .offset {
                IntOffset(
                    (center.x + offset.x - knobRadiusPx).roundToInt(),
                    (center.y + offset.y - knobRadiusPx).roundToInt(),
                )
            }
            .size(knobSizeDp)
            .scale(if (isDragging) 1.06f else 1f)
            .softDropShadow(cornerRadius = knobSizeDp / 2, alpha = 0.1f, offsetY = 2.dp, blur = 4.05.dp)
            .background(Color(248, 248, 248), CircleShape)
            .glossyInnerShadows(cornerRadius = knobSizeDp / 2, depth = 2.dp)
            .pointerInput(fieldSize) {
                // Restarted when the field size lands: `center` is captured
                // from the composition where real bounds are known.
                var dragStart = Offset.Zero
                var dragged = Offset.Zero
                detectDragGestures(
                    onDragStart = { _ ->
                        dragStart = currentOffset
                        dragged = Offset.Zero
                        isDragging = true
                        simulation.isPulling = true
                    },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            // dragAmount is the per-event delta; accumulate it
                            // to get the total translation like the reference.
                            dragged += dragAmount
                            val proposed = Offset(
                                currentCenter.x + dragStart.x + dragged.x,
                                currentCenter.y + dragStart.y + dragged.y,
                            )
                            val clamped = simulation.clampKnob(proposed)
                            simulation.knob = clamped
                            onOffsetChange(clamped - center)
                            tickHaptics.update(haptics, simulation.dotsTouched(clamped))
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

private val KNOB_DIAMETER = 77.dp

/**
 * Dots on springs. Stepped by the frame loop; plain values, so Compose never
 * recomposes from the integration itself.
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

    private var fieldSize = Size.Zero
    private val centerX: Float get() = fieldSize.width / 2f
    private val centerY: Float get() = fieldSize.height / 2f
    private val outerDistance: Float get() = fieldSize.width / 2f - EDGE_INSET_DP * scale

    fun configure(size: Size) {
        if (size == fieldSize || size.width <= 0) return
        fieldSize = size
        knob = Offset(centerX, centerY)

        // Columns run edge to edge, one exactly under the stick. The spacing
        // adapts to the width so the outermost columns hug the screen edges.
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

    /** Keeps the stick inside the cloud: fully on screen, ~0.3 diameter beyond the extreme rows. */
    fun clampKnob(point: Offset): Offset {
        val radius = KNOB_DIAMETER.value * scale / 2f
        val maxDx = maxOf(fieldSize.width / 2f - radius - 4f * scale, 0f)
        val dx = (point.x - centerX).coerceIn(-maxDx, maxDx)
        val maxDy = maxOf(halfHeightAt(abs(dx)) - radius * 0.4f, 0f)
        val dy = (point.y - centerY).coerceIn(-maxDy, maxDy)
        return Offset(centerX + dx, centerY + dy)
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
