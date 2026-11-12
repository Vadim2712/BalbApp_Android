package ru.nickzhirnoff2.bulbapp.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.nickzhirnoff2.bulbapp.data.AppEnvironment
import ru.nickzhirnoff2.bulbapp.data.service.AuthLimits
import ru.nickzhirnoff2.bulbapp.ui.components.BulbButton
import ru.nickzhirnoff2.bulbapp.ui.design.OptionGlow
import ru.nickzhirnoff2.bulbapp.ui.design.optionBackground
import ru.nickzhirnoff2.bulbapp.ui.theme.BackgroundButCateg
import ru.nickzhirnoff2.bulbapp.ui.theme.BackMain
import ru.nickzhirnoff2.bulbapp.ui.theme.TextPrimary
import ru.nickzhirnoff2.bulbapp.ui.theme.Type

private const val OTP_LENGTH = 6
private const val RESEND_COOLDOWN_SECONDS = 30

/** Rough client-side check; the precise one lives on the backend. */
fun String.isPlausibleEmail(): Boolean {
    val parts = split("@")
    if (parts.size != 2) return false
    val local = parts[0]
    val domain = parts[1]
    return local.isNotEmpty() && domain.contains(".") &&
        !domain.endsWith(".") && !contains(" ")
}

/**
 * Root of the auth flow: e-mail entry, then either the password login or the
 * OTP → password → nickname registration path.
 */
@Composable
fun AuthFlowScreen(env: AppEnvironment, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = remember { AuthFlowViewModel(env) }

    Surface(modifier.fillMaxSize(), color = BackMain) {
        AnimatedContent(
            targetState = viewModel.path,
            transitionSpec = {
                val pushing = targetState.size > initialState.size
                if (pushing) {
                    (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(300)))
                        .togetherWith(slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(tween(300)))
                } else {
                    (slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(300)))
                        .togetherWith(slideOutHorizontally(tween(300)) { it / 4 } + fadeOut(tween(300)))
                }
            },
            label = "authSteps",
        ) { steps ->
            when (val step = steps.lastOrNull()) {
                null -> EmailEntryScreen(viewModel = viewModel, onClose = onClose)
                is AuthStep.LoginPassword -> LoginPasswordScreen(
                    viewModel = viewModel,
                    initialEmail = step.email,
                    onClose = onClose,
                )
                is AuthStep.Otp -> OtpCodeScreen(
                    viewModel = viewModel,
                    email = step.email,
                    onClose = onClose,
                )
                is AuthStep.CreatePassword -> CreatePasswordScreen(
                    viewModel = viewModel,
                    email = step.email,
                    setupToken = step.setupToken,
                    onClose = onClose,
                )
                is AuthStep.Nickname -> NicknameScreen(
                    viewModel = viewModel,
                    setupToken = step.setupToken,
                    password = step.password,
                    onClose = onClose,
                )
            }
        }
    }
}

// ---- Step screens ----

