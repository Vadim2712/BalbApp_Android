package ru.nickzhirnoff2.bulbapp.ui.startgame

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.data.AppEnvironment
import ru.nickzhirnoff2.bulbapp.data.api.ApiError
import ru.nickzhirnoff2.bulbapp.models.CardType
import ru.nickzhirnoff2.bulbapp.ui.game.ChallengeDeck
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDialog
import ru.nickzhirnoff2.bulbapp.ui.components.CroppedImage
import ru.nickzhirnoff2.bulbapp.ui.design.OptionGlow
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.optionBackground
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.theme.BackMain
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.TextPrimary
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings

/**
 * "Choose mode": the example deck, the Safe/Wild filter, the Truth/Dare rows
 * and the Touch/Spin tiles. `start` asks the backend to assemble the deck.
 */
@Composable
fun StartGameScreen(
    env: AppEnvironment,
    onClose: () -> Unit,
    onGameStarted: (SelectedSpinTouch, ChallengeDeck) -> Unit,
) {
    var selectedTypes by remember { mutableStateOf(setOf<CardType>()) }
    var safety by remember { mutableStateOf(SafetyMode.SAFE) }
    var mode by remember { mutableStateOf(SelectedSpinTouch.TOUCH) }
    var isStarting by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val strings = bulbStrings()

    fun startGame() {
        if (selectedTypes.isEmpty() || isStarting) return
        isStarting = true
        scope.launch {
            try {
                // Both rows — a mixed deck (the backend expects type null),
                // one row — only its own type.
                val batch = env.truthOrDareService.startSession(
                    type = if (selectedTypes.size == 1) selectedTypes.first() else null,
                    intensities = safety.intensities,
                )
                if (batch.cards.isEmpty()) {
                    batch.sessionId?.let { id ->
                        runCatching { env.truthOrDareService.endSession(id) }
                    }
                    errorMessage = strings.noCardsError
                } else {
                    onGameStarted(mode, ChallengeDeck(batch, env.truthOrDareService, scope))
                }
            } catch (e: ApiError) {
                errorMessage = e.displayMessage()
            } catch (e: Exception) {
                errorMessage = strings.somethingWentWrong
            }
            isStarting = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(bulbColors().backMain)
            .blockOverflowTaps()
            .topSafe()
            .verticalScroll(rememberScrollState())
    ) {
        Column(Modifier.padding(horizontal = 30.dp)) {
            Header(strings.chooseMode, onClose = onClose, modifier = Modifier.padding(top = 13.dp))

            ExampleCardsView(Modifier.padding(top = 49.dp))

            Spacer(Modifier.height(32.dp))

            SafetyModeView(selection = safety, onSelect = { safety = it })

            TruthDareView(
                selectedTypes = selectedTypes,
                onToggle = { type ->
                    selectedTypes = if (type in selectedTypes) selectedTypes - type else selectedTypes + type
                },
                modifier = Modifier.padding(top = 23.dp),
            )

            TouchSpinView(
                selected = mode,
                onSelect = { mode = it },
                modifier = Modifier.padding(top = 18.dp),
            )

            BulbButton(
                title = strings.start,
                enabled = selectedTypes.isNotEmpty(),
                isLoading = isStarting,
                height = 52.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, bottom = 4.dp),
                onClick = { startGame() },
            )
        }
    }

    if (errorMessage != null) {
        BulbDialog(
            title = strings.cantStartTitle,
            message = errorMessage.orEmpty(),
            onDismiss = { errorMessage = null },
        )
    }
}

