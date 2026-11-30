package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.data.api.BackendConfig
import ru.nickzhirnoff2.bulbapp.models.ChallengeAttachment
import ru.nickzhirnoff2.bulbapp.models.ChallengeImage
import ru.nickzhirnoff2.bulbapp.models.CardType
import ru.nickzhirnoff2.bulbapp.ui.components.CroppedImage
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.theme.AuthError
import ru.nickzhirnoff2.bulbapp.ui.theme.DareCard
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.TruthCard
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings

/** What the game layer needs to know about the shared chrome. */
data class GameChromeContext(
    val headerRect: Rect?,
    val attachmentRect: Rect?,
    val isPhotoExpanded: Boolean,
)

/**
 * Colors of one game screen. In the dark theme the lightness flips per
 * challenge type, matching the design: truth gets a black play area with
 * white chrome, dare — a white area with black chrome.
 */
data class GamePalette(
    val isDark: Boolean,
    val type: CardType,
) {
    private val invert: Boolean get() = isDark && type == CardType.DARE

    val chrome: Color = if (invert) Color.Black else Color.White
    val content: Color = if (invert) Color.White else Color.Black
    val controlBackground: Color = if (invert) Color(0xFF2C2C2E) else Color(0xFFF7F7F7)
    val accent: Color = StartAccent

    fun background(type: CardType): Color = when (type) {
        CardType.TRUTH -> if (isDark) Color(0xFF0A0A0A) else TruthCard
        CardType.DARE -> if (isDark) Color.White else DareCard
    }
}

@Composable
fun rememberGamePalette(type: CardType): GamePalette {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    return remember(isDark, type) { GamePalette(isDark, type) }
}

/**
 * Shared frame of the Touch and Spin games: the background colored by the
 * challenge type, the header with the task (swipe for next/previous) and the
 * timer or photo attachment at the bottom. The actual game mechanics live in
 * the [gameLayer] slot underneath the header.
 */
@Composable
fun ChallengeGameScreen(
    deck: ChallengeDeck,
    onDismiss: () -> Unit,
    gameLayer: @Composable (GameChromeContext) -> Unit,
) {
    val challenge = deck.currentChallenge
    val palette = rememberGamePalette(challenge?.type ?: CardType.DARE)
    var isPhotoExpanded by rememberSaveable { mutableStateOf(false) }
    var headerRect by remember { mutableStateOf<Rect?>(null) }
    var attachmentRect by remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current

    LaunchedEffect(deck.currentIndex) { isPhotoExpanded = false }
    // Leaving the game flushes the stats and closes the session on the backend.
    DisposableEffect(deck) {
        onDispose { deck.finishOnLeave() }
    }

    val backgroundColor by animateColorAsState(
        targetValue = palette.background(challenge?.type ?: CardType.DARE),
        animationSpec = tween(300),
        label = "challengeBackground",
    )

    Box(Modifier.fillMaxSize().background(backgroundColor).blockOverflowTaps()) {
        gameLayer(
            GameChromeContext(
                headerRect = headerRect,
                attachmentRect = attachmentRect,
                isPhotoExpanded = isPhotoExpanded,
            )
        )

        if (challenge != null) {
            Column(Modifier.fillMaxSize()) {
                ChallengeHeader(
                    challenge = challenge,
                    palette = palette,
                    onExit = onDismiss,
                    onSwipeLeft = { deck.goNext() },
                    onSwipeRight = { deck.goPrevious() },
                    onPositioned = { headerRect = it },
                )

                Spacer(Modifier.weight(1f))

                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = attachmentBottomInset(challenge))
                        .onGloballyPositioned {
                            attachmentRect = Rect(
                                it.positionInRoot().x,
                                it.positionInRoot().y,
                                it.positionInRoot().x + it.size.width,
                                it.positionInRoot().y + it.size.height,
                            )
                        }
                ) {
                    key(challenge.id) {
                        when (val attachment = challenge.attachment) {
                            is ChallengeAttachment.Timer -> ChallengeTimerButton(
                                duration = attachment.seconds,
                                palette = palette,
                            )
                            is ChallengeAttachment.Photo -> ChallengePhotoView(
                                image = attachment.image,
                                palette = palette,
                                isExpanded = isPhotoExpanded,
                                onToggle = { isPhotoExpanded = !isPhotoExpanded },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Stable key helper mirroring SwiftUI's `.id(...)`. */
@Composable
private fun key(id: Any?, content: @Composable () -> Unit) {
    androidx.compose.runtime.key(id) { content() }
}

private fun attachmentBottomInset(challenge: ru.nickzhirnoff2.bulbapp.models.TouchChallenge): androidx.compose.ui.unit.Dp =
    when (challenge.attachment) {
        is ChallengeAttachment.Timer -> 32.dp
        is ChallengeAttachment.Photo -> 25.dp
    }

@Composable
private fun ChallengeHeader(
    challenge: ru.nickzhirnoff2.bulbapp.models.TouchChallenge,
    palette: GamePalette,
    onExit: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onPositioned: (Rect) -> Unit,
) {
    val strings = bulbStrings()
    var dragX by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                onPositioned(
                    Rect(
                        it.positionInRoot().x,
                        // The header visually extends under the status bar.
                        0f,
                        it.positionInRoot().x + it.size.width,
                        it.positionInRoot().y + it.size.height,
                    )
                )
            }
            .background(
                palette.chrome,
                RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragX = 0f },
                    onDragEnd = {
                        if (dragX < -50f) onSwipeLeft() else if (dragX > 50f) onSwipeRight()
                        dragX = 0f
                    },
                ) { change, dragAmount ->
                    if (change.isConsumed.not()) {
                        dragX += dragAmount
                    }
                }
            }
    ) {
        Column(
            Modifier
                .statusBarsPadding()
                .padding(top = 13.dp)
                .padding(bottom = 34.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(30.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onExit),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_chevron_left),
                        contentDescription = strings.exit,
                        tint = palette.content.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        strings.exit,
                        fontSize = 16.sp,
                        color = palette.content.copy(alpha = 0.7f),
                    )
                }

                Spacer(Modifier.weight(1f))

                ChallengeTypeChip(type = challenge.type, palette = palette)

                Spacer(Modifier.weight(1f))

                // Adding custom challenges arrives with the new backend.
                Box(
                    Modifier
                        .size(30.dp)
                        .background(palette.controlBackground.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        tint = palette.content,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                challenge.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 24.sp,
                color = palette.content,
                modifier = Modifier
                    .padding(top = 20.dp)
                    .padding(horizontal = 24.dp, vertical = 0.dp)
                    .padding(start = 0.dp, end = 0.dp),
            )
        }
    }
}

@Composable
private fun ChallengeTypeChip(type: CardType, palette: GamePalette) {
    val s = bulbStrings()
    val tint = palette.background(type)
    Box(
        Modifier
            .widthIn(min = 84.dp)
            .height(30.dp)
            .background(palette.chrome, RoundedCornerShape(50))
            .chipGlow(tint)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (type == CardType.TRUTH) s.truthChip else s.dareChip,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = palette.content,
            textAlign = TextAlign.Center,
        )
    }
}

