package ru.nickzhirnoff2.bulbapp.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput

/** One active finger: where it is and when it landed. */
data class TouchCircle(
    val pointerId: PointerId,
    val position: Offset,
    val createdAt: Long,
    val isPressed: Boolean,
)

/**
 * Tracks every pointer on screen. All touches outside the hosting box are
 * reported as released, mirroring the reference multitouch view.
 */
class MultitouchState {
    val circles = mutableStateMapOf<PointerId, TouchCircle>()
    val isActive = mutableStateOf(false)

    val count: Int get() = circles.size

    internal fun handle(event: androidx.compose.ui.input.pointer.PointerEvent, sizePx: androidx.compose.ui.unit.IntSize, localOffset: (Offset) -> Offset) {
        var anyPressed = false
        for (change in event.changes) {
            if (change.pressed) {
                anyPressed = true
                val inside = change.position.x >= 0f && change.position.y >= 0f &&
                    change.position.x <= sizePx.width && change.position.y <= sizePx.height
                if (inside) {
                    circles[change.id] = TouchCircle(
                        pointerId = change.id,
                        position = change.position,
                        createdAt = circles[change.id]?.createdAt
                            ?: change.uptimeMillis,
                        isPressed = true,
                    )
                } else {
                    circles.remove(change.id)
                }
            } else {
                circles.remove(change.id)
            }
        }
        isActive.value = anyPressed && circles.isNotEmpty()
    }

    internal fun clearAll() {
        circles.clear()
        isActive.value = false
    }
}

@Composable
fun rememberMultitouchState(): MultitouchState = remember { MultitouchState() }

/** Modifier that feeds a [MultitouchState] with all pointers over the element. */
fun Modifier.multitouch(state: MultitouchState): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            state.handle(event, size) { it }
        } while (event.changes.any { it.pressed })
        state.clearAll()
    }
}