@Composable
private fun Header(title: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val strings = bulbStrings()
    Box(
        modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Text(
            title,
            style = Type.sectionHeader,
            color = bulbColors().text,
            modifier = Modifier.align(Alignment.Center),
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(44.dp)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(R.drawable.ic_close),
                contentDescription = strings.close,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                    bulbColors().text.copy(alpha = 0.7f)
                ),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** The fixed example deck peeking above the settings. */
@Composable
private fun ExampleCardsView(modifier: Modifier = Modifier) {
    val strings = bulbStrings()
    val colors = bulbColors()
    val greenGlow = Color(171, 215, 60)

    Box(modifier) {
        // The second card of the deck peeks out from under the first one.
        Column(
            Modifier
                .padding(horizontal = 8.dp)
                .padding(top = 2.dp)
        ) {
            ExampleCard(
                text = strings.exampleDareText,
                fontSize = 17.sp,
                border = StartAccent.copy(alpha = 0.8f),
                glowColor = StartAccent.copy(alpha = 0.4f),
                fixedHeight = 106.dp,
            )
        }
        ExampleCard(
            text = strings.exampleTruthText,
            fontSize = 18.sp,
            // In the dark theme the border takes over the green glow of the light one.
            border = if (colors.isDark) greenGlow.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.6f),
            glowColor = greenGlow.copy(alpha = if (colors.isDark) 0.3f else 1f),
        )
    }
}

@Composable
private fun ExampleCard(
    text: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    border: Color,
    glowColor: Color,
    fixedHeight: androidx.compose.ui.unit.Dp? = null,
) {
    val colors = bulbColors()
    val shape = RoundedCornerShape(32.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (fixedHeight != null) Modifier.height(fixedHeight) else Modifier)
            .softDropShadow(cornerRadius = 32.dp)
            .clip(shape)
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 32.dp, depth = 4.dp)
            .border(2.dp, border, shape)
    ) {
        Text(
            text,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            lineHeight = 21.sp,
            color = colors.text.copy(alpha = 0.9f),
            modifier = Modifier
                .padding(start = 20.dp, end = 21.dp, top = 19.dp, bottom = 21.dp),
        )
    }
}

/** Safe / Wild pills. */
@Composable
private fun SafetyModeView(selection: SafetyMode, onSelect: (SafetyMode) -> Unit) {
    val strings = bulbStrings()
    Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        SafetyPill(strings.safe, selection == SafetyMode.SAFE, Modifier.weight(1f)) { onSelect(SafetyMode.SAFE) }
        SafetyPill(strings.wild, selection == SafetyMode.WILD, Modifier.weight(1f)) { onSelect(SafetyMode.WILD) }
    }
}

@Composable
private fun SafetyPill(title: String, isSelected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val colors = bulbColors()
    val fill by animateColorAsState(
        targetValue = if (isSelected) colors.fieldFocus else colors.card,
        animationSpec = tween(200),
        label = "safetyFill",
    )
    val glowStrength by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(200),
        label = "safetyGlow",
    )
    Box(
        modifier
            .height(60.dp)
            .optionBackground(
                fill = fill,
                cornerRadius = 32.dp,
                glow = OptionGlow.Soft,
                glowStrength = glowStrength,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = colors.text,
            modifier = Modifier.padding(top = 19.dp),
        )
    }
}

/** Truth / Dare rows; each row toggles independently. */
@Composable
private fun TruthDareView(
    selectedTypes: Set<CardType>,
    onToggle: (CardType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = bulbStrings()
    val shape = RoundedCornerShape(32.dp)
    val colors = bulbColors()
    Column(
        modifier
            .softDropShadow(cornerRadius = 32.dp, alpha = 0.1f, offsetY = 2.dp, blur = 4.dp)
            .clip(shape)
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 32.dp)
    ) {
        TruthDareRow(
            type = CardType.TRUTH,
            title = strings.truth,
            isSelected = CardType.TRUTH in selectedTypes,
            onToggle = onToggle,
            topRounded = true,
        ) {
            CroppedImage(
                res = R.drawable.start_lips,
                frameWidth = 76.dp, frameHeight = 52.dp,
                imageX = (-65.44).dp, imageY = (-71.17).dp,
                imageWidth = 206.89.dp, imageHeight = 195.40.dp,
            )
        }

        // The divider sits right under the Truth row.
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(bulbColors().text.copy(alpha = if (bulbColors().isDark) 0.3f else 0.5f))
        )

        TruthDareRow(
            type = CardType.DARE,
            title = strings.dare,
            isSelected = CardType.DARE in selectedTypes,
            onToggle = onToggle,
            topRounded = false,
        ) {
            CroppedImage(
                res = R.drawable.start_eye,
                frameWidth = 76.dp, frameHeight = 56.dp,
                imageX = (-58.07).dp, imageY = (-61.28).dp,
                imageWidth = 192.14.dp, imageHeight = 180.68.dp,
            )
        }
    }
}