/** Tinted inset glow of the type chip, like the reference inner shadows. */
private fun Modifier.chipGlow(tint: Color): Modifier = this.then(
    Modifier.glossyInnerShadows(cornerRadius = 15.dp, depth = 2.dp, topColor = tint, bottomColor = tint.copy(alpha = 0.5f))
)

/** The countdown capsule of timer challenges. */
@Composable
fun ChallengeTimerButton(duration: Int, palette: GamePalette) {
    var remaining by rememberSaveable { mutableIntStateOf(duration) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHaptics.current

    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (remaining > 0) {
            delay(1000)
            remaining -= 1
        }
        haptics.warning()
        remaining = duration
        isRunning = false
    }

    Row(
        Modifier
            .softDropShadow(cornerRadius = 22.dp)
            .background(palette.chrome, RoundedCornerShape(50))
            .glossyInnerShadows(cornerRadius = 22.dp, depth = 3.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (isRunning) {
                    remaining = duration
                    isRunning = false
                } else {
                    isRunning = true
                }
            }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(if (isRunning) R.drawable.ic_stop else R.drawable.ic_play),
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(24.dp),
        )
        Text(
            "%d:%02d".format(remaining / 60, remaining % 60),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

/** The photo attachment: collapsed into a button, springs open on tap. */
@Composable
fun ChallengePhotoView(
    image: ChallengeImage,
    palette: GamePalette,
    isExpanded: Boolean,
    onToggle: () -> Unit,
) {
    val strings = bulbStrings()
    val density = LocalDensity.current
    val collapsedWidth = 76.dp
    val collapsedHeight = 63.dp
    val expandedWidth = 318.dp
    val expandedHeight = 420.dp

    val progress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "photoExpand",
    )
    val width = androidx.compose.ui.unit.lerp(collapsedWidth, expandedWidth, progress)
    val height = androidx.compose.ui.unit.lerp(collapsedHeight, expandedHeight, progress)
    val corner = androidx.compose.ui.unit.lerp(32.dp, 28.dp, progress)

    Box(
        Modifier
            .size(width, height)
            .softDropShadow(cornerRadius = corner)
            .background(palette.chrome, RoundedCornerShape(corner))
            .glossyInnerShadows(cornerRadius = corner, depth = 3.dp)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.animation.Crossfade(
            targetState = isExpanded,
            animationSpec = tween(200),
            label = "photoContent",
        ) { expanded ->
            if (expanded) {
                ChallengePhoto(image = image, modifier = Modifier.fillMaxSize().padding(8.dp))
            } else {
                Icon(
                    painterResource(R.drawable.ic_photo),
                    contentDescription = strings.showPhoto,
                    tint = palette.accent,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

/** Challenge artwork lives in the drawables; no dynamic lookup needed. */
private val assetDrawables = mapOf(
    "challenge_1" to ru.nickzhirnoff2.bulbapp.R.drawable.challenge_1,
    "challenge_2" to ru.nickzhirnoff2.bulbapp.R.drawable.challenge_2,
)

@Composable
private fun ChallengePhoto(image: ChallengeImage, modifier: Modifier = Modifier) {
    when (image) {
        is ChallengeImage.Asset -> {
            val resId = assetDrawables[image.name] ?: 0
            if (resId != 0) {
                androidx.compose.foundation.Image(
                    painterResource(resId),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = modifier.clip(RoundedCornerShape(20.dp)),
                )
            }
        }
        is ChallengeImage.Remote -> {
            AsyncImage(
                model = BackendConfig.rewriteLocalUrl(image.url),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = modifier.clip(RoundedCornerShape(20.dp)),
            )
        }
    }
}