@Composable
fun EmailEntryScreen(viewModel: AuthFlowViewModel, onClose: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val trimmed = email.trim()
    val isValid = trimmed.isPlausibleEmail()

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AuthScreenScaffold(
        title = "What's your e-mail?",
        subtitle = AnnotatedString("We'll send a 6-digit code to confirm it's you."),
        showsBack = false,
        errorMessage = viewModel.errorMessage,
        onBack = {},
        onClose = onClose,
        content = {
            AuthTextField(
                value = email,
                onValueChange = { email = it; viewModel.clearError() },
                placeholder = "you@example.com",
                icon = ru.nickzhirnoff2.bulbapp.R.drawable.ic_email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onNext = {
                    if (isValid) {
                        focusManager.clearFocus()
                        viewModel.sendCode(trimmed)
                    }
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        },
        footer = {
            Column {
                BulbButton(
                    title = "Continue",
                    enabled = isValid,
                    isLoading = viewModel.isLoading,
                ) { viewModel.sendCode(trimmed) }
                Spacer(Modifier.height(18.dp))
                AuthLinkRow("Already have an account?", "Log in") {
                    viewModel.pushLogin(trimmed)
                }
            }
        },
    )
}

@Composable
fun LoginPasswordScreen(viewModel: AuthFlowViewModel, initialEmail: String, onClose: () -> Unit) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val trimmed = email.trim()
    val isValid = trimmed.isPlausibleEmail() && password.isNotEmpty()

    LaunchedEffect(Unit) {
        if (initialEmail.isEmpty()) focusRequester.requestFocus()
    }

    AuthScreenScaffold(
        title = "Welcome back",
        subtitle = AnnotatedString("Log in to keep playing."),
        errorMessage = viewModel.errorMessage,
        onBack = { viewModel.pop() },
        onClose = onClose,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; viewModel.clearError() },
                    placeholder = "E-mail",
                    icon = ru.nickzhirnoff2.bulbapp.R.drawable.ic_email,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                AuthTextField(
                    value = password,
                    onValueChange = { password = it; viewModel.clearError() },
                    placeholder = "Password",
                    icon = ru.nickzhirnoff2.bulbapp.R.drawable.ic_lock,
                    isSecure = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (isValid) {
                            focusManager.clearFocus()
                            viewModel.loginWithPassword(trimmed, password)
                        }
                    }),
                )
            }
        },
        footer = {
            BulbButton(
                title = "Log in",
                enabled = isValid,
                isLoading = viewModel.isLoading,
            ) { viewModel.loginWithPassword(trimmed, password) }
        },
    )
}

@Composable
fun OtpCodeScreen(viewModel: AuthFlowViewModel, email: String, onClose: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var resendAt by rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis() + RESEND_COOLDOWN_SECONDS * 1000L)
    }
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // Keep the countdown ticking once per second.
    LaunchedEffect(Unit) {
        while (true) {
            nowTick = System.currentTimeMillis()
            delay(1000)
        }
    }

    // A server error (wrong code) clears the field for a fresh attempt.
    LaunchedEffect(viewModel.errorMessage) {
        if (viewModel.errorMessage != null) {
            code = ""
            focusRequester.requestFocus()
        }
    }

    val remaining = ((resendAt - nowTick) / 1000L).coerceAtLeast(0L).toInt()

    AuthScreenScaffold(
        title = "Check your e-mail",
        subtitle = authSubtitle("Enter the 6-digit code we sent to ", email),
        step = StepProgress(1, 3),
        errorMessage = viewModel.errorMessage,
        onBack = { viewModel.pop() },
        onClose = onClose,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                OtpBoxes(
                    code = code,
                    onCodeChange = { newValue ->
                        val filtered = newValue.filter { it.isDigit() }.take(OTP_LENGTH)
                        code = filtered
                        if (filtered.isNotEmpty()) viewModel.clearError()
                        if (filtered.length == OTP_LENGTH && !viewModel.isLoading) {
                            viewModel.verifyCode(email, filtered)
                        }
                    },
                    focusRequester = focusRequester,
                )

                if (remaining > 0) {
                    Text(
                        "Send a new code in 0:%02d".format(remaining),
                        fontSize = 15.sp,
                        color = TextPrimary.copy(alpha = 0.45f),
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    AuthLinkRow("Didn't get a code?", "Send again") {
                        code = ""
                        resendAt = System.currentTimeMillis() + RESEND_COOLDOWN_SECONDS * 1000L
                        viewModel.resendCode(email)
                    }
                }
            }
        },
        footer = {
            BulbButton(
                title = "Continue",
                enabled = code.length == OTP_LENGTH,
                isLoading = viewModel.isLoading,
            ) { viewModel.verifyCode(email, code) }
        },
    )
}

