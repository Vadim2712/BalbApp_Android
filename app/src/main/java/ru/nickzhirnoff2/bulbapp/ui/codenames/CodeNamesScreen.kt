package ru.nickzhirnoff2.bulbapp.ui.codenames

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.delay
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.ImpactStrength
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDanger
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDialog
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.optionBackground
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

/** The charcoal "set" pill and the lilac QR pill, like the mockup. */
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

/** Where inside the CodeNames section the user is. */
private sealed interface CodeNamesRoute {
    data object Chooser : CodeNamesRoute
    data object Game : CodeNamesRoute
    data object Scan : CodeNamesRoute
    data class Viewer(val board: List<ViewerCell>) : CodeNamesRoute
}

/**
 * The CodeNames section. The chooser and the scanner run in portrait, the
 * game and the spymasters' viewer run in landscape like the reference shot;
 * orientation follows the section the moment it changes, so nothing sits in
 * the wrong orientation. Everything works offline: the spymasters join by
 * scanning the board QR shown on the host phone.
 */
@Composable
fun CodeNamesScreen(onClose: () -> Unit) {
    val strings = bulbStrings()
    val colors = bulbColors()
    val haptics = LocalHaptics.current
    val activity = LocalContext.current as? Activity

    var route by remember { mutableStateOf<CodeNamesRoute>(CodeNamesRoute.Chooser) }
    var invalidQr by remember { mutableStateOf(false) }

    DisposableEffect(route) {
        activity?.requestedOrientation = when (route) {
            CodeNamesRoute.Chooser, CodeNamesRoute.Scan ->
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            CodeNamesRoute.Game, is CodeNamesRoute.Viewer ->
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        if (contents == null) {
            route = CodeNamesRoute.Chooser
            return@rememberLauncherForActivityResult
        }
        val board = decodeBoard(contents)
        if (board == null) {
            invalidQr = true
        } else {
            route = CodeNamesRoute.Viewer(board)
        }
    }

    LaunchedEffect(route) {
        if (route == CodeNamesRoute.Scan) {
            scanLauncher.launch(
                ScanOptions().apply {
                    setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    setPrompt(strings.codenamesScanPrompt)
                    setBeepEnabled(false)
                    setOrientationLocked(true)
                }
            )
        }
    }

    when (val current = route) {
        CodeNamesRoute.Chooser -> ChooserScreen(
            onClose = onClose,
            onCreate = {
                haptics.impact(ImpactStrength.MEDIUM, 0.5f)
                route = CodeNamesRoute.Game
            },
            onJoin = {
                haptics.impact(ImpactStrength.MEDIUM, 0.5f)
                route = CodeNamesRoute.Scan
            },
        )

        CodeNamesRoute.Game -> GameScreen(onClose = onClose)

        CodeNamesRoute.Scan -> Box(
            Modifier
                .fillMaxSize()
                .background(colors.backMain)
        )

        is CodeNamesRoute.Viewer -> ViewerScreen(
            board = current.board,
            onClose = { route = CodeNamesRoute.Chooser },
        )
    }

    if (invalidQr) {
        BulbDialog(
            title = strings.codenamesInvalidQr,
            confirmLabel = strings.gotIt,
            onDismiss = { invalidQr = false },
        )
    }
}

/** Portrait chooser: create a game or join as a spymaster by QR. */
@Composable
private fun ChooserScreen(
    onClose: () -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
) {
    val strings = bulbStrings()
    val colors = bulbColors()

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .topSafe()
            .blockOverflowTaps()
    ) {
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

        Spacer(Modifier.height(24.dp))

        ChooserCard(
            iconRes = R.drawable.ic_plus,
            title = strings.codenamesCreate,
            subtitle = strings.codenamesCreateSub,
            onClick = onCreate,
        )
        Spacer(Modifier.height(14.dp))
        ChooserCard(
            iconRes = R.drawable.ic_qr,
            title = strings.codenamesJoin,
            subtitle = strings.codenamesJoinSub,
            onClick = onJoin,
        )
    }
}

