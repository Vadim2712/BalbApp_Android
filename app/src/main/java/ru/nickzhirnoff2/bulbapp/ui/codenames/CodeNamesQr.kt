package ru.nickzhirnoff2.bulbapp.ui.codenames

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Renders a QR code into a bitmap once per payload. Offline: plain ZXing
 * core, no network involved.
 */
@Composable
fun rememberQrBitmap(content: String, sidePx: Int = 620): ImageBitmap? {
    return remember(content, sidePx) {
        try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1,
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sidePx, sidePx, hints)
            val bitmap = Bitmap.createBitmap(sidePx, sidePx, Bitmap.Config.RGB_565)
            for (x in 0 until sidePx) {
                for (y in 0 until sidePx) {
                    bitmap.setPixel(
                        x, y,
                        if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE,
                    )
                }
            }
            bitmap.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
