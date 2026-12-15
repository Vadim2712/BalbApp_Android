package ru.nickzhirnoff2.bulbapp.ui.profile
import kotlin.math.abs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import ru.nickzhirnoff2.bulbapp.models.ProfileAssessment
import ru.nickzhirnoff2.bulbapp.models.UserProfile
import ru.nickzhirnoff2.bulbapp.ui.components.AvatarView
import ru.nickzhirnoff2.bulbapp.ui.components.BulbDialog
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.design.blockOverflowTaps
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors

import ru.nickzhirnoff2.bulbapp.ui.theme.AuthError
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguage
import ru.nickzhirnoff2.bulbapp.data.LanguageStore
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings

private val ProfileBackdropLight = Color(0xFFB3B3B3)
private val PickerTintLight = Color(0xFFF3F3F3)
private val FadeColorLight = Color(0xFFF8F8F8)

/** The gray backdrop behind the profile sheet follows the theme. */
@Composable
private fun profileBackdrop(): Color =
    if (bulbColors().isDark) Color(0xFF1C1C1E) else ProfileBackdropLight

/** The tint over the blurred sheet follows the theme. */
@Composable
private fun pickerTint(): Color =
    if (bulbColors().isDark) Color.Black.copy(alpha = 0.6f) else PickerTintLight.copy(alpha = 0.6f)

/** The ribbon edge-fade color follows the theme. */
@Composable
private fun fadeColor(): Color = bulbColors().fade

/**
 * Profile: the gray backdrop with the white sheet — avatar, settings rows and
 * the logout. The avatar picker overlays the sheet blurred.
 */
