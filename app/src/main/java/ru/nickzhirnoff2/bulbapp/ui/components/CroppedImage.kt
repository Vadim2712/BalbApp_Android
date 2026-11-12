package ru.nickzhirnoff2.bulbapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * A picture cropped by a frame exactly like in the design tool: [imageWidth]
 * × [imageHeight] is the source image size relative to the frame, [imageX] /
 * [imageY] — its top-left position inside the [frameWidth] × [frameHeight]
 * window.
 *
 * The image is measured with fixed constraints (a plain size modifier would
 * be clamped by the frame) and placed at the design offset; the frame clips
 * the overflow.
 */
@Composable
fun CroppedImage(
    res: Int,
    frameWidth: Dp,
    frameHeight: Dp,
    imageX: Dp,
    imageY: Dp,
    imageWidth: Dp,
    imageHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(frameWidth, frameHeight).clipToBounds()) {
        Image(
            painterResource(res),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.layout { measurable, constraints ->
                val width = imageWidth.roundToPx()
                val height = imageHeight.roundToPx()
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.placeRelative(imageX.roundToPx(), imageY.roundToPx())
                }
            },
        )
    }
}
