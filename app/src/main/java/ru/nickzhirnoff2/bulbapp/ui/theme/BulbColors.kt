package ru.nickzhirnoff2.bulbapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic palette of the app. Every screen reads tokens from here, so the
 * dark theme is one switch instead of scattered conditionals.
 */
data class BulbColors(
    val isDark: Boolean,
    /** Screen background. */
    val backMain: Color,
    /** Cards, tiles, rows, list items. */
    val card: Color,
    /** Focused / selected fill of inputs and pills. */
    val fieldFocus: Color,
    val text: Color,
    /** Primary text at 60% — subtitles, hints. */
    val textSecondary: Color,
    /** Primary text at 40% — placeholders, icons. */
    val textTertiary: Color,
    /** Row / section dividers. */
    val divider: Color,
    /** The soft edge-fade color of ribbons. */
    val fade: Color,
    /** Backdrop behind sheets (profile). */
    val backdrop: Color,
)

internal fun lightColors() = BulbColors(
    isDark = false,
    backMain = BackMain,
    card = BackgroundButCateg,
    fieldFocus = Color(0xFFEFEFEF),
    text = TextPrimary,
    textSecondary = TextPrimary.copy(alpha = 0.6f),
    textTertiary = TextPrimary.copy(alpha = 0.4f),
    divider = TextPrimary.copy(alpha = 0.2f),
    fade = Color(0xFFF8F8F8),
    backdrop = ProfileBackdrop,
)

internal fun darkColors() = BulbColors(
    isDark = true,
    backMain = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    fieldFocus = Color(0xFF2C2C2E),
    text = Color.White,
    textSecondary = Color.White.copy(alpha = 0.6f),
    textTertiary = Color.White.copy(alpha = 0.4f),
    divider = Color.White.copy(alpha = 0.2f),
    fade = Color(0xFF0A0A0A),
    backdrop = Color(0xFF1C1C1E),
)

val LocalBulbColors = staticCompositionLocalOf { lightColors() }

@Composable
fun bulbColors(): BulbColors = LocalBulbColors.current
