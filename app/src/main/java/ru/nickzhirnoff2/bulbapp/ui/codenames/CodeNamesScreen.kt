package ru.nickzhirnoff2.bulbapp.ui.codenames

import android.app.Activity
import android.content.pm.ActivityInfo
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDialog
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDanger
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

/** Bright team tints that stay readable on the dark board. */
private val PurpleBright = Color(0xFFB9A0EA)
private val GreenBright = Color(0xFFD7F77E)
private val GreenDeep = Color(0xFFABD73C)
private val AssassinBright = Color(0xFFFF6B6F)

/** The charcoal "set" pill and the lilac "show" pill, like the mockup. */
private val SetPillDark = Color(0xFF3A3A3C)
private val ShowPillLilac = Color(0xFFDCC7F8)

/** Team accent for the current theme: deep colors on light, bright on black. */
private fun teamAccent(team: CodeNamesTeam, isDark: Boolean): Color = when (team) {
    CodeNamesTeam.PURPLE -> if (isDark) PurpleBright else StartAccent
    CodeNamesTeam.GREEN -> if (isDark) GreenBright else GreenDeep
}

private fun CodeNamesTeam.toWordTeam(): WordTeam =
    if (this == CodeNamesTeam.PURPLE) WordTeam.PURPLE else WordTeam.GREEN

private fun WordTeam.accent(isDark: Boolean): Color = when (this) {
    WordTeam.PURPLE -> teamAccent(CodeNamesTeam.PURPLE, isDark)
    WordTeam.GREEN -> teamAccent(CodeNamesTeam.GREEN, isDark)
    WordTeam.NEUTRAL -> if (isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF8E8E93)
    WordTeam.ASSASSIN -> if (isDark) AssassinBright else BulbDanger
}

/**
 * CodeNames runs in landscape like the reference shot — the activity is
 * held horizontal while this screen exists and the rest of the app stays
 * portrait. One board card: the 6x4 word grid on the left, the control
 * column on the right — counters, the turn pill, the vertical stepper,
 * the charcoal "set" and the lilac "show". While the number is being
 * picked the board is dimmed; the guessing player marks words with an
 * outline and the confirm lights up when enough are marked.
 */
@Composable
fun CodeNamesScreen(onClose: () -> Unit) {
    val strings = bulbStrings()
    val colors = bulbColors()
    val haptics = LocalHaptics.current
    var game by remember(strings) { mutableStateOf(newCodeNamesGame()) }
    var peekDialogVisible by rememberSaveable { mutableStateOf(false) }
    val picking = game.phase == CodeNamesPhase.PICK_NUMBER

    val activity = LocalContext.current as? Activity
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .topSafe()
            .blockOverflowTaps()
    ) {
        // Header.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, start = 24.dp, end = 24.dp, bottom = 4.dp)
                .height(36.dp),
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

        // The board card: grid on the left, controls on the right.
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 4.dp)
                .softDropShadow(cornerRadius = 26.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(colors.card)
                .glossyInnerShadows(cornerRadius = 26.dp)
                .padding(10.dp)
        ) {
            // The 6x4 word grid; dimmed while the number is being picked.
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .alpha(if (picking) 0.4f else 1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                game.cells.chunked(BOARD_COLUMNS).forEachIndexed { rowIndex, row ->
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEachIndexed { columnIndex, cell ->
                            val index = rowIndex * BOARD_COLUMNS + columnIndex
                            CodeNamesCellView(
                                cell = cell,
                                peekTeam = game.peekTeam,
                                marked = index in game.selected,
                                turnAccent = teamAccent(game.turn, colors.isDark),
                                isDark = colors.isDark,
                                enabled = game.phase == CodeNamesPhase.SELECT_WORDS,
                                modifier = Modifier.weight(1f).fillMaxSize(),
                                onClick = {
                                    haptics.impact(ImpactStrength.LIGHT, 0.4f)
                                    game.toggleSelect(index)
                                },
                            )
                        }
                    }
                }
            }

            // The control column, like on the mockup.
            Column(
                Modifier
                    .width(150.dp)
                    .fillMaxSize()
                    .padding(start = 14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeamCounter(CodeNamesTeam.PURPLE, game.purpleOpened)
                    TeamCounter(CodeNamesTeam.GREEN, game.greenOpened)
                }
                Spacer(Modifier.height(6.dp))
                TurnPill(game.turn)
                Spacer(Modifier.height(4.dp))
                HintStepper(
                    count = if (picking) game.hintCount else game.selected.size,
                    required = if (picking) null else game.hintCount,
                    enabled = picking && !game.isOver,
                    onCountChange = { count -> game.previewHint(count) },
                )
                Spacer(Modifier.height(6.dp))
                ConfirmButton(
                    label = if (picking) strings.codenamesSet else strings.codenamesDone,
                    lit = picking || game.canConfirmSelection,
                    onClick = {
                        haptics.impact(ImpactStrength.MEDIUM, 0.5f)
                        if (picking) game.confirmHint() else game.confirmSelection()
                    },
                )
                Spacer(Modifier.height(8.dp))
                ShowButton(title = strings.codenamesShow, onClick = { peekDialogVisible = true })
            }
        }

        Text(
            if (picking) strings.codenamesPickNumberHelp else strings.codenamesSelectHelp,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 10.dp),
        )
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

