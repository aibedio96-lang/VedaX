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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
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
 * Symmetrical interwoven geometric VedaX emblem matching the brand mockup:
 * - Outer faceted V ribbon woven with an inverted Lambda-peak ribbon
 * - Luminous beveled violet/lavender edges around a central diamond chamber
 * - Crisp central X clasp inside the diamond core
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
    logoSize: Dp = 36.dp,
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
    val slideOffset = (1f - lockProgress) * 6f
    fun pt(x: Float, y: Float) = Offset(x * s, y * s)

    val outerLightStroke = Stroke(width = 1.6f * s)

    // Back layer: Inverted Lambda Peak (legs opening downward with hollow bevel channels)
    withTransform({
        translate(left = 0f, top = slideOffset * s)
    }) {
        val leftPeakBody = Path().apply {
            moveTo(50f * s, 16f * s)
            lineTo(14f * s, 84f * s)
            lineTo(31f * s, 84f * s)
            lineTo(50f * s, 44f * s)
            close()
        }
        val rightPeakBody = Path().apply {
            moveTo(50f * s, 16f * s)
            lineTo(86f * s, 84f * s)
            lineTo(69f * s, 84f * s)
            lineTo(50f * s, 44f * s)
            close()
        }

        if (monochrome) {
            drawPath(leftPeakBody, SoftLilac)
            drawPath(rightPeakBody, SoftLilac)
        } else {
            drawPath(
                leftPeakBody,
                Brush.linearGradient(
                    listOf(PaleIris, ElectricLavender, VibrantOrchid),
                    pt(50f, 16f),
                    pt(14f, 84f)
                )
            )
            drawPath(
                rightPeakBody,
                Brush.linearGradient(
                    listOf(SoftLilac, VibrantOrchid, RoyalAmethyst),
                    pt(50f, 16f),
                    pt(86f, 84f)
                )
            )
            drawPath(leftPeakBody, PaleIris.copy(alpha = 0.65f), style = outerLightStroke)
            drawPath(rightPeakBody, VibrantOrchid.copy(alpha = 0.7f), style = outerLightStroke)
        }

        // Inner faceted cutouts along the lower peak arms
        val leftCutout = Path().apply {
            moveTo(35f * s, 56f * s)
            lineTo(22.5f * s, 79f * s)
            lineTo(28.5f * s, 79f * s)
            lineTo(39.5f * s, 58f * s)
            close()
        }
        val rightCutout = Path().apply {
            moveTo(65f * s, 56f * s)
            lineTo(77.5f * s, 79f * s)
            lineTo(71.5f * s, 79f * s)
            lineTo(60.5f * s, 58f * s)
            close()
        }
        val cutoutColor = if (monochrome) ImperialPurple.copy(alpha = 0.35f) else DeepPlum.copy(alpha = 0.85f)
        drawPath(leftCutout, cutoutColor)
        drawPath(rightCutout, cutoutColor)
    }

    // Front layer: Interlocking V-Ribbon (arms opening upward)
    withTransform({
        translate(left = 0f, top = -slideOffset * s)
    }) {
        val vLeftArm = Path().apply {
            moveTo(14f * s, 16f * s)
            lineTo(31f * s, 16f * s)
            lineTo(50f * s, 56f * s)
            lineTo(50f * s, 84f * s)
            close()
        }
        val vRightArm = Path().apply {
            moveTo(86f * s, 16f * s)
            lineTo(69f * s, 16f * s)
            lineTo(50f * s, 56f * s)
            lineTo(50f * s, 84f * s)
            close()
        }

        if (monochrome) {
            drawPath(vLeftArm, SoftLilac)
            drawPath(vRightArm, PaleIris)
        } else {
            // Subtle weave shadow at crossings
            drawPath(
                vLeftArm,
                Brush.linearGradient(
                    listOf(PaleIris, SoftLilac, ElectricLavender),
                    pt(14f, 16f),
                    pt(50f, 84f)
                )
            )
            drawPath(
                vRightArm,
                Brush.linearGradient(
                    listOf(PaleIris, ElectricLavender, VibrantOrchid),
                    pt(86f, 16f),
                    pt(50f, 84f)
                )
            )
            drawPath(vLeftArm, PaleIris.copy(alpha = 0.78f), style = outerLightStroke)
            drawPath(vRightArm, VibrantOrchid.copy(alpha = 0.78f), style = outerLightStroke)
        }

        // Inner faceted cutouts along the upper V arms
        val upperLeftCutout = Path().apply {
            moveTo(22.5f * s, 21f * s)
            lineTo(28.5f * s, 21f * s)
            lineTo(39.5f * s, 42f * s)
            lineTo(35f * s, 44f * s)
            close()
        }
        val upperRightCutout = Path().apply {
            moveTo(77.5f * s, 21f * s)
            lineTo(71.5f * s, 21f * s)
            lineTo(60.5f * s, 42f * s)
            lineTo(65f * s, 44f * s)
            close()
        }
        val upperCutoutColor = if (monochrome) ImperialPurple.copy(alpha = 0.35f) else DeepPlum.copy(alpha = 0.85f)
        drawPath(upperLeftCutout, upperCutoutColor)
        drawPath(upperRightCutout, upperCutoutColor)
    }

    // Central Diamond Chamber Cutout & Crisp Inner "x" Clasp
    val centerDiamond = Path().apply {
        moveTo(50f * s, 36f * s)
        lineTo(61f * s, 50f * s)
        lineTo(50f * s, 64f * s)
        lineTo(39f * s, 50f * s)
        close()
    }
    drawPath(centerDiamond, if (monochrome) ImperialPurple.copy(alpha = 0.5f) else DeepPlum.copy(alpha = 0.92f))

    val claspScale = 0.45f + (lockProgress * 0.55f)
    withTransform({
        scale(scaleX = claspScale, scaleY = claspScale, pivot = pt(50f, 50f))
    }) {
        val xBrush = if (monochrome) {
            Brush.linearGradient(listOf(PaleIris, SoftLilac))
        } else {
            Brush.linearGradient(listOf(PaleIris, ElectricLavender), pt(45f, 44f), pt(55f, 56f))
        }
        drawLine(
            brush = xBrush,
            start = pt(45.5f, 44.5f),
            end = pt(54.5f, 55.5f),
            strokeWidth = 3.2f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = xBrush,
            start = pt(54.5f, 44.5f),
            end = pt(45.5f, 55.5f),
            strokeWidth = 3.2f * s,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Stamps the woven V+X emblem at the center of a generated QR Bitmap (safe for Error Correction Level H).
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
        color = android.graphics.Color.parseColor("#21123C")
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

    val lightLavenderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            ox, oy, ox + inner, oy + inner,
            android.graphics.Color.parseColor("#FAF5FF"),
            android.graphics.Color.parseColor("#D6BBFB"),
            Shader.TileMode.CLAMP
        )
    }
    val orchidPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            ox, oy, ox + inner, oy + inner,
            android.graphics.Color.parseColor("#D6BBFB"),
            android.graphics.Color.parseColor("#834CC2"),
            Shader.TileMode.CLAMP
        )
    }
    val voidPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#21123C")
    }
    val crossPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#FAF5FF")
        strokeWidth = 3.5f * s
        strokeCap = AndroidPaint.Cap.ROUND
    }

    canvas.drawPath(pathFrom(50f to 16f, 14f to 84f, 31f to 84f, 50f to 44f), orchidPaint)
    canvas.drawPath(pathFrom(50f to 16f, 86f to 84f, 69f to 84f, 50f to 44f), orchidPaint)
    canvas.drawPath(pathFrom(14f to 16f, 31f to 16f, 50f to 56f, 50f to 84f), lightLavenderPaint)
    canvas.drawPath(pathFrom(86f to 16f, 69f to 16f, 50f to 56f, 50f to 84f), lightLavenderPaint)
    canvas.drawPath(pathFrom(50f to 36f, 61f to 50f, 50f to 64f, 39f to 50f), voidPaint)
    canvas.drawLine(ox + 45.5f * s, oy + 44.5f * s, ox + 54.5f * s, oy + 55.5f * s, crossPaint)
    canvas.drawLine(ox + 54.5f * s, oy + 44.5f * s, ox + 45.5f * s, oy + 55.5f * s, crossPaint)

    return result
}
