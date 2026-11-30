package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.ui.components.drawVedaXWatermarkOnQrBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrCodeEngine {

    /**
     * Generates a high-contrast QR bitmap with Error Correction Level H and
     * the VedaX V+X padlock watermark anchored at center.
     */
    fun generateVedaXQrBitmap(content: String, sizePx: Int = 720): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(
            content.ifBlank { "VEDAX-EMPTY" },
            BarcodeFormat.QR_CODE,
            sizePx,
            sizePx,
            hints
        )
        val pixels = IntArray(sizePx * sizePx)
        val darkColor = Color.parseColor("#130D1E")
        val lightColor = Color.parseColor("#F5F3FF")
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) darkColor else lightColor
            }
        }
        val rawQr = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
        return drawVedaXWatermarkOnQrBitmap(rawQr).also { rawQr.recycle() }
    }
}
