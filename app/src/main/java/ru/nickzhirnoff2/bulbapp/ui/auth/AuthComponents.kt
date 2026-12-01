package ru.nickzhirnoff2.bulbapp.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nickzhirnoff2.bulbapp.R
import ru.nickzhirnoff2.bulbapp.ui.design.OptionGlow
import ru.nickzhirnoff2.bulbapp.ui.design.optionBackground
import ru.nickzhirnoff2.bulbapp.ui.design.topSafe
import ru.nickzhirnoff2.bulbapp.ui.theme.AuthError
import ru.nickzhirnoff2.bulbapp.ui.theme.AuthSuccess
import ru.nickzhirnoff2.bulbapp.ui.theme.BackgroundButCateg
import ru.nickzhirnoff2.bulbapp.ui.theme.BackMain
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.TextPrimary
import ru.nickzhirnoff2.bulbapp.ui.theme.Type
import ru.nickzhirnoff2.bulbapp.ui.i18n.bulbStrings

/** Registration progress: current step number and the total count. */
data class StepProgress(val current: Int, val total: Int)

/**
 * Shared scaffold of the sign-in/sign-up screens: top bar with back and
 * close, step progress, title, subtitle, fields and the button that rides
 * above the keyboard.
 */
@Composable
fun AuthScreenScaffold(
    title: String,
    subtitle: AnnotatedString? = null,
    step: StepProgress? = null,
    showsBack: Boolean = true,
    errorMessage: String?,
    onBack: () -> Unit,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
    footer: (@Composable () -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(BackMain)
            .topSafe()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(Modifier.padding(horizontal = 30.dp)) {
                TopBar(
                    showsBack = showsBack,
                    onBack = onBack,
                    onClose = onClose,
                    modifier = Modifier.padding(top = 13.dp),
                )

                if (step != null) {
                    StepProgressBar(step, Modifier.padding(top = 20.dp))
                }

                Text(
                    title,
                    style = Type.authTitle,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = if (step == null) 28.dp else 24.dp),
                )

                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = Type.authSubtitle,
                        color = TextPrimary.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }

                Column(Modifier.padding(top = 32.dp), content = content)

                AnimatedErrorRow(errorMessage)
            }
            Spacer(Modifier.height(24.dp))
        }

        if (footer != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(BackMain)
                    .windowInsetsPadding(WindowInsets.ime)
                    .navigationBarsPadding()
                    .padding(horizontal = 30.dp, vertical = 8.dp)
            ) {
                footer()
            }
        }
    }
}

@Composable
private fun AnimatedErrorRow(errorMessage: String?) {
    androidx.compose.animation.AnimatedVisibility(
        visible = errorMessage != null,
        enter = androidx.compose.animation.fadeIn() +
            androidx.compose.animation.expandVertically(),
        exit = androidx.compose.animation.fadeOut() +
            androidx.compose.animation.shrinkVertically(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(top = 16.dp)
                .padding(horizontal = 4.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_error),
                contentDescription = null,
                tint = AuthError,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                errorMessage.orEmpty(),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = AuthError,
            )
        }
    }
}

@Composable
private fun TopBar(showsBack: Boolean, onBack: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val strings = bulbStrings()
    Row(
        modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showsBack) {
            IconCircleButton(R.drawable.ic_chevron_left, strings.back, onBack)
        }
        Spacer(Modifier.weight(1f))
        IconCircleButton(R.drawable.ic_close, strings.close, onClose)
    }
}

@Composable
private fun IconCircleButton(iconRes: Int, contentDescription: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = contentDescription,
            tint = TextPrimary.copy(alpha = 0.7f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun StepProgressBar(step: StepProgress, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(step.total) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .background(
                        if (index < step.current) StartAccent else TextPrimary.copy(alpha = 0.1f),
                        RoundedCornerShape(50),
                    )
            )
        }
    }
}

/**
 * The "volumetric" input of the mode-selection look: soft purple glow in
 * focus, an optional leading icon and a show/hide toggle for passwords.
 */
@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icon: Int? = null,
    /** Text glyph instead of an icon (e.g. the "@" of nicknames). */
    leadingGlyph: String? = null,
    isSecure: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val strings = bulbStrings()
    var isRevealed by rememberSaveable { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    val fill by animateColorAsState(
        targetValue = if (focused) Color(0xFFEFEFEF) else BackgroundButCateg,
        animationSpec = tween(200),
        label = "authFieldFill",
    )

    Row(
        modifier
            .height(60.dp)
            .optionBackground(
                fill = fill,
                cornerRadius = 22.dp,
                glow = if (focused) OptionGlow.Soft else OptionGlow.None,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusRequester.requestFocus() }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = if (focused) StartAccent else TextPrimary.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp),
            )
        } else if (leadingGlyph != null) {
            Box(Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                Text(
                    leadingGlyph,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (focused) StartAccent else TextPrimary.copy(alpha = 0.4f),
                )
            }
        }

        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                ),
                cursorBrush = SolidColor(StartAccent),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation =
                    if (isSecure && !isRevealed) PasswordVisualTransformation()
                    else VisualTransformation.None,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .focusable(enabled = true, interactionSource = interaction),
            )
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary.copy(alpha = 0.35f),
                )
            }
        }

        if (isSecure && value.isNotEmpty()) {
            Box(
                Modifier
                    .size(32.dp)
                    .clickable { isRevealed = !isRevealed },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (isRevealed) R.drawable.ic_eye_off else R.drawable.ic_eye),
                    contentDescription = if (isRevealed) strings.hidePassword else strings.showPassword,
                    tint = TextPrimary.copy(alpha = 0.4f),
                )
            }
        }
    }
}

/** Gray requirement row that turns green with a checkmark once satisfied. */
@Composable
fun AuthRequirementRow(title: String, isMet: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(if (isMet) R.drawable.ic_check_circle else R.drawable.ic_circle_outline),
            contentDescription = null,
            tint = if (isMet) AuthSuccess else TextPrimary.copy(alpha = 0.4f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            style = Type.requirement,
            color = if (isMet) AuthSuccess else TextPrimary.copy(alpha = 0.4f),
        )
    }
}

/** A "question + link" row, e.g. "Already have an account? Log in". */
@Composable
fun AuthLinkRow(prompt: String, linkTitle: String, modifier: Modifier = Modifier, action: () -> Unit) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(prompt, fontSize = 15.sp, color = TextPrimary.copy(alpha = 0.55f))
        Spacer(Modifier.width(4.dp))
        Text(
            linkTitle,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = StartAccent,
            modifier = Modifier.clickable(onClick = action),
        )
    }
}

/** Subtitle with a highlighted fragment (e.g. the e-mail). */
fun authSubtitle(text: String, highlight: String): AnnotatedString =
    AnnotatedString(text) + AnnotatedString(
        highlight,
        SpanStyle(color = TextPrimary, fontWeight = FontWeight.SemiBold),
    )