@Composable
private fun OtpBoxes(
    code: String,
    onCodeChange: (String) -> Unit,
    focusRequester: FocusRequester,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable { focusRequester.requestFocus() },
    ) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(OTP_LENGTH) { index ->
                val isActive = index == minOf(code.length, OTP_LENGTH - 1)
                val fill by animateColorAsState(
                    targetValue = if (isActive) Color(0xFFEFEFEF) else BackgroundButCateg,
                    animationSpec = tween(150),
                    label = "otpCell",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .optionBackground(
                            fill = fill,
                            cornerRadius = 18.dp,
                            glow = if (isActive) OptionGlow.Soft else OptionGlow.None,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        code.getOrNull(index)?.toString().orEmpty(),
                        style = Type.otpDigit,
                        color = TextPrimary,
                    )
                }
            }
        }

        // The real field is invisible on top of the cells: paste and
        // keyboard input land in one place.
        BasicTextField(
            value = code,
            onValueChange = onCodeChange,
            textStyle = TextStyle(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester),
            decorationBox = { },
        )
    }
}

@Composable
fun CreatePasswordScreen(viewModel: AuthFlowViewModel, email: String, setupToken: String, onClose: () -> Unit) {
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // The backend takes 8–72 characters (72 bytes is the bcrypt limit).
    val hasValidLength = password.length in AuthLimits.PASSWORD_MIN..AuthLimits.PASSWORD_MAX &&
        password.toByteArray(Charsets.UTF_8).size <= AuthLimits.PASSWORD_MAX
    val passwordsMatch = confirm.isNotEmpty() && password == confirm
    val isValid = hasValidLength && passwordsMatch

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AuthScreenScaffold(
        title = "Create a password",
        subtitle = AnnotatedString("You'll use it to log in next time."),
        step = StepProgress(2, 3),
        errorMessage = viewModel.errorMessage,
        onBack = { viewModel.pop() },
        onClose = onClose,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AuthTextField(
                    value = password,
                    onValueChange = { password = it; viewModel.clearError() },
                    placeholder = "Password",
                    icon = ru.nickzhirnoff2.bulbapp.R.drawable.ic_lock,
                    isSecure = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                AuthTextField(
                    value = confirm,
                    onValueChange = { confirm = it; viewModel.clearError() },
                    placeholder = "Repeat password",
                    icon = ru.nickzhirnoff2.bulbapp.R.drawable.ic_lock,
                    isSecure = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (isValid) {
                            focusManager.clearFocus()
                            viewModel.pushNickname(email, setupToken, password)
                        }
                    }),
                )
                Column(
                    Modifier.padding(top = 6.dp).padding(start = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AuthRequirementRow("At least 8 characters", hasValidLength)
                    AuthRequirementRow("Passwords match", passwordsMatch)
                }
            }
        },
        footer = {
            BulbButton(
                title = "Continue",
                enabled = isValid,
                isLoading = viewModel.isLoading,
            ) { viewModel.pushNickname(email, setupToken, password) }
        },
    )
}

@Composable
fun NicknameScreen(viewModel: AuthFlowViewModel, setupToken: String, password: String, onClose: () -> Unit) {
    var nickname by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val sanitized = nickname.trim { it == '@' || it == ' ' }
    val hasValidLength = sanitized.length in AuthLimits.USERNAME_MIN..AuthLimits.USERNAME_MAX
    val hasValidCharacters = sanitized.isNotEmpty() &&
        sanitized.all { it.code < 128 && (Character.isLetterOrDigit(it)) }
    val isValid = hasValidLength && hasValidCharacters

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AuthScreenScaffold(
        title = "Pick a nickname",
        subtitle = AnnotatedString("This is how other players will see you."),
        step = StepProgress(3, 3),
        errorMessage = viewModel.errorMessage,
        onBack = { viewModel.pop() },
        onClose = onClose,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AuthTextField(
                    value = nickname,
                    onValueChange = { nickname = it; viewModel.clearError() },
                    placeholder = "nickname",
                    leadingGlyph = "@",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (isValid) {
                            focusManager.clearFocus()
                            viewModel.completeSignup(setupToken, sanitized, password)
                        }
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                Column(
                    Modifier.padding(top = 6.dp).padding(start = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AuthRequirementRow("3–32 characters", hasValidLength)
                    AuthRequirementRow("Only latin letters and digits", hasValidCharacters)
                }
            }
        },
        footer = {
            BulbButton(
                title = "Let's play",
                enabled = isValid,
                isLoading = viewModel.isLoading,
            ) { viewModel.completeSignup(setupToken, sanitized, password) }
        },
    )
}
