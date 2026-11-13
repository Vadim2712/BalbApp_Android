package ru.nickzhirnoff2.bulbapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = StartAccent,
    onPrimary = BackMain,
    background = BackMain,
    onBackground = TextPrimary,
    surface = BackMain,
    onSurface = TextPrimary,
    surfaceVariant = BackgroundButCateg,
    error = AuthError,
)

private val DarkColors = darkColorScheme(
    primary = StartAccent,
    onPrimary = BackMain,
    background = BackMain,
    onBackground = TextPrimary,
    surface = BackMain,
    onSurface = TextPrimary,
    surfaceVariant = BackgroundButCateg,
    error = AuthError,
)

@Composable
fun BulbTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalBulbColors provides if (darkTheme) darkColors() else lightColors()
            ) {
                content()
            }
        },
    )
}
