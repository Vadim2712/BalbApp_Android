package ru.nickzhirnoff2.bulbapp.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography presets from the design system. The reference design tracks
 * display sizes slightly wider than the platform default, so the sizes that
 * were tuned against the mockups carry explicit letter spacing.
 */
object Type {

    /** Large typing-animated headline on the login screen. */
    val typingHeader = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        letterSpacing = 0.sp,
    )

    /** "touch the screen" hint under the typing headline. */
    val touchHint = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
    )

    /** Screen titles inside the auth flow. */
    val authTitle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
    )

    /** Subtitles inside the auth flow. */
    val authSubtitle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    )

    /** Capsule call-to-action buttons ("start", "publish", "Let's play"). */
    val capsuleButton = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        letterSpacing = 0.45.sp,
    )

    /** OTP digit cells. */
    val otpDigit = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
    )

    /** Section headers (Profile, My cards, Choose mode). */
    val sectionHeader = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = 0.45.sp,
    )

    /** Challenge text on the game screen. */
    val challengeText = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    )

    /** Test game statements. */
    val testQuestion = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    )

    /** Timer caption inside the challenge timer button. */
    val timerCaption = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
    )

    /** Small requirement/setting rows. */
    val requirement = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    )

    /** Card body text in lists. */
    val cardBody = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    )

    /** Small chip / badge labels. */
    val chip = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
    )

    /** Hero carousel headline. */
    val heroDisplay = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black,
        fontSize = 26.sp,
        lineHeight = 30.sp,
    )
}