/** One big tappable option of the chooser. */
@Composable
private fun ChooserCard(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = bulbColors()
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 30.dp)
            .height(124.dp)
            .softDropShadow(cornerRadius = 28.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
            .clip(RoundedCornerShape(28.dp))
            .optionBackground(
                fill = colors.card,
                cornerRadius = 28.dp,
                glow = ru.nickzhirnoff2.bulbapp.ui.design.OptionGlow.Soft,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(StartAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = null,
                    tint = StartAccent,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.size(18.dp))
            Column {
                Text(
                    title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

// ---- Game (landscape) ----

/** Landscape game: full-bleed board on the left, controls on the right. */
@Composable
private fun GameScreen(onClose: () -> Unit) {
    val strings = bulbStrings()
    val colors = bulbColors()
    val haptics = LocalHaptics.current
    val activity = LocalContext.current as? Activity
    var game by remember { mutableStateOf(newCodeNamesGame()) }
    var showQr by remember { mutableStateOf(false) }
    var showResult by remember { mutableStateOf(true) }
    var exitRequested by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    // Seamless exit: portrait is requested the moment the player confirms,
    // the board fades out while the system rotates, then the overlay closes.
    fun exitGame() {
        if (closing) return
        closing = true
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    LaunchedEffect(closing) {
        if (closing) {
            delay(220)
            onClose()
        }
    }

    val closingAlpha by animateFloatAsState(
        targetValue = if (closing) 0f else 1f,
        animationSpec = tween(200),
        label = "closingFade",
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .blockOverflowTaps()
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(8.dp)
                .alpha(closingAlpha)
        ) {
            Row(Modifier.weight(1f)) {
                // The 6x4 word grid straight on the background, no wrapper card.
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.card.copy(alpha = if (colors.isDark) 0.35f else 0.5f))
                        .padding(8.dp),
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
                                    marked = index in game.selected,
                                    turnAccent = teamAccent(game.turn, colors.isDark),
                                    isDark = colors.isDark,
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

                // The control column.
                Column(
                    Modifier
                        .width(150.dp)
                        .fillMaxSize()
                        .padding(start = 12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TeamCounter(CodeNamesTeam.PURPLE, game.purpleOpened)
                        TeamCounter(CodeNamesTeam.GREEN, game.greenOpened)
                    }
                    Spacer(Modifier.height(8.dp))
                    TurnPill(game.turn)
                    Spacer(Modifier.height(14.dp))
                    ConfirmPill(
                        label = strings.codenamesConfirm,
                        lit = game.canConfirm,
                        onClick = {
                            haptics.impact(ImpactStrength.MEDIUM, 0.5f)
                            game.confirmSelection()
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    QrButton(title = strings.codenamesQrButton, onClick = { showQr = true })
                    Spacer(Modifier.height(14.dp))
                    ExitButton(title = strings.codenamesExit, onClick = {
                        if (game.isOver) exitGame() else exitRequested = true
                    })
                }
            }
        }

        // After "view board" a small pill brings the result dialog back.
        if (game.isOver && !showResult) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(StartAccent.copy(alpha = 0.9f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showResult = true },
                    )
                    .padding(horizontal = 22.dp, vertical = 9.dp),
            ) {
                Text(
                    strings.codenamesResultPill,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }
    }

    // Exit confirmation while the round is still going.
    if (exitRequested && !game.isOver) {
        BulbDialog(
            title = strings.codenamesExitTitle,
            confirmLabel = strings.codenamesExit,
            isDanger = true,
            secondaryLabel = strings.codenamesStay,
            onDismiss = { exitRequested = false },
            onConfirm = {
                exitRequested = false
                exitGame()
            },
        )
    }

    // The compact, team-colored result card.
    if (game.isOver && showResult) {
        val resultTitle = when {
            game.winner == CodeNamesTeam.PURPLE -> strings.codenamesWin(strings.teamPurple)
            game.winner == CodeNamesTeam.GREEN -> strings.codenamesWin(strings.teamGreen)
            game.assassinHitBy == CodeNamesTeam.PURPLE -> strings.codenamesAssassinHit(strings.teamPurple)
            else -> strings.codenamesAssassinHit(strings.teamGreen)
        }
        val resultAccent = when {
            game.winner == CodeNamesTeam.GREEN || game.assassinHitBy == CodeNamesTeam.GREEN ->
                teamAccent(CodeNamesTeam.GREEN, colors.isDark)
            else -> teamAccent(CodeNamesTeam.PURPLE, colors.isDark)
        }
        BulbDialog(
            title = resultTitle,
            titleColor = resultAccent,
            confirmLabel = strings.playAgain,
            onDismiss = { showResult = false },
            onConfirm = {
                game = newCodeNamesGame()
                showResult = true
            },
        ) {
            Spacer(Modifier.height(12.dp))
            ResultLink(strings.codenamesViewBoard) { showResult = false }
            ResultLink(strings.codenamesExit, color = BulbDanger) { exitGame() }
        }
    }

    // The board QR for the spymasters' phones, full-screen on white.
    if (showQr) {
        QrOverlay(payload = encodeBoard(game.cells), onClose = { showQr = false })
    }
}

// ---- QR overlay and viewer ----

/** Full-screen white sheet with the board QR for the spymasters to scan. */
@Composable
private fun QrOverlay(payload: String, onClose: () -> Unit) {
    val strings = bulbStrings()
    val bitmap = rememberQrBitmap(payload)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                bitmap?.let {
                    Box(
                        Modifier
                            .size(300.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = it,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    strings.codenamesQrCaption,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1C1C1E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 40.dp),
                )
            }
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = strings.close,
                tint = Color(0xFF1C1C1E),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(22.dp)
                    .size(26.dp)
                    .clickable(onClick = onClose),
            )
        }
    }
}

/** The spymasters' screen after scanning: the board with their words lit up. */
@Composable
private fun ViewerScreen(board: List<ViewerCell>, onClose: () -> Unit) {
    val colors = bulbColors()
    val strings = bulbStrings()

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.backMain)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(8.dp)
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card.copy(alpha = if (colors.isDark) 0.35f else 0.5f))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                board.chunked(BOARD_COLUMNS).forEach { row ->
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { cell ->
                            ViewerCellView(
                                cell = cell,
                                isDark = colors.isDark,
                                modifier = Modifier.weight(1f).fillMaxSize(),
                            )
                        }
                    }
                }
            }
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = strings.close,
                tint = colors.text.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(24.dp)
                    .clickable(onClick = onClose),
            )
        }
    }
}

