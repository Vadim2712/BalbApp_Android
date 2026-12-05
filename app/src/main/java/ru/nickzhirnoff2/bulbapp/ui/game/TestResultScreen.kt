package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import ru.nickzhirnoff2.bulbapp.models.TestResult
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguageHolder

private val scaleBarColors = listOf(
    Color(0xFF8A5ACA),
    Color(0xFF5EA8F5),
    Color(0xFFB9B9B9),
    Color(0xFFE0995C),
    Color(0xFFF2C94C),
)

/** Parses the backend RFC3339 stamp; null falls back to "now". */
private fun String.toDate(): Date? = runCatching {
    Date.from(OffsetDateTime.parse(this).toInstant())
}.getOrNull()

/** Maps the stick answer to a 0..100 score: up is supportive, down is against. */
private fun answerToScore(offset: Offset): Int {
    if (offset == Offset.Zero) return 50
    val normalized = (offset.y / 600f).coerceIn(-1f, 1f)
    return (50f - normalized * 50f).roundToInt()
}

/**
 * The tests result: the overall score on the ruler, the profile by scales,
 * the detailed analysis and the start-again button. A server-scored attempt
 * wins when it is present; otherwise the sheet is estimated locally.
 */
@Composable
fun TestResultScreen(answers: List<Offset>, result: TestResult? = null, onStartAgain: () -> Unit) {
    val colors = bulbColors()
    val strings = bulbStrings()

    val score = result?.overall
        ?: if (answers.isEmpty()) 50
        else answers.sumOf { answerToScore(it).toDouble() }.toInt() / answers.size

    // The real scales when the backend scored the attempt, the legacy five
    // bars otherwise.
    val breakdown = result?.scores
        ?.map { it.title to it.score }
        ?: strings.scaleLabels.mapIndexed { index, label ->
            label to when (index) {
                0 -> (score - 62).coerceIn(0, 100)
                1 -> score
                2 -> 0
                3 -> (score * 0.8f).toInt()
                else -> (score * 0.36f).toInt()
            }
        }
    val verdict = when {
        score < 25 -> strings.verdictAgainst
        score < 50 -> strings.verdictNeutral
        score < 75 -> strings.verdictSupportive
        else -> strings.verdictVerySupportive
    }
    val dateText = remember(result?.completedAt, strings) {
        SimpleDateFormat("d MMM", AppLanguageHolder.locale).format(result?.completedAt?.toDate() ?: Date())
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .topSafe()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 30.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        Text(
            strings.testHeading,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 30.sp,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            dateText,
            fontSize = 14.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(26.dp))
        ResultSectionTitle(strings.sectionOverall)
        ScoreCard(score = score, verdict = verdict)

        Spacer(Modifier.height(26.dp))
        ResultSectionTitle(strings.sectionScales)
        BreakdownCard(breakdown)

        Spacer(Modifier.height(26.dp))
        ResultSectionTitle(strings.sectionAnalysis)
        AnalysisCard()

        Spacer(Modifier.height(28.dp))
        BulbButton(
            title = strings.startAgain,
            height = 52.dp,
            onClick = onStartAgain,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ResultSectionTitle(title: String) {
    Text(
        title,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = bulbColors().text,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

/** The score card: the tick ruler with the marker and the big verdict number. */
@Composable
private fun ScoreCard(score: Int, verdict: String) {
    val colors = bulbColors()
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 24.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column {
            Text(
                verdict,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.text,
                modifier = Modifier.align(Alignment.End),
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    score.toString(),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = StartAccent,
                    modifier = Modifier.align(Alignment.Bottom),
                )
                Spacer(Modifier.weight(1f))
            }

            // The tick ruler with the score marker.
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .padding(top = 6.dp)
            ) {
                val ticks = 50
                val step = size.width / ticks
                for (i in 0..ticks) {
                    val isScored = abs(i - score / 2f) < 0.5f
                    drawLine(
                        color = if (isScored) StartAccent else colors.text.copy(alpha = 0.25f),
                        start = Offset(i * step, 0f),
                        end = Offset(i * step, if (i % 5 == 0 || isScored) 16.dp.toPx() else 9.dp.toPx()),
                        strokeWidth = if (isScored) 2.5f else 1.5f,
                    )
                }
                val markerX = (score / 2f) * step
                drawLine(
                    color = StartAccent,
                    start = Offset(markerX, -6.dp.toPx()),
                    end = Offset(markerX, 20.dp.toPx()),
                    strokeWidth = 3f,
                )
            }
        }
    }
}

/** The scale profile: a bar per scale with the value on top. */
@Composable
private fun BreakdownCard(breakdown: List<Pair<String, Int>>) {
    val colors = bulbColors()
    val maxBarHeight = 110.dp

    Box(
        Modifier
            .fillMaxWidth()
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 24.dp)
            .padding(horizontal = 18.dp, vertical = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            breakdown.forEachIndexed { index, (label, value) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        value.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                    )
                    // The bar grows with the value.
                    Box(
                        Modifier
                            .height((6.dp.value + maxBarHeight.value * value / 100f).dp)
                            .width(14.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        scaleBarColors[index % scaleBarColors.size].copy(alpha = 0.55f),
                                        scaleBarColors[index % scaleBarColors.size],
                                    )
                                ),
                                RoundedCornerShape(8.dp),
                            )
                    )
                    Text(
                        label,
                        fontSize = 9.sp,
                        maxLines = 1,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** The detailed analysis placeholder — the real text comes from the backend. */
@Composable
private fun AnalysisCard() {
    val colors = bulbColors()
    Text(
        bulbStrings().analysisText,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = colors.textSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 24.dp)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    )
}
