package ru.nickzhirnoff2.bulbapp.ui.codenames

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDanger
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDialog
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

/** Bright team tints that stay readable on the dark board. */
private val PurpleBright = Color(0xFFB9A0EA)
private val GreenBright = Color(0xFFD7F77E)
private val GreenDeep = Color(0xFFABD73C)
private val AssassinBright = Color(0xFFFF6B6F)

/** Guessable teams map onto their card color. */
private fun CodeNamesTeam.toWordTeam(): WordTeam =
    if (this == CodeNamesTeam.PURPLE) WordTeam.PURPLE else WordTeam.GREEN

/** Team accent for the current theme: deep colors on light, bright on black. */
private fun teamAccent(team: CodeNamesTeam, isDark: Boolean): Color = when (team) {
    CodeNamesTeam.PURPLE -> if (isDark) PurpleBright else StartAccent
    CodeNamesTeam.GREEN -> if (isDark) GreenBright else GreenDeep
}

private fun WordTeam.accent(isDark: Boolean): Color = when (this) {
    WordTeam.PURPLE -> teamAccent(CodeNamesTeam.PURPLE, isDark)
    WordTeam.GREEN -> teamAccent(CodeNamesTeam.GREEN, isDark)
    WordTeam.NEUTRAL -> if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF8E8E93)
    WordTeam.ASSASSIN -> if (isDark) AssassinBright else BulbDanger
}

/**
 * CodeNames for one phone: the players see plain words, the spymasters peek
 * at their team's words through the "show" dialog. Eight words per team,
 * seven neutrals and one assassin; the starting team is random.
 */
@Composable
fun CodeNamesScreen(onClose: () -> Unit) {
    val strings = bulbStrings()
    val colors = bulbColors()
    val haptics = LocalHaptics.current
    var game by remember(strings) { mutableStateOf(newCodeNamesGame()) }
    var peekDialogVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .statusBarsPadding()
    ) {
        // Header.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 13.dp, start = 30.dp, end = 30.dp)
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                strings.catCodeNames,
                style = Type.sectionHeader,
                color = colors.text,
            )
            Spacer(Modifier.weight(1f))
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = strings.close,
                tint = colors.text.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(22.dp)
                    .clickable(onClick = onClose),
            )
        }

        // The board: 24 word tiles on a rounded card.
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp)
                .padding(top = 13.dp)
                .softDropShadow(cornerRadius = 28.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.card)
                .glossyInnerShadows(cornerRadius = 28.dp)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            game.cells.chunked(BOARD_COLUMNS).forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEachIndexed { columnIndex, cell ->
                        val index = rowIndex * BOARD_COLUMNS + columnIndex
                        CodeNamesCellView(
                            cell = cell,
                            peekTeam = game.peekTeam,
                            isDark = colors.isDark,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.impact(ImpactStrength.MEDIUM, 0.5f)
                                game.tap(index)
                            },
                        )
                    }
                }
            }
        }

        Text(
            strings.codenamesHintHelp,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp, vertical = 10.dp),
        )

        Spacer(Modifier.weight(1f))

        // Control panel: counters, the turn pill, the hint stepper and actions.
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeamCounter(CodeNamesTeam.PURPLE, game.purpleOpened, Modifier.weight(1f))
                TurnPill(game.turn)
                TeamCounter(CodeNamesTeam.GREEN, game.greenOpened, Modifier.weight(1f))
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HintStepper(
                    count = game.hintCount,
                    enabled = !game.isGuessing && !game.isOver,
                    onCountChange = { count -> game.previewHint(count) },
                )
                BulbButton(
                    title = strings.codenamesSet,
                    enabled = !game.isGuessing && !game.isOver,
                    height = 48.dp,
                    modifier = Modifier.weight(1.4f),
                    onClick = { game.setHint(game.hintCount) },
                )
                ShowButton(
                    title = strings.codenamesShow,
                    onClick = { peekDialogVisible = true },
                )
            }
        }
    }

    if (peekDialogVisible) {
        PeekDialog(
            onPick = { team ->
                game.peekTeam = if (game.peekTeam == team) null else team
                peekDialogVisible = false
            },
            onDismiss = { peekDialogVisible = false },
        )
    }

    if (game.isOver) {
        BulbDialog(
            title = when {
                game.winner == CodeNamesTeam.PURPLE -> strings.codenamesWin(strings.teamPurple)
                game.winner == CodeNamesTeam.GREEN -> strings.codenamesWin(strings.teamGreen)
                game.assassinHitBy == CodeNamesTeam.PURPLE -> strings.codenamesAssassinHit(strings.teamPurple)
                else -> strings.codenamesAssassinHit(strings.teamGreen)
            },
            confirmLabel = strings.playAgain,
            onDismiss = onClose,
            onConfirm = { game = newCodeNamesGame() },
        )
    }
}

