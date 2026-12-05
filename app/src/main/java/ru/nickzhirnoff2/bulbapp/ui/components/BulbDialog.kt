package ru.nickzhirnoff2.bulbapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.nickzhirnoff2.bulbapp.ui.design.glossyInnerShadows
import ru.nickzhirnoff2.bulbapp.ui.design.softDropShadow
import ru.nickzhirnoff2.bulbapp.ui.theme.StartAccent
import ru.nickzhirnoff2.bulbapp.ui.theme.bulbColors
import ru.nickzhirnoff2.bulbapp.ui.theme.Type

/** Destructive action tint (delete card). */
val BulbDanger = Color(0xFFDB3345)

/**
 * The app-styled popup: a centered rounded card with the glossy inner
 * shadows, a title, an optional message or a custom content slot and capsule
 * actions. Every popup in the app renders through it, so nothing falls back
 * to the stock Material dialog look.
 */
@Composable
fun BulbDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    titleColor: Color? = null,
    confirmLabel: String = "OK",
    confirmEnabled: Boolean = true,
    isDanger: Boolean = false,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    onConfirm: () -> Unit = onDismiss,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    // Plays the scale/fade entrance once when the dialog window appears.
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    val colors = bulbColors()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // 86% of the screen, capped: `widthIn` after `fillMaxWidth` loses
            // to the forced width, so the cap is computed explicitly.
            val cardWidth = minOf(maxWidth * 0.86f, 340.dp)
            AnimatedVisibility(
                visibleState = shown,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(220),
                ),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f),
            ) {
                Column(
                    modifier
                        .width(cardWidth)
                        .softDropShadow(cornerRadius = 28.dp, alpha = 0.22f, offsetY = 6.dp, blur = 14.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.card)
                        .glossyInnerShadows(cornerRadius = 28.dp, depth = 4.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                ) {
                    Text(
                        title,
                        style = Type.sectionHeader,
                        color = titleColor ?: colors.text,
                    )
                    if (message != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            message,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            color = colors.textSecondary,
                        )
                    }
                    content()
                    Spacer(Modifier.height(22.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (secondaryLabel != null) {
                            Text(
                                secondaryLabel,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                                modifier = Modifier
                                    .alpha(if (confirmEnabled || onSecondary != null) 1f else 0.45f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { (onSecondary ?: onDismiss)() },
                                    )
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                            )
                        }
                        BulbButton(
                            title = confirmLabel,
                            enabled = confirmEnabled,
                            height = 48.dp,
                            container = if (isDanger) BulbDanger else StartAccent,
                            modifier = Modifier.weight(1f),
                            onClick = onConfirm,
                        )
                    }
                }
            }
        }
    }
}