@Composable
fun ProfileScreen(
    env: AppEnvironment,
    languageStore: LanguageStore,
    onClose: () -> Unit,
    onOpenMyCards: () -> Unit,
) {
    val strings = bulbStrings()
    val language by languageStore.language.collectAsState(initial = AppLanguage.SYSTEM)
    var isAvatarPickerVisible by rememberSaveable { mutableStateOf(false) }
    var resetMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var editingField by remember { mutableStateOf<String?>(null) } // "name" | "email"
    val localAvatar by env.avatarStore.avatar.collectAsState()
    // The backend avatar index is the source of truth once the profile lands.
    val avatar = env.profile?.let { Avatar.fromIndex(it.avatarIndex) } ?: localAvatar
    val scope = rememberCoroutineScopeCompat()
    val profile = env.profile

    LaunchedEffect(Unit) {
        try {
            env.profile = env.profileService.fetchCurrentProfile()
        } catch (_: Exception) {
            // The rows simply stay empty.
        }
    }

    Box(Modifier.fillMaxSize().background(profileBackdrop()).blockOverflowTaps()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 51.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(bulbColors().backMain)
                .verticalScroll(rememberScrollState())
                .then(if (isAvatarPickerVisible) Modifier.blur(7.5.dp) else Modifier)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 30.dp, start = 22.dp, end = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.profile,
                    style = Type.sectionHeader,
                    color = bulbColors().text,
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = strings.close,
                    tint = bulbColors().text.copy(alpha = 0.7f),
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
                    strings.change,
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

            // The cross-test assessment: visible axes plus the AI narrative.
            var assessment by remember { mutableStateOf<ProfileAssessment?>(null) }
            var assessmentBusy by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                assessment = runCatching { env.testsService.fetchProfile() }.getOrNull()
            }
            // The profile pipeline tracks the chosen UI language.
            LaunchedEffect(language) {
                if (language != AppLanguage.SYSTEM) {
                    runCatching {
                        env.testsService.updateLanguage(language.resolve(java.util.Locale.getDefault().language))
                    }
                }
            }

            assessment?.let { assessmentData ->
                ProfileAssessmentCard(
                    assessment = assessmentData,
                    busy = assessmentBusy,
                    onRefresh = {
                        if (!assessmentBusy) {
                            assessmentBusy = true
                            scope.launch {
                                val updated = runCatching {
                                    env.testsService.refreshProfileExplanation()
                                }.getOrNull()
                                assessmentBusy = false
                                if (updated != null) {
                                    assessment = if (updated.axes.isEmpty()) {
                                        assessmentData.copy(
                                            analysisParagraphs = updated.analysisParagraphs,
                                            canRegenerate = updated.canRegenerate,
                                        )
                                    } else {
                                        updated
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, start = 22.dp, end = 22.dp),
                )
            }

            SettingsCard(
                profile = profile,
                languageValue = when (language) {
                    AppLanguage.SYSTEM -> strings.systemLanguage
                    AppLanguage.ENGLISH -> "English"
                    AppLanguage.RUSSIAN -> "Русский"
                },
                onResetPassword = {
                    resetMessage = strings.resetUnavailable
                },
                onOpenMyCards = onOpenMyCards,
                onEditName = { editingField = "name" },
                onEditEmail = { editingField = "email" },
                onEditLanguage = { editingField = "lang" },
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
                            env.profile = null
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
                Text(strings.logOut, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.Red)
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
        BulbDialog(
            title = strings.resetPassword,
            message = resetMessage.orEmpty(),
            onDismiss = { resetMessage = null },
        )
    }

    if (editingField == "lang") {
        LanguageDialog(
            languageStore = languageStore,
            selected = language,
            onDismiss = { editingField = null },
        )
    }
    if (editingField == "name") {
        EditValueDialog(
            title = strings.changeNickname,
            placeholder = strings.nicknamePlaceholder,
            initialValue = profile?.username.orEmpty(),
            hint = strings.nicknameHint,
            isValid = { value ->
                value.length in 3..32 && value.all { it.code < 128 && it.isLetterOrDigit() }
            },
            onDismiss = { editingField = null },
        ) { value ->
            // Instant local feedback, then the server copy wins: on a failure
            // (e.g. username taken) the local edit simply stays until reload.
            env.updateProfile(username = value)
            editingField = null
            scope.launch {
                val updated = runCatching {
                    env.profileService.updateProfile(username = value)
                }.getOrNull()
                if (updated != null) env.profile = updated
            }
        }
    }
    if (editingField == "email") {
        EditValueDialog(
            title = strings.changeEmail,
            placeholder = strings.emailPlaceholder,
            initialValue = profile?.email.orEmpty(),
            hint = strings.emailChangeHint,
            isValid = { value -> value.isPlausibleEmail() },
            onDismiss = { editingField = null },
        ) { value ->
            env.updateProfile(email = value)
            editingField = null
        }
    }
}

/**
 * The nickname/e-mail editor. Saving updates the profile locally; the
 * confirmation code flow ships together with the backend PATCH.
 */
@Composable
private fun EditValueDialog(
    title: String,
    placeholder: String,
    initialValue: String,
    hint: String,
    isValid: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val strings = bulbStrings()
    var value by remember { mutableStateOf(initialValue) }
    val trimmed = value.trim()
    val canSave = trimmed != initialValue && isValid(trimmed)

    BulbDialog(
        title = title,
        confirmLabel = "Save",
        confirmEnabled = canSave,
        secondaryLabel = "Cancel",
        onDismiss = onDismiss,
        onConfirm = { onSave(trimmed) },
    ) {
        Spacer(Modifier.height(14.dp))
        Column {
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = { value = it },
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = bulbColors().text,
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(StartAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bulbColors().fieldFocus, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (trimmed.isEmpty()) hint
                else if (!isValid(trimmed)) strings.doesntMatchYet
                else hint,
                fontSize = 13.sp,
                color = if (trimmed.isNotEmpty() && !isValid(trimmed)) {
                    ru.nickzhirnoff2.bulbapp.ui.theme.AuthError
                } else {
                    bulbColors().textSecondary
                },
            )
        }
    }
}

/** Rough client-side e-mail check, mirrors the auth flow. */
private fun String.isPlausibleEmail(): Boolean {
    val parts = split("@")
    if (parts.size != 2) return false
    val local = parts[0]
    val domain = parts[1]
    return local.isNotEmpty() && domain.contains(".") &&
        !domain.endsWith(".") && !contains(" ")
}

@Composable
private fun rememberCoroutineScopeCompat() = androidx.compose.runtime.rememberCoroutineScope()

/** The settings rows card: rounded 32, dividers and inner volume. */
@Composable
private fun SettingsCard(
    profile: UserProfile?,
    languageValue: String,
    onResetPassword: () -> Unit,
    onOpenMyCards: () -> Unit,
    onEditName: () -> Unit,
    onEditEmail: () -> Unit,
    onEditLanguage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = bulbStrings()
    val shape = RoundedCornerShape(32.dp)
    Column(
        modifier
            .clip(shape)
            .background(bulbColors().card)
            .glossyInnerShadows(cornerRadius = 32.dp)
    ) {
        SettingsRow(R.drawable.ic_person, strings.name, value = profile?.username.orEmpty(), onClick = onEditName)
        Divider()
        SettingsRow(R.drawable.ic_email, strings.email, value = profile?.email.orEmpty(), onClick = onEditEmail)
        Divider()
        SettingsRow(R.drawable.ic_key, strings.resetPassword, onClick = onResetPassword)
        Divider()
        SettingsRow(R.drawable.ic_cards, strings.myCards, onClick = onOpenMyCards)
        Divider()
        SettingsRow(R.drawable.ic_language, strings.language, value = languageValue, onClick = onEditLanguage)
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(bulbColors().text.copy(alpha = 0.2f))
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
        Icon(painterResource(iconRes), contentDescription = null, tint = bulbColors().text, modifier = Modifier.size(17.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = bulbColors().text)
        Spacer(Modifier.weight(1f))
        if (value != null) {
            Text(
                value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = bulbColors().text,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Avatar picker: the horizontal ribbon of colors and the vertical ribbon of
 * icons crossing in the center, with edge fades and the save capsule.
 * Page scales are computed inside graphicsLayer from the continuous pager
 * position — no recomposition while swiping, so the ribbons stay smooth on
 * mid-range devices.
 */
@Composable
fun AvatarPickerView(
    initialAvatar: Avatar,
    onSave: (Avatar) -> Unit,
    onCancel: () -> Unit,
) {
    val strings = bulbStrings()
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
        Box(Modifier.fillMaxSize().background(pickerTint()))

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
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        scope.launch { colorPager.scrollToPage(page) }
                        selectedColor = colors[page]
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(colorSize)
                        .graphicsLayer {
                            val distance =
                                abs(page - (colorPager.currentPage + colorPager.currentPageOffsetFraction))
                            val scale = ribbonsScale(distance)
                            scaleX = scale
                            scaleY = scale
                        }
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
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        scope.launch { iconPager.scrollToPage(page) }
                        selectedIcon = icons[page]
                    },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(iconDrawable(icons[page])),
                    contentDescription = null,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            val distance =
                                abs(page - (iconPager.currentPage + iconPager.currentPageOffsetFraction))
                            scaleX = ribbonsScale(distance, iconSteps)
                            scaleY = ribbonsScale(distance, iconSteps)
                            alpha = if (distance <= 2.5f) 1f else 0f
                        },
                )
            }
        }

        // Edge fades so the neighbors sink into the background.
        val fade = fadeColor()
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .alpha(0.7f)
                    .background(Brush.verticalGradient(listOf(fade, fade.copy(alpha = 0f))))
                    .align(Alignment.TopCenter)
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .alpha(0.7f)
                    .background(
                        Brush.verticalGradient(
                            0f to fade.copy(alpha = 0f),
                            0.57f to fade,
                            1f to fade,
                        )
                    )
                    .align(Alignment.BottomCenter)
            )
            Box(
                Modifier
                    .width(76.dp)
                    .fillMaxSize()
                    .alpha(0.7f)
                    .background(Brush.horizontalGradient(listOf(fade, fade.copy(alpha = 0f))))
                    .align(Alignment.CenterStart)
            )
            Box(
                Modifier
                    .width(76.dp)
                    .fillMaxSize()
                    .alpha(0.7f)
                    .background(Brush.horizontalGradient(listOf(fade.copy(alpha = 0f), fade)))
                    .align(Alignment.CenterEnd)
            )
        }

        // Close cross and the save capsule.
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .topSafe()
                    .padding(top = 60.dp, start = 22.dp, end = 22.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = strings.close,
                    tint = bulbColors().text.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onCancel),
                )
            }
            Spacer(Modifier.weight(1f))
            BulbButton(
                title = strings.save,
                height = 52.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 31.dp, vertical = 31.dp),
                onClick = { onSave(Avatar(selectedIcon, selectedColor)) },
            )
        }
    }
}