@Composable
private fun TruthDareRow(
    type: CardType,
    title: String,
    isSelected: Boolean,
    onToggle: (CardType) -> Unit,
    topRounded: Boolean,
    icon: @Composable () -> Unit,
) {
    val rowShape = if (topRounded) {
        RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    } else {
        RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    }
    val glowStrength by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(200),
        label = "rowGlow",
    )

    Box(
        Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(rowShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onToggle(type) }
    ) {
        // Accent wash, rim and halo of the selected row. The highlight follows
        // the row's real shape — square at the junction — so it covers the
        // whole button without clipped stubs where the rows meet.
        if (glowStrength > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .optionBackground(
                        fill = Color.Transparent,
                        cornerRadius = 32.dp,
                        glow = OptionGlow.Soft,
                        glowStrength = glowStrength,
                        cornerShape = rowShape,
                    )
            )
        }
        Box(Modifier.offset(x = 19.dp, y = if (topRounded) 15.dp else 12.dp)) { icon() }
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = bulbColors().text,
            modifier = Modifier.offset(
                x = (if (topRounded) 117 else 120).dp,
                y = (if (topRounded) 30 else 28).dp,
            ),
        )
    }
}

/** Touch / Spin tiles. */
@Composable
private fun TouchSpinView(selected: SelectedSpinTouch, onSelect: (SelectedSpinTouch) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        ModeTile(SelectedSpinTouch.TOUCH, selected == SelectedSpinTouch.TOUCH, Modifier.weight(1f)) { onSelect(SelectedSpinTouch.TOUCH) }
        ModeTile(SelectedSpinTouch.SPIN, selected == SelectedSpinTouch.SPIN, Modifier.weight(1f)) { onSelect(SelectedSpinTouch.SPIN) }
    }
}

@Composable
private fun ModeTile(option: SelectedSpinTouch, isSelected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val strings = bulbStrings()
    var tileSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    // Artwork positions are taken from a 160pt reference tile — scale in dp.
    val scale = with(density) {
        if (tileSize.width > 0) tileSize.width.toDp().value / 160f else 1f
    }
    val glowStrength by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(200),
        label = "modeGlow",
    )

    Box(
        modifier
            .aspectRatio(1f)
            .optionBackground(
                fill = bulbColors().card,
                cornerRadius = 32.dp,
                glow = OptionGlow.Strong,
                glowStrength = glowStrength,
            )
            .onSizeChanged { tileSize = it }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
            )
    ) {
        Box(Modifier.matchParentSize()) {
            if (option == SelectedSpinTouch.TOUCH) {
                CroppedImage(
                    res = R.drawable.start_hand_shadow,
                    frameWidth = 29.dp * scale, frameHeight = 8.dp * scale,
                    imageX = (-22).dp * scale, imageY = (-50.23).dp * scale,
                    imageWidth = 75.dp * scale, imageHeight = 70.45.dp * scale,
                    modifier = Modifier.offset(x = 48.dp * scale, y = 105.dp * scale),
                )
                CroppedImage(
                    res = R.drawable.start_hand,
                    frameWidth = 101.dp * scale, frameHeight = 76.dp * scale,
                    imageX = (-41).dp * scale, imageY = (-14).dp * scale,
                    imageWidth = 141.58.dp * scale, imageHeight = 133.dp * scale,
                    modifier = Modifier.offset(x = 59.dp * scale, y = 24.dp * scale),
                )
            } else {
                Image(
                    painterResource(R.drawable.start_bottle),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .offset(
                            x = (75.45f * scale - 146.977f * scale / 2f).dp,
                            y = (79.95f * scale - 138.069f * scale / 2f).dp,
                        )
                        .size(146.977.dp * scale, 138.069.dp * scale)
                        .graphicsLayer { rotationZ = -7.43f },
                )
            }

            Text(
                if (option == SelectedSpinTouch.TOUCH) strings.touch else strings.spin,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = bulbColors().text,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = 125.dp * scale),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