/** One word tile: plain while hidden, outlined while marked, colored once revealed. */
@Composable
private fun CodeNamesCellView(
    cell: CodeNamesCell,
    peekTeam: CodeNamesTeam?,
    marked: Boolean,
    turnAccent: Color,
    isDark: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val peeked = peekTeam != null && cell.team == peekTeam.toWordTeam()
    val highlighted = cell.isRevealed || peeked
    val shape = RoundedCornerShape(16.dp)

    val fill by animateColorAsState(
        targetValue = when {
            highlighted && cell.team != WordTeam.NEUTRAL -> cell.team.accent(isDark).copy(alpha = if (isDark) 0.22f else 0.15f)
            highlighted -> if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF8E8E93).copy(alpha = 0.15f)
            marked -> turnAccent.copy(alpha = 0.12f)
            else -> if (isDark) Color(0xFF2C2C2E) else Color.White
        },
        animationSpec = tween(250),
        label = "cellFill",
    )
    val border by animateColorAsState(
        targetValue = when {
            highlighted -> cell.team.accent(isDark)
            marked -> turnAccent
            else -> Color.Transparent
        },
        animationSpec = tween(250),
        label = "cellBorder",
    )

    Box(
        modifier
            .clip(shape)
            .softDropShadow(cornerRadius = 16.dp, alpha = 0.12f, offsetY = 2.dp, blur = 5.dp)
            .background(fill)
            .border(
                width = when {
                    highlighted -> 1.5.dp
                    marked -> 2.dp
                    else -> 0.dp
                },
                color = border,
                shape = shape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled && !cell.isRevealed,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        val wordSize = when (cell.word.length) {
            in 0..6 -> 14.sp
            in 7..9 -> 12.sp
            else -> 10.sp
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

/** "● n/8" for one of the teams, bare on the card like the mockup. */
@Composable
private fun TeamCounter(team: CodeNamesTeam, opened: Int, modifier: Modifier = Modifier) {
    val colors = bulbColors()
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (colors.isDark) colors.fieldFocus else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(9.dp)
                .background(teamAccent(team, colors.isDark), CircleShape)
        )
        Spacer(Modifier.size(5.dp))
        Text(
            "$opened/$TEAMS_WORDS",
            fontSize = 13.sp,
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
    val accent = teamAccent(team, colors.isDark)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            strings.codenamesTurn,
            fontSize = 13.sp,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                colors.isDark -> colors.backMain
                team == CodeNamesTeam.GREEN -> Color(0xFF243312)
                else -> Color.White
            },
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

/** The vertical "- n +" hint stepper; shows "marked/needed" while guessing. */
@Composable
private fun HintStepper(
    count: Int,
    required: Int?,
    enabled: Boolean,
    onCountChange: (Int) -> Unit,
) {
    val colors = bulbColors()
    val label = if (required == null) count.toString() else "$count/$required"
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepButton(enabled = enabled && required == null && count > 1, label = "-", onClick = { onCountChange(count - 1) })
        Text(
            label,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            modifier = Modifier.padding(vertical = 1.dp),
        )
        StepButton(enabled = enabled && required == null && count < TEAMS_WORDS, label = "+", onClick = { onCountChange(count + 1) })
    }
}

@Composable
private fun StepButton(enabled: Boolean, label: String, onClick: () -> Unit) {
    val colors = bulbColors()
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.fieldFocus else Color.Transparent)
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

/** The charcoal "set"/"done" capsule: lit when actionable, dimmed otherwise. */
@Composable
private fun ConfirmButton(label: String, lit: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .alpha(if (lit) 1f else 0.35f)
            .clip(RoundedCornerShape(50))
            .background(SetPillDark)
            .glossyInnerShadows(cornerRadius = 24.dp, depth = 3.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = lit,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** The lilac "show" capsule like the mockup. */
@Composable
private fun ShowButton(title: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(ShowPillLilac)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF241A33),
            maxLines = 1,
            textAlign = TextAlign.Center,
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