private val colorScaleSteps = listOf(1f, 0.75f, 0.63f)
private val iconSteps = listOf(1f, 0.85f, 0.72f, 0.62f)

/** Smoothly interpolates the discrete design scales by the fractional distance. */
private fun ribbonsScale(distance: Float, steps: List<Float> = colorScaleSteps): Float {
    val clamped = distance.coerceIn(0f, (steps.size - 1).toFloat())
    val index = clamped.toInt()
    val fraction = clamped - index
    val from = steps[index]
    val to = steps[(index + 1).coerceAtMost(steps.size - 1)]
    return from + (to - from) * fraction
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


/** In-app language picker: tapping a row applies it immediately and closes. */
@Composable
private fun LanguageDialog(
    languageStore: LanguageStore,
    selected: AppLanguage,
    onDismiss: () -> Unit,
) {
    val strings = bulbStrings()
    val scope = rememberCoroutineScopeCompat()

    BulbDialog(
        title = strings.language,
        confirmLabel = strings.cancelAction,
        onDismiss = onDismiss,
    ) {
        Spacer(Modifier.height(14.dp))
        LanguageOption(strings.systemLanguage, selected == AppLanguage.SYSTEM) {
            scope.launch { languageStore.set(AppLanguage.SYSTEM) }
            onDismiss()
        }
        LanguageOption("English", selected == AppLanguage.ENGLISH) {
            scope.launch { languageStore.set(AppLanguage.ENGLISH) }
            onDismiss()
        }
        LanguageOption("Русский", selected == AppLanguage.RUSSIAN) {
            scope.launch { languageStore.set(AppLanguage.RUSSIAN) }
            onDismiss()
        }
    }
}

/** One selectable row of the language picker. */
@Composable
private fun LanguageOption(title: String, isSelected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) bulbColors().fieldFocus else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = bulbColors().text,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) {
            Icon(
                painterResource(R.drawable.ic_check_circle),
                contentDescription = null,
                tint = StartAccent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}


/** Profile assessment card: the visible axes plus the saved AI narrative. */
private val assessmentBarColors = listOf(
    Color(0xFF8A5ACA),
    Color(0xFF5EA8F5),
    Color(0xFFB9B9B9),
    Color(0xFFE0995C),
    Color(0xFFF2C94C),
)

@Composable
private fun ProfileAssessmentCard(
    assessment: ProfileAssessment,
    busy: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = bulbStrings()
    val colors = bulbColors()
    Column(
        modifier
            .softDropShadow(cornerRadius = 24.dp, alpha = 0.12f, offsetY = 3.dp, blur = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .glossyInnerShadows(cornerRadius = 24.dp)
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        if (assessment.axes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                assessment.axes.forEachIndexed { index, axis ->
                    val tint = assessmentBarColors[index % assessmentBarColors.size]
                    Column {
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                axis.axis,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                axis.score.toString(),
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
                                    .fillMaxWidth(axis.score.coerceIn(0, 100) / 100f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.6f), tint))),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            strings.aiSection,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text,
        )
        Spacer(Modifier.height(8.dp))

        when {
            busy -> Text(strings.aiPending, fontSize = 14.sp, lineHeight = 20.sp, color = colors.textSecondary)
            assessment.analysisParagraphs.isNotEmpty() -> Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                assessment.analysisParagraphs.forEach { paragraph ->
                    Text(
                        paragraph,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = colors.textSecondary,
                    )
                }
            }
            !assessment.canRegenerate -> Text(
                strings.aiInsufficient,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.textSecondary,
            )
            else -> BulbButton(
                title = strings.aiRequest,
                height = 44.dp,
                onClick = onRefresh,
            )
        }
    }
}
