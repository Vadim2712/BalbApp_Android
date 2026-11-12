package ru.nickzhirnoff2.bulbapp.ui.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.data.AppEnvironment
import ru.nickzhirnoff2.bulbapp.data.api.ApiError
import ru.nickzhirnoff2.bulbapp.models.Avatar
import ru.nickzhirnoff2.bulbapp.models.AvatarColor
import ru.nickzhirnoff2.bulbapp.models.AvatarIcon
import ru.nickzhirnoff2.bulbapp.models.UserProfile
import ru.nickzhirnoff2.bulbapp.ui.components.AvatarView
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.theme.BackMain
import ru.nickzhirnoff2.bulbapp.ui.theme.BackgroundButCateg
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.TextPrimary
import ru.nickzhirnoff2.bulbapp.ui.theme.Type

private val ProfileBackdrop = Color(0xFFB3B3B3)
private val PickerTint = Color(0xFFF3F3F3)
private val FadeColor = Color(0xFFF8F8F8)

/**
 * Profile: the gray backdrop with the white sheet — avatar, settings rows and
 * the logout. The avatar picker overlays the sheet blurred.
 */
@Composable
fun ProfileScreen(
    env: AppEnvironment,
    onClose: () -> Unit,
    onOpenMyCards: () -> Unit,
) {
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var isAvatarPickerVisible by rememberSaveable { mutableStateOf(false) }
    var resetMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val avatar by env.avatarStore.avatar.collectAsState()
    val scope = rememberCoroutineScopeCompat()

    LaunchedEffect(Unit) {
        try {
            profile = env.profileService.fetchCurrentProfile()
        } catch (_: Exception) {
            // The rows simply stay empty.
        }
    }

    Box(Modifier.fillMaxSize().background(ProfileBackdrop).blockOverflowTaps()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 51.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(BackMain)
                .then(if (isAvatarPickerVisible) Modifier.blur(7.5.dp) else Modifier)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 30.dp, start = 22.dp, end = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Profile",
                    style = Type.sectionHeader,
                    color = TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = "Close",
                    tint = TextPrimary.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onClose),
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AvatarView(
                    avatar = avatar,
                    size = 82.dp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { isAvatarPickerVisible = true },
                )
                Text(
                    "change",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = StartAccent,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { isAvatarPickerVisible = true },
                )
            }

            SettingsCard(
                profile = profile,
                onResetPassword = {
                    resetMessage = "Password reset isn't available yet. It's coming in one of the next updates."
                },
                onOpenMyCards = onOpenMyCards,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 34.dp, start = 22.dp, end = 22.dp),
            )

            Spacer(Modifier.weight(1f))

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        scope.launch {
                            runCatching { env.profileService.logout() }
                            onClose()
                        }
                    }
                    .align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_logout),
                    contentDescription = null,
                    tint = Color.Red,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text("Log out", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.Red)
            }
        }

        AnimatedVisibility(
            visible = isAvatarPickerVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            label = "avatarPicker",
        ) {
            AvatarPickerView(
                initialAvatar = avatar,
                onSave = { value ->
                    env.avatarStore.save(value)
                    isAvatarPickerVisible = false
                },
                onCancel = { isAvatarPickerVisible = false },
            )
        }
    }

    if (resetMessage != null) {
        AlertDialog(
            onDismissRequest = { resetMessage = null },
            title = { Text("Reset password") },
            text = { Text(resetMessage.orEmpty()) },
            confirmButton = { TextButton(onClick = { resetMessage = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun rememberCoroutineScopeCompat() = androidx.compose.runtime.rememberCoroutineScope()

/** The settings rows card: rounded 32, dividers and inner volume. */
@Composable
private fun SettingsCard(
    profile: UserProfile?,
    onResetPassword: () -> Unit,
    onOpenMyCards: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(32.dp)
    Column(
        modifier
            .clip(shape)
            .background(BackgroundButCateg)
            .glossyInnerShadows(cornerRadius = 32.dp)
    ) {
        SettingsRow(R.drawable.ic_person, "Name", value = profile?.username.orEmpty())
        Divider()
        SettingsRow(R.drawable.ic_email, "Email", value = profile?.email.orEmpty())
        Divider()
        SettingsRow(R.drawable.ic_key, "Reset password", onClick = onResetPassword)
        Divider()
        SettingsRow(R.drawable.ic_cards, "My cards", onClick = onOpenMyCards)
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(TextPrimary.copy(alpha = 0.2f))
    )
}

@Composable
private fun SettingsRow(
    iconRes: Int,
    title: String,
    value: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 23.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = TextPrimary, modifier = Modifier.size(17.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
        Spacer(Modifier.weight(1f))
        if (value != null) {
            Text(
                value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Avatar picker: the horizontal ribbon of colors and the vertical ribbon of
 * icons crossing in the center, with edge fades and the save capsule.
 */
@Composable
fun AvatarPickerView(
    initialAvatar: Avatar,
    onSave: (Avatar) -> Unit,
    onCancel: () -> Unit,
) {
    var selectedIcon by remember { mutableStateOf(initialAvatar.icon) }
    var selectedColor by remember { mutableStateOf(initialAvatar.color) }

    val colors = AvatarColor.entries
    val icons = AvatarIcon.entries
    val colorPager = rememberPagerState(initialPage = colors.indexOf(selectedColor)) { colors.size }
    val iconPager = rememberPagerState(initialPage = icons.indexOf(selectedIcon)) { icons.size }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(colorPager.currentPage) { selectedColor = colors[colorPager.currentPage] }
    LaunchedEffect(iconPager.currentPage) { selectedIcon = icons[iconPager.currentPage] }

    val colorSize = 128.dp
    val colorSpacing = 6.5.dp
    val iconSize = 87.dp
    val iconSpacing = 43.dp
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current

    Box(Modifier.fillMaxSize()) {
        // Tint over the blurred profile sheet.
        Box(Modifier.fillMaxSize().background(PickerTint.copy(alpha = 0.6f)))

        // Horizontal ribbon of colors, the centered circle is the selection.
        HorizontalPager(
            state = colorPager,
            pageSize = androidx.compose.foundation.pager.PageSize.Fixed(colorSize),
            pageSpacing = colorSpacing,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = ((configuration.screenWidthDp - colorSize.value) / 2).dp,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
        ) { page ->
            val distance = kotlin.math.abs(page - colorPager.settledPage)
            val scale = when (distance) {
                0 -> 1f
                1 -> 0.75f
                else -> 0.63f
            }
            val animatedScale by animateFloatAsState(scale, tween(200), label = "colorScale")
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        scope.launch { colorPager.animateScrollToPage(page) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(colorSize)
                        .graphicsLayer { scaleX = animatedScale; scaleY = animatedScale }
                        .background(Color(colors[page].hex), CircleShape)
                        .softDropShadow(cornerRadius = colorSize / 2, alpha = 0.15f, offsetY = 4.dp, blur = 7.5.dp),
                )
            }
        }

        // Vertical ribbon of icons.
        VerticalPager(
            state = iconPager,
            pageSize = androidx.compose.foundation.pager.PageSize.Fixed(iconSize),
            pageSpacing = iconSpacing,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                vertical = ((configuration.screenHeightDp - iconSize.value) / 2).dp,
            ),
            modifier = Modifier
                .align(Alignment.Center)
                .width(140.dp),
        ) { page ->
            val distance = kotlin.math.abs(page - iconPager.settledPage)
            val scale = when (distance) {
                0 -> 1f
                1 -> 0.85f
                2 -> 0.72f
                else -> 0.62f
            }
            val opacity = if (distance <= 2) 1f else 0f
            val animatedScale by animateFloatAsState(scale, tween(200), label = "iconScale")
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        scope.launch { iconPager.animateScrollToPage(page) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(iconDrawable(icons[page])),
                    contentDescription = null,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            alpha = opacity
                        },
                )
            }
        }

        // Edge fades so the neighbors sink into the background.
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .alpha(0.7f)
                    .background(Brush.verticalGradient(listOf(FadeColor, FadeColor.copy(alpha = 0f))))
                    .align(Alignment.TopCenter)
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .alpha(0.7f)
                    .background(
                        Brush.verticalGradient(
                            0f to FadeColor.copy(alpha = 0f),
                            0.57f to FadeColor,
                            1f to FadeColor,
                        )
                    )
                    .align(Alignment.BottomCenter)
            )
            Box(
                Modifier
                    .width(76.dp)
                    .fillMaxSize()
                    .alpha(0.7f)
                    .background(Brush.horizontalGradient(listOf(FadeColor, FadeColor.copy(alpha = 0f))))
                    .align(Alignment.CenterStart)
            )
            Box(
                Modifier
                    .width(76.dp)
                    .fillMaxSize()
                    .alpha(0.7f)
                    .background(Brush.horizontalGradient(listOf(FadeColor.copy(alpha = 0f), FadeColor)))
                    .align(Alignment.CenterEnd)
            )
        }

        // Close cross and the save capsule.
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 60.dp, start = 22.dp, end = 22.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = "Close",
                    tint = TextPrimary.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onCancel),
                )
            }
            Spacer(Modifier.weight(1f))
            BulbButton(
                title = "save",
                height = 52.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 31.dp, vertical = 31.dp),
                onClick = { onSave(Avatar(selectedIcon, selectedColor)) },
            )
        }
    }
}

private fun iconDrawable(icon: AvatarIcon): Int = when (icon) {
    AvatarIcon.WALKER -> R.drawable.avatar_walker
    AvatarIcon.SURFBOARD -> R.drawable.avatar_surfboard
    AvatarIcon.ALIEN -> R.drawable.avatar_alien
    AvatarIcon.TEDDY -> R.drawable.avatar_teddy
    AvatarIcon.DAISY -> R.drawable.avatar_daisy
    AvatarIcon.MUSHROOM -> R.drawable.avatar_mushroom
    AvatarIcon.MANEKI -> R.drawable.avatar_maneki
}
