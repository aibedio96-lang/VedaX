package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.VedaXThemeColors
import com.example.ui.theme.VibrantOrchid

@Composable
fun VedaXSurfaceCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = VedaXThemeColors.current
    val resolvedBorder = borderColor ?: palette.borderSubtle
    val topSurface = if (elevated) palette.cardElevated else palette.cardSurface
    val bottomSurface = if (elevated) {
        palette.brandPrimary.copy(alpha = if (palette.isLight) 0.08f else 0.24f)
    } else {
        palette.cardSurfaceAlt.copy(alpha = if (palette.isLight) 0.5f else 0.72f)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = topSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.borderStrong.copy(alpha = if (elevated) 0.55f else 0.30f),
                    resolvedBorder.copy(alpha = 0.75f)
                )
            )
        ),
        shadowElevation = if (palette.isLight) (if (elevated) 6.dp else 2.dp) else 0.dp,
        tonalElevation = if (elevated) 6.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(topSurface, bottomSurface)
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Animated V+X Security Ring showing 4 armed protection layers around the central VedaX emblem.
 */
@Composable
fun VedaXSecurityRing(
    armedLayers: List<Boolean>,
    ringSize: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val palette = VedaXThemeColors.current
    val armedCount = armedLayers.count { it }
    val targetProgress = (armedCount.toFloat() / armedLayers.size.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 1f)
    val animatedLockProgress by animateFloatAsState(
        targetValue = 0.65f + (targetProgress * 0.35f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ring_lock_seal"
    )

    val infinite = rememberInfiniteTransition(label = "ring_halo")
    val haloAlpha by infinite.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    val activeColor = palette.verifiedAccent
    val brandAccent = VibrantOrchid
    val inactiveColor = palette.borderSubtle.copy(alpha = 0.35f)

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = 5.5.dp.toPx()
            val inset = strokePx / 2f + 3.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Outer subtle halo
            drawCircle(
                color = brandAccent.copy(alpha = haloAlpha * 0.28f),
                radius = size.minDimension / 2f - 1.dp.toPx(),
                style = Stroke(width = 1.5.dp.toPx())
            )

            val segments = armedLayers.size.coerceAtLeast(4)
            val gapDeg = 14f
            val sweepPerSegment = (360f - gapDeg * segments) / segments
            for (i in 0 until segments) {
                val isArmed = armedLayers.getOrElse(i) { true }
                val startAngle = -90f + i * (sweepPerSegment + gapDeg) + gapDeg / 2f
                drawArc(
                    color = if (isArmed) {
                        if (i % 2 == 0) activeColor else ElectricLavender
                    } else {
                        inactiveColor
                    },
                    startAngle = startAngle,
                    sweepAngle = sweepPerSegment,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(ringSize * 0.64f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ImperialPurple.copy(alpha = 0.85f),
                            palette.cardSurfaceAlt
                        )
                    )
                )
                .border(1.dp, ElectricLavender.copy(alpha = 0.38f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            VedaXLogo(
                size = ringSize * 0.42f,
                lockProgress = animatedLockProgress,
                contentDescriptionText = "VedaX security ring emblem"
            )
        }
    }
}

@Composable
fun StatusBadgePill(
    text: String,
    accentColor: Color,
    containerColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PurpleActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val palette = VedaXThemeColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "button_spring"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .height(50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = PaleIris,
            disabledContainerColor = palette.cardElevated,
            disabledContentColor = palette.textSecondary.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(
                            colors = listOf(ImperialPurple, RoyalAmethyst, VibrantOrchid)
                        )
                    } else {
                        Brush.horizontalGradient(listOf(palette.cardElevated, palette.cardElevated))
                    },
                    shape = RoundedCornerShape(16.dp)
                )
                .border(
                    width = 1.dp,
                    color = if (enabled) SoftLilac.copy(alpha = 0.48f) else palette.borderSubtle,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = PaleIris
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = PaleIris,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = VedaXThemeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * Enforces Android FLAG_SECURE while the composable is active (e.g., View-Once Ghost Viewer).
 */
@Composable
fun EnforceFlagSecureEffect() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val activity = context.findActivity()
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun formatRemainingTtl(expiresAt: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (expiresAt - now).coerceAtLeast(0L)
    if (diff == 0L) return "Expired"
    val totalMinutes = diff / 60_000L
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0 -> "${hours}h ${mins}m left"
        mins > 0 -> "${mins}m left"
        else -> "${(diff / 1000L).coerceAtLeast(1)}s left"
    }
}
