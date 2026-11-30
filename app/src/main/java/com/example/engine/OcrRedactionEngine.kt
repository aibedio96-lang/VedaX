package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

enum class SensitivePiiCategory(val label: String) {
    PHONE("Phone"),
    EMAIL("Email"),
    CARD("Payment Card"),
    UPI("UPI ID"),
    GOV_ID("Govt ID"),
    ADDRESS("Address")
}

enum class RedactionStyle(val label: String) {
    BLACKOUT("Solid Black-Out"),
    PIXEL_BLUR("Mosaic Blur")
}

data class OcrRedactionBox(
    val id: String,
    val textSnippet: String,
    val category: SensitivePiiCategory,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val isRedacted: Boolean = true,
    val style: RedactionStyle = RedactionStyle.BLACKOUT
)

class OcrRedactionEngine {

    private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    private val upiRegex = Regex("""[A-Za-z0-9.\-_]{2,}@(okicici|okhdfcbank|okaxis|oksbi|ybl|ibl|paytm|upi|apl|axl|sbi|icici|hdfc|axisbank)\b""", RegexOption.IGNORE_CASE)
    private val phoneRegex = Regex("""(?:\+?\d{1,3}[\s\-.]?)?(?:\(?\d{3}\)?[\s\-.]?)?\d{3}[\s\-.]?\d{4}""")
    private val cardRegex = Regex("""\b(?:\d[ \-]*?){13,19}\b""")
    private val ssnOrAadhaarRegex = Regex("""\b(?:\d{3}-\d{2}-\d{4}|\d{4}\s\d{4}\s\d{4}|[A-Z]{5}\d{4}[A-Z])\b""")
    private val addressRegex = Regex("""\b\d{1,5}\s+[A-Za-z0-9.\s]{2,24}\s+(?:St|Street|Ave|Avenue|Rd|Road|Blvd|Boulevard|Ln|Lane|Dr|Drive|Way|Ct|Court)\b""", RegexOption.IGNORE_CASE)

    suspend fun detectSensitiveRegions(bitmap: Bitmap): List<OcrRedactionBox> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val w = bitmap.width.coerceAtLeast(1).toFloat()
        val h = bitmap.height.coerceAtLeast(1).toFloat()

        return suspendCancellableCoroutine { cont ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    val boxes = mutableListOf<OcrRedactionBox>()
                    var counter = 0
                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            val rect = line.boundingBox ?: continue
                            val text = line.text.trim()
                            val category = classifyText(text) ?: continue
                            counter++
                            boxes.add(
                                OcrRedactionBox(
                                    id = "ocr_$counter",
                                    textSnippet = maskSnippet(text),
                                    category = category,
                                    leftNorm = (rect.left / w).coerceIn(0f, 1f),
                                    topNorm = (rect.top / h).coerceIn(0f, 1f),
                                    rightNorm = (rect.right / w).coerceIn(0f, 1f),
                                    bottomNorm = (rect.bottom / h).coerceIn(0f, 1f),
                                    isRedacted = true,
                                    style = RedactionStyle.BLACKOUT
                                )
                            )
                        }
                    }
                    if (cont.isActive) cont.resume(boxes)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
    }

    internal fun classifyText(text: String): SensitivePiiCategory? {
        if (upiRegex.containsMatchIn(text)) return SensitivePiiCategory.UPI
        if (emailRegex.containsMatchIn(text)) return SensitivePiiCategory.EMAIL
        cardRegex.find(text)?.let { match ->
            val digits = match.value.filter { it.isDigit() }
            if (digits.length in 13..19 && passesLuhn(digits)) {
                return SensitivePiiCategory.CARD
            }
        }
        if (ssnOrAadhaarRegex.containsMatchIn(text)) return SensitivePiiCategory.GOV_ID
        if (phoneRegex.containsMatchIn(text)) return SensitivePiiCategory.PHONE
        if (addressRegex.containsMatchIn(text)) return SensitivePiiCategory.ADDRESS
        return null
    }

    private fun passesLuhn(digits: String): Boolean {
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    private fun maskSnippet(text: String): String {
        if (text.length <= 4) return "••••"
        return "${text.take(2)}•••${text.takeLast(2)}"
    }

    fun bakeRedactions(source: Bitmap, boxes: List<OcrRedactionBox>): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val blackPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.FILL
        }
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        for (box in boxes) {
            if (!box.isRedacted) continue
            val padX = (box.rightNorm - box.leftNorm) * w * 0.04f
            val padY = (box.bottomNorm - box.topNorm) * h * 0.08f
            val rect = RectF(
                (box.leftNorm * w - padX).coerceAtLeast(0f),
                (box.topNorm * h - padY).coerceAtLeast(0f),
                (box.rightNorm * w + padX).coerceAtMost(w),
                (box.bottomNorm * h + padY).coerceAtMost(h)
            )
            if (box.style == RedactionStyle.BLACKOUT) {
                canvas.drawRect(rect, blackPaint)
            } else {
                val srcRect = Rect(
                    rect.left.toInt(),
                    rect.top.toInt(),
                    rect.right.toInt().coerceAtLeast(rect.left.toInt() + 1),
                    rect.bottom.toInt().coerceAtLeast(rect.top.toInt() + 1)
                )
                val crop = Bitmap.createBitmap(
                    out,
                    srcRect.left,
                    srcRect.top,
                    srcRect.width(),
                    srcRect.height()
                )
                val tiny = Bitmap.createScaledBitmap(
                    crop,
                    (srcRect.width() / 14).coerceAtLeast(4),
                    (srcRect.height() / 14).coerceAtLeast(3),
                    false
                )
                val pixelated = Bitmap.createScaledBitmap(tiny, srcRect.width(), srcRect.height(), false)
                canvas.drawBitmap(pixelated, null, srcRect, null)
                crop.recycle()
                tiny.recycle()
                pixelated.recycle()
            }
        }
        return out
    }
}
