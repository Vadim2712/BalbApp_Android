package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.models.TestResult
import ru.nickzhirnoff2.bulbapp.models.TestReview
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

private val scaleBarColors = listOf(
    Color(0xFF8A5ACA),
    Color(0xFF5EA8F5),
    Color(0xFFB9B9B9),
    Color(0xFFE0995C),
    Color(0xFFF2C94C),
)

private val gaugeColor = Color(0xFF7B5AC9)

/**
 * The test result, matching the web build: the date, the circular gauge of
 * the leading scale, the per-scale bars, the on-demand AI breakdown and the
 * retake button. Scores stay on screen even when the analysis fails.
 */
@Composable
fun TestResultScreen(
    result: TestResult?,
    review: TestReview?,
    reviewState: String, // idle | loading | done | failed
    onRequestReview: () -> Unit,
    onRetake: () -> Unit,
    onExit: () -> Unit,
) {
    val strings = bulbStrings()
    val colors = bulbColors()

    if (result == null) {
        // Should not happen: the screen only opens after a successful submit.
        Column(
            Modifier
                .fillMaxSize()
                .background(colors.backMain)
                .topSafe()
                .padding(30.dp),
        ) {
            ResultExitLink(onExit)
            Spacer(Modifier.height(32.dp))
            Text(strings.aiUnavailable, color = colors.textSecondary, fontSize = 15.sp)
        }
        return
    }

    val dateText = remember(result.completedAt) {
        result.completedAt?.let { raw ->
            runCatching {
                OffsetDateTime.parse(raw).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            }.getOrNull()
        } ?: java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date())
    }
    val leadScale = result.scores.firstOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .topSafe()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 30.dp),
    ) {
        ResultExitLink(onExit)

        Spacer(Modifier.height(14.dp))
        Text(
            result.testTitle,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            dateText,
            fontSize = 14.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )

        Spacer(Modifier.height(22.dp))
        // The circular gauge of the leading scale, like the web card.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularGauge(score = leadScale?.score ?: result.overall)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    (leadScale?.score ?: result.overall).toString(),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = StartAccent,
                )
                if (leadScale != null) {
                    Text(
                        leadScale.title,
                        fontSize = 13.sp,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        ScaleBarsCard(result)

        Spacer(Modifier.height(26.dp))
        Text(
            strings.aiSection,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        AiAnalysisCard(review, reviewState, onRequestReview)

        Spacer(Modifier.height(24.dp))
        BulbButton(
            title = strings.retake,
            height = 52.dp,
            onClick = onRetake,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ResultExitLink(onExit: () -> Unit) {
    val strings = bulbStrings()
    val colors = bulbColors()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExit,
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_chevron_left),
            contentDescription = strings.exit,
            tint = colors.text.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(strings.exit, fontSize = 16.sp, color = colors.text.copy(alpha = 0.7f))
    }
}

/** The open arc with rounded caps; the sweep is the score share of 100. */
@Composable
private fun CircularGauge(score: Int) {
    val colors = bulbColors()
    Canvas(Modifier.size(180.dp)) {
        val stroke = 12.dp.toPx()
        val inset = stroke / 2 + 2.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        val sweep = 270f
        val start = 135f
        drawArc(
            color = colors.text.copy(alpha = 0.12f),
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = gaugeColor,
            startAngle = start,
            sweepAngle = sweep * (score.coerceIn(0, 100) / 100f),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

/** The per-scale bars of the attempt, one colored track per scale. */
@Composable
private fun ScaleBarsCard(result: TestResult) {
    val colors = bulbColors()
    Box(
        Modifier
            .fillMaxWidth()
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.12f, offsetY = 3.dp, blur = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 24.dp)
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            result.scores.forEachIndexed { index, scale ->
                val tint = scaleBarColors[index % scaleBarColors.size]
                Column {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            scale.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            scale.score.toString(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.text.copy(alpha = 0.1f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(scale.score.coerceIn(0, 100) / 100f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.6f), tint))),
                        )
                    }
                }
            }
        }
    }
}

/** The AI section: a request button, a pending label, or the review text. */
@Composable
private fun AiAnalysisCard(review: TestReview?, reviewState: String, onRequestReview: () -> Unit) {
    val strings = bulbStrings()
    val colors = bulbColors()

    Box(
        Modifier
            .fillMaxWidth()
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 24.dp)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        when {
            reviewState == "loading" -> Text(
                strings.aiPending,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.textSecondary,
            )
            review != null -> Column {
                Text(
                    review.summary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.textSecondary,
                )
                review.observations.forEach { observation ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        buildString {
                            append("— ")
                            append(observation.question)
                            if (observation.contrastQuestion.isNotBlank()) {
                                append("  ·  ")
                                append(observation.contrastQuestion)
                            }
                        },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = colors.text.copy(alpha = 0.75f),
                    )
                }
            }
            reviewState == "failed" -> Column {
                Text(
                    strings.aiUnavailable,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                BulbButton(
                    title = strings.retry,
                    height = 44.dp,
                    onClick = onRequestReview,
                )
            }
            else -> BulbButton(
                title = strings.aiRequest,
                height = 48.dp,
                onClick = onRequestReview,
            )
        }
    }
}
