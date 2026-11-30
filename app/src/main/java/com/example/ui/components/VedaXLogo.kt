package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.VibrantOrchid

/**
 * Modular, animation-ready sleek flat vector emblem for VedaX:
 * - Prominent faceted V-wedge at top-center
 * - Four faceted X arms with flat horizontal cuts converging inward
 * - Interlocking puzzle split around an empty central diamond chamber
 * - 100% pure purple shades centered on #663399 Rebecca Purple
 */
@Composable
fun VedaXLogo(
    size: Dp = 44.dp,
    lockProgress: Float = 1f,
    monochrome: Boolean = false,
    contentDescriptionText: String = "VedaX security emblem",
    modifier: Modifier = Modifier
) {
    val clamped = lockProgress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        drawVedaXFlatEmblem(
            lockProgress = clamped,
            monochrome = monochrome
        )
    }
}

@Composable
fun VedaXBrandHeaderBadge(
    logoSize: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val palette = com.example.ui.theme.VedaXThemeColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        VedaXLogo(
            size = logoSize,
            lockProgress = 1f,
            contentDescriptionText = "VedaX logo"
        )
        Text(
            text = "VedaX",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
    }
}

private fun DrawScope.drawVedaXFlatEmblem(
    lockProgress: Float,
    monochrome: Boolean
) {
    val s = minOf(size.width, size.height) / 100f
    val spread = (1f - lockProgress) * 7f
    val vDropOffset = (1f - lockProgress) * -9f

    fun pt(x: Float, y: Float) = Offset(x * s, y * s)

    // 1. Prominent Top-Center V-Wedge
    withTransform({
        translate(left = 0f, top = vDropOffset * s)
    }) {
        val vLeft = Path().apply {
            moveTo(34f * s, 12f * s)
            lineTo(50f * s, 12f * s)
            lineTo(50f * s, 35f * s)
            close()
        }
        val vRight = Path().apply {
            moveTo(50f * s, 12f * s)
            lineTo(66f * s, 12f * s)
            lineTo(50f * s, 35f * s)
            close()
        }
        if (monochrome) {
            drawPath(vLeft, SoftLilac)
            drawPath(vRight, SoftLilac)
        } else {
            drawPath(
                path = vLeft,
                brush = Brush.linearGradient(
                    colors = listOf(ElectricLavender, VibrantOrchid),
                    start = pt(34f, 12f),
                    end = pt(50f, 35f)
                )
            )
            drawPath(
                path = vRight,
                brush = Brush.linearGradient(
                    colors = listOf(VibrantOrchid, ImperialPurple),
                    start = pt(66f, 12f),
                    end = pt(50f, 35f)
                )
            )
        }
    }

    // 2. Upper-Left Converging Arm
    withTransform({
        translate(left = -spread * s, top = -spread * s)
    }) {
        val outerFacet = Path().apply {
            moveTo(12f * s, 12f * s)
            lineTo(20.5f * s, 12f * s)
            lineTo(43f * s, 44f * s)
            lineTo(38f * s, 49f * s)
            lineTo(12f * s, 23f * s)
            close()
        }
        val innerFacet = Path().apply {
            moveTo(20.5f * s, 12f * s)
            lineTo(29f * s, 12f * s)
            lineTo(48f * s, 39f * s)
            lineTo(43f * s, 44f * s)
            close()
        }
        if (monochrome) {
            drawPath(outerFacet, SoftLilac)
            drawPath(innerFacet, SoftLilac)
        } else {
            drawPath(
                outerFacet,
                Brush.linearGradient(listOf(RoyalAmethyst, ImperialPurple), pt(12f, 12f), pt(43f, 49f))
            )
            drawPath(
                innerFacet,
                Brush.linearGradient(listOf(SoftLilac, VibrantOrchid), pt(20f, 12f), pt(48f, 39f))
            )
        }
    }

    // 3. Upper-Right Converging Arm
    withTransform({
        translate(left = spread * s, top = -spread * s)
    }) {
        val outerFacet = Path().apply {
            moveTo(88f * s, 12f * s)
            lineTo(79.5f * s, 12f * s)
            lineTo(57f * s, 44f * s)
            lineTo(62f * s, 49f * s)
            lineTo(88f * s, 23f * s)
            close()
        }
        val innerFacet = Path().apply {
            moveTo(79.5f * s, 12f * s)
            lineTo(71f * s, 12f * s)
            lineTo(52f * s, 39f * s)
            lineTo(57f * s, 44f * s)
            close()
        }
        if (monochrome) {
            drawPath(outerFacet, SoftLilac)
            drawPath(innerFacet, SoftLilac)
        } else {
            drawPath(
                outerFacet,
                Brush.linearGradient(listOf(ImperialPurple, DeepPlum), pt(88f, 12f), pt(57f, 49f))
            )
            drawPath(
                innerFacet,
                Brush.linearGradient(listOf(VibrantOrchid, RoyalAmethyst), pt(79f, 12f), pt(52f, 39f))
            )
        }
    }

    // 4. Lower-Left Converging Arm
    withTransform({
        translate(left = -spread * s, top = spread * s)
    }) {
        val outerFacet = Path().apply {
            moveTo(12f * s, 88f * s)
            lineTo(20.5f * s, 88f * s)
            lineTo(43f * s, 56f * s)
            lineTo(38f * s, 51f * s)
            lineTo(12f * s, 77f * s)
            close()
        }
        val innerFacet = Path().apply {
            moveTo(20.5f * s, 88f * s)
            lineTo(29f * s, 88f * s)
            lineTo(48f * s, 61f * s)
            lineTo(43f * s, 56f * s)
            close()
        }
        if (monochrome) {
            drawPath(outerFacet, SoftLilac)
            drawPath(innerFacet, SoftLilac)
        } else {
            drawPath(
                outerFacet,
                Brush.linearGradient(listOf(VibrantOrchid, RoyalAmethyst), pt(12f, 88f), pt(43f, 51f))
            )
            drawPath(
                innerFacet,
                Brush.linearGradient(listOf(RoyalAmethyst, ImperialPurple), pt(20f, 88f), pt(48f, 61f))
            )
        }
    }

    // 5. Lower-Right Converging Arm
    withTransform({
        translate(left = spread * s, top = spread * s)
    }) {
        val outerFacet = Path().apply {
            moveTo(88f * s, 88f * s)
            lineTo(79.5f * s, 88f * s)
            lineTo(57f * s, 56f * s)
            lineTo(62f * s, 51f * s)
            lineTo(88f * s, 77f * s)
            close()
        }
        val innerFacet = Path().apply {
            moveTo(79.5f * s, 88f * s)
            lineTo(71f * s, 88f * s)
            lineTo(52f * s, 61f * s)
            lineTo(57f * s, 56f * s)
            close()
        }
        if (monochrome) {
            drawPath(outerFacet, SoftLilac)
            drawPath(innerFacet, SoftLilac)
        } else {
            drawPath(
                outerFacet,
                Brush.linearGradient(listOf(RoyalAmethyst, ImperialPurple), pt(88f, 88f), pt(57f, 51f))
            )
            drawPath(
                innerFacet,
                Brush.linearGradient(listOf(SoftLilac, VibrantOrchid), pt(79f, 88f), pt(52f, 61f))
            )
        }
    }
}