/** One word tile: plain while hidden, team-colored when revealed or peeked. */
@Composable
private fun CodeNamesCellView(
    cell: CodeNamesCell,
    peekTeam: CodeNamesTeam?,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val highlighted = cell.isRevealed || (peekTeam != null && cell.team == peekTeam.toWordTeam())
    val shape = RoundedCornerShape(14.dp)

    val fill by animateColorAsState(
        targetValue = when {
            highlighted && cell.team != WordTeam.NEUTRAL -> cell.team.accent(isDark).copy(alpha = if (isDark) 0.22f else 0.15f)
            highlighted -> if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF8E8E93).copy(alpha = 0.15f)
            else -> if (isDark) Color(0xFF2C2C2E) else Color(0xFFF5F5F7)
        },
        animationSpec = tween(250),
        label = "cellFill",
    )
    val border by animateColorAsState(
        targetValue = when {
            highlighted -> cell.team.accent(isDark)
            else -> Color.Transparent
        },
        animationSpec = tween(250),
        label = "cellBorder",
    )

    Box(
        modifier
            .aspectRatio(1.05f)
            .clip(shape)
            .background(fill)
            .border(
                width = if (highlighted) 1.5.dp else 0.dp,
                color = border,
                shape = shape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !cell.isRevealed,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        val wordSize = when (cell.word.length) {
            in 0..7 -> 14.sp
            in 8..10 -> 11.sp
            else -> 9.5.sp
        }
        Text(
            cell.word,
            fontSize = wordSize,
            lineHeight = wordSize * 1.15,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = bulbColors().text.copy(alpha = if (cell.isRevealed) 1f else 0.9f),
            maxLines = 2,
        )
    }
}

/** "● 3/8" for one of the teams. */
@Composable
private fun TeamCounter(team: CodeNamesTeam, opened: Int, modifier: Modifier = Modifier) {
    val colors = bulbColors()
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(colors.fieldFocus)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .background(teamAccent(team, colors.isDark), CircleShape)
        )
        Spacer(Modifier.size(8.dp))
        Text(
            "$opened/$TEAMS_WORDS",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
        )
    }
}

/** "turn GREEN" pill in the current team's color. */
@Composable
private fun TurnPill(team: CodeNamesTeam) {
    val strings = bulbStrings()
    val colors = bulbColors()
    val label = if (team == CodeNamesTeam.PURPLE) strings.teamPurple else strings.teamGreen
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            strings.codenamesTurn,
            fontSize = 13.sp,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.backMain,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(teamAccent(team, colors.isDark))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** The "- 1 +" hint counter. */
@Composable
private fun HintStepper(
    count: Int,
    enabled: Boolean,
    onCountChange: (Int) -> Unit,
) {
    val colors = bulbColors()
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.fieldFocus)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StepButton(enabled = enabled && count > 1, label = "-", onClick = { onCountChange(count - 1) })
        Text(
            count.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text.copy(alpha = if (enabled) 1f else 0.5f),
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        StepButton(enabled = enabled && count < TEAMS_WORDS, label = "+", onClick = { onCountChange(count + 1) })
    }
}

@Composable
private fun StepButton(enabled: Boolean, label: String, onClick: () -> Unit) {
    val colors = bulbColors()
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.card else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text.copy(alpha = if (enabled) 1f else 0.35f),
        )
    }
}

/** The quiet "show" capsule in the app look. */
@Composable
private fun ShowButton(title: String, onClick: () -> Unit) {
    val colors = bulbColors()
    Box(
        Modifier
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 24.dp, depth = 2.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
        )
    }
}

/** The spymaster peek picker: highlight one team's words on the board. */
@Composable
private fun PeekDialog(
    onPick: (CodeNamesTeam) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = bulbStrings()
    val colors = bulbColors()
    BulbDialog(
        title = strings.codenamesPeekTitle,
        confirmLabel = strings.cancelAction,
        onDismiss = onDismiss,
    ) {
        Spacer(Modifier.height(14.dp))
        PeekOption(strings.teamPurple, teamAccent(CodeNamesTeam.PURPLE, colors.isDark)) { onPick(CodeNamesTeam.PURPLE) }
        Spacer(Modifier.height(8.dp))
        PeekOption(strings.teamGreen, teamAccent(CodeNamesTeam.GREEN, colors.isDark)) { onPick(CodeNamesTeam.GREEN) }
    }
}

@Composable
private fun PeekOption(title: String, accent: Color, onPick: () -> Unit) {
    val colors = bulbColors()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.fieldFocus)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(14.dp)
                .background(accent, CircleShape)
        )
        Spacer(Modifier.size(12.dp))
        Text(
            title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = colors.text,
        )
    }
}