/** A viewer tile: team words are highlighted, the assassin stays plain. */
@Composable
private fun ViewerCellView(cell: ViewerCell, isDark: Boolean, modifier: Modifier = Modifier) {
    val lit = cell.team == WordTeam.PURPLE || cell.team == WordTeam.GREEN
    val shape = RoundedCornerShape(16.dp)
    val fill by animateColorAsState(
        targetValue = when {
            lit -> cell.team.accent(isDark).copy(alpha = if (isDark) 0.22f else 0.15f)
            else -> if (isDark) Color(0xFF2C2C2E) else Color.White
        },
        animationSpec = tween(250),
        label = "viewerFill",
    )
    Box(
        modifier
            .clip(shape)
            .softDropShadow(cornerRadius = 16.dp, alpha = 0.12f, offsetY = 2.dp, blur = 5.dp)
            .background(fill)
            .border(
                width = if (lit) 1.5.dp else 0.dp,
                color = if (lit) cell.team.accent(isDark) else Color.Transparent,
                shape = shape,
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
            color = bulbColors().text.copy(alpha = 0.9f),
            maxLines = 2,
        )
    }
}

// ---- Shared pieces ----

/** One word tile: plain while hidden, outlined while marked, colored once revealed. */
@Composable
private fun CodeNamesCellView(
    cell: CodeNamesCell,
    marked: Boolean,
    turnAccent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)

    val fill by animateColorAsState(
        targetValue = when {
            cell.isRevealed && cell.team != WordTeam.NEUTRAL -> cell.team.accent(isDark).copy(alpha = if (isDark) 0.22f else 0.15f)
            cell.isRevealed -> if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF8E8E93).copy(alpha = 0.15f)
            marked -> turnAccent.copy(alpha = 0.12f)
            else -> if (isDark) Color(0xFF2C2C2E) else Color.White
        },
        animationSpec = tween(250),
        label = "cellFill",
    )
    val border by animateColorAsState(
        targetValue = when {
            cell.isRevealed -> cell.team.accent(isDark)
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
                    cell.isRevealed -> 1.5.dp
                    marked -> 2.dp
                    else -> 0.dp
                },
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

/** "● n/8" for one of the teams, bare on the background like the mockup. */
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

/** The violet confirm capsule: lit from the first marked word. */
@Composable
private fun ConfirmPill(label: String, lit: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .alpha(if (lit) 1f else 0.35f)
            .clip(RoundedCornerShape(50))
            .background(StartAccent)
            .glossyInnerShadows(cornerRadius = 24.dp, depth = 3.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = lit,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 12.dp),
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

/** The lilac QR capsule for the spymasters' join code. */
@Composable
private fun QrButton(title: String, onClick: () -> Unit) {
    val colors = bulbColors()
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(PurpleBright.copy(alpha = if (colors.isDark) 0.25f else 0.3f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** The quiet danger-tinted exit capsule. */
@Composable
private fun ExitButton(title: String, onClick: () -> Unit) {
    val colors = bulbColors()
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(BulbDanger.copy(alpha = 0.14f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = BulbDanger,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** A text action inside the result dialog ("view board", "exit"). */
@Composable
private fun ResultLink(title: String, color: Color = StartAccent, onClick: () -> Unit) {
    Text(
        title,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
    )
}
