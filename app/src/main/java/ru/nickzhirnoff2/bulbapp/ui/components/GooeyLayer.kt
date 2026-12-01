package ru.nickzhirnoff2.bulbapp.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect as AndroidRect
import android.graphics.RectF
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
 * alpha-thresholded, so nearby blobs visually fuse into one surface.
 *
 * [shapes] is a lambda read during the draw phase: moving fingers or the
 * winner animation re-record only the draw — the buffer and the paints stay
 * cached, they are rebuilt only when the layer size changes. Redraws touch
 * just the shapes' bounding box, not the whole layer, which keeps the effect
 * smooth on mid-range devices while fingers move.
 */
fun Modifier.gooeyLayer(
    shapes: () -> List<GooeyShape>,
    color: Color,
    blur: Dp = 18.dp,
): Modifier = drawWithCache {
    val blurPx = blur.toPx()
    val androidColor = android.graphics.Color.argb(
        (color.alpha * 255f).toInt(),
        (color.red * 255f).toInt(),
        (color.green * 255f).toInt(),
        (color.blue * 255f).toInt(),
    )
    val thresholdPaint = Paint().apply {
        // Near-binary alpha threshold: whatever the blur softened below ~50%
        // disappears, the rest snaps to full — the blobs read as solid filled
        // circles that fuse as soon as their halos touch.
        val t = 128f
        val slope = 22f
        colorFilter = ColorMatrixColorFilter(
            android.graphics.ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, slope, -t * slope,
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
    // Working region of the current frame and its pixel footprint.
    val dirtyRect = AndroidRect()
    val dirtyRectF = RectF()

    onDrawBehind {
        val current = shapes()
        if (current.isEmpty()) return@onDrawBehind

        // Only the shapes' bounds (padded by the blur reach) need work.
        val pad = blurPx * 2f
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        for (shape in current) {
            val r = when (shape) {
                is GooeyShape.Circle -> Rect(shape.center.x - shape.radius, shape.center.y - shape.radius, shape.center.x + shape.radius, shape.center.y + shape.radius)
                is GooeyShape.TopRoundedPanel -> shape.rect
                is GooeyShape.RoundedPanel -> shape.rect
            }
            left = minOf(left, r.left)
            top = minOf(top, r.top)
            right = maxOf(right, r.right)
            bottom = maxOf(bottom, r.bottom)
        }
        dirtyRect.set(
            (left - pad).toInt().coerceAtLeast(0),
            (top - pad).toInt().coerceAtLeast(0),
            (right + pad).toInt().coerceAtMost(width),
            (bottom + pad).toInt().coerceAtMost(height),
        )

        // Clear and redraw just the dirty region.
        dirtyRectF.set(dirtyRect)
        bufferCanvas.save()
        bufferCanvas.clipRect(dirtyRect)
        bufferCanvas.drawColor(0, android.graphics.PorterDuff.Mode.CLEAR)
        for (shape in current) {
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
        bufferCanvas.restore()

        drawIntoCanvas { composeCanvas ->
            composeCanvas.nativeCanvas.drawBitmap(
                buffer,
                dirtyRect,
                dirtyRectF,
                thresholdPaint,
            )
        }
    }
}

/** Panel shape spanning from [panelTop] to the bottom of a layer of [height]. */
fun topPanelShape(height: Float, panelTop: Float, cornerRadius: Float): GooeyShape =
    GooeyShape.TopRoundedPanel(
        rect = Rect(0f, panelTop, Float.MAX_VALUE / 4f, height),
        cornerRadius = cornerRadius,
    )