/**
 * Stamps the sleek flat #663399 VedaX V+X convergence emblem at the center
 * of a generated QR Bitmap (safe for Error Correction Level H).
 */
fun drawVedaXWatermarkOnQrBitmap(qrBitmap: Bitmap): Bitmap {
    val result = qrBitmap.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = AndroidCanvas(result)
    val w = result.width.toFloat()
    val h = result.height.toFloat()
    val badgeSize = w * 0.22f
    val left = (w - badgeSize) / 2f
    val top = (h - badgeSize) / 2f
    val right = left + badgeSize
    val bottom = top + badgeSize

    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#261647")
        style = AndroidPaint.Style.FILL
    }
    val borderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#A870E8")
        style = AndroidPaint.Style.STROKE
        strokeWidth = badgeSize * 0.06f
    }
    val rect = RectF(left, top, right, bottom)
    val radius = badgeSize * 0.24f
    canvas.drawRoundRect(rect, radius, radius, bgPaint)
    canvas.drawRoundRect(rect, radius, radius, borderPaint)

    val pad = badgeSize * 0.14f
    val inner = badgeSize - pad * 2f
    val s = inner / 100f
    val ox = left + pad
    val oy = top + pad

    fun pathFrom(vararg pts: Pair<Float, Float>): AndroidPath = AndroidPath().apply {
        moveTo(ox + pts[0].first * s, oy + pts[0].second * s)
        for (i in 1 until pts.size) {
            lineTo(ox + pts[i].first * s, oy + pts[i].second * s)
        }
        close()
    }

    val lilacOrchidPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            ox, oy, ox + inner, oy + inner * 0.4f,
            android.graphics.Color.parseColor("#EDE2FF"),
            android.graphics.Color.parseColor("#A870E8"),
            Shader.TileMode.CLAMP
        )
    }
    val rebeccaPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            ox, oy, ox + inner, oy + inner,
            android.graphics.Color.parseColor("#834CC2"),
            android.graphics.Color.parseColor("#663399"),
            Shader.TileMode.CLAMP
        )
    }

    canvas.drawPath(pathFrom(34f to 12f, 66f to 12f, 50f to 35f), lilacOrchidPaint)
    canvas.drawPath(pathFrom(12f to 12f, 29f to 12f, 48f to 39f, 38f to 49f, 12f to 23f), rebeccaPaint)
    canvas.drawPath(pathFrom(88f to 12f, 71f to 12f, 52f to 39f, 62f to 49f, 88f to 23f), lilacOrchidPaint)
    canvas.drawPath(pathFrom(12f to 88f, 29f to 88f, 48f to 61f, 38f to 51f, 12f to 77f), lilacOrchidPaint)
    canvas.drawPath(pathFrom(88f to 88f, 71f to 88f, 52f to 61f, 62f to 51f, 88f to 77f), rebeccaPaint)

    return result
}
