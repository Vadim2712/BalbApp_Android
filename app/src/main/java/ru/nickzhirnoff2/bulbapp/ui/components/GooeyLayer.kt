package ru.nickzhirnoff2.bulbapp.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A blob of the gooey layer: a circle or a rounded panel. */
sealed interface GooeyShape {
    data class Circle(val center: Offset, val radius: Float) : GooeyShape

    /** Rounded rect whose bottom corners are square (the login button panel). */
    data class TopRoundedPanel(val rect: Rect, val cornerRadius: Float) : GooeyShape

    /** Fully rounded rect (the game header and attachment anchors). */
    data class RoundedPanel(val rect: Rect, val cornerRadius: Float) : GooeyShape
}

/**
 * Metaball layer: shapes rendered blurred into an offscreen buffer, then
 * alpha-thresholded, so nearby blobs visually fuse into one surface. The
 * buffer is cached per size — only its content is redrawn per frame, which
 * keeps the layer smooth on mid-range devices.
 */
fun Modifier.gooeyLayer(
    shapes: List<GooeyShape>,
    color: Color,
    blur: Dp = 12.dp,
): Modifier = drawWithCache {
    val blurPx = blur.toPx()
    val androidColor = android.graphics.Color.argb(
        (color.alpha * 255f).toInt(),
        (color.red * 255f).toInt(),
        (color.green * 255f).toInt(),
        (color.blue * 255f).toInt(),
    )
    val thresholdPaint = Paint().apply {
        // Alpha threshold: alpha below ~60% is cut, above maps to full,
        // which snaps the blurred blobs into crisp merged silhouettes.
        val threshold = 150f
        val slope = 255f / (255f - threshold)
        colorFilter = ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, slope, -threshold * slope,
                )
            )
        )
    }
    val width = size.width.toInt().coerceAtLeast(1)
    val height = size.height.toInt().coerceAtLeast(1)
    val buffer = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val bufferCanvas = Canvas(buffer)
    val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = androidColor
        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
    }

    onDrawBehind {
        if (shapes.isEmpty()) return@onDrawBehind
        buffer.eraseColor(0)
        for (shape in shapes) {
            when (shape) {
                is GooeyShape.Circle -> bufferCanvas.drawCircle(
                    shape.center.x, shape.center.y, shape.radius, blurPaint
                )
                is GooeyShape.TopRoundedPanel -> {
                    val r = shape.cornerRadius
                    val rect = shape.rect
                    bufferCanvas.drawRoundRect(
                        rect.left, rect.top, rect.right, rect.bottom, r, r, blurPaint
                    )
                    // Square off the bottom corners of the panel.
                    bufferCanvas.drawRect(
                        rect.left, rect.bottom - r, rect.right, rect.bottom, blurPaint
                    )
                }
                is GooeyShape.RoundedPanel -> {
                    val r = shape.cornerRadius
                    val rect = shape.rect
                    bufferCanvas.drawRoundRect(
                        rect.left, rect.top, rect.right, rect.bottom, r, r, blurPaint
                    )
                }
            }
        }
        drawIntoCanvas { composeCanvas ->
            composeCanvas.nativeCanvas.drawBitmap(buffer, 0f, 0f, thresholdPaint)
        }
    }
}

private fun Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255f).toInt(),
    (red * 255f).toInt(),
    (green * 255f).toInt(),
    (blue * 255f).toInt(),
)

/** Panel shape spanning from [panelTop] to the bottom of a layer of [height]. */
fun topPanelShape(height: Float, panelTop: Float, cornerRadius: Float): GooeyShape =
    GooeyShape.TopRoundedPanel(
        rect = Rect(0f, panelTop, Float.MAX_VALUE / 4f, height),
        cornerRadius = cornerRadius,
    )
