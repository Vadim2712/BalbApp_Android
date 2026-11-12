package ru.nickzhirnoff2.bulbapp.core.haptics

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Application-wide haptics, provided at the activity level. Access from any
 * composable via [LocalHaptics].
 */
val LocalHaptics = staticCompositionLocalOf<Haptics> {
    error("Haptics not provided")
}
