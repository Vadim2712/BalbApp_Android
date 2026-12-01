package ru.nickzhirnoff2.bulbapp.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Modifier

/**
 * Top padding for the status bar AND the camera cutout. The system bars are
 * hidden in the immersive mode, so a plain `statusBarsPadding()` collapses to
 * zero and content slides under the punch-hole camera on Samsungs; the
 * cutout inset keeps reporting the hole.
 */
/** @Composable like other inset helpers — it reads current window insets. */
@Composable
fun Modifier.topSafe(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
