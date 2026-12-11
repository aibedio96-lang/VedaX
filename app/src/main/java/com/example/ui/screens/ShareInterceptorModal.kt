package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PersonaProfile
import com.example.engine.RedactionStyle
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PaleIris
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.VedaXThemeColors
import com.example.viewmodel.GhostTtlOption
import com.example.viewmodel.SanitizationSession

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareInterceptorModal(
    session: SanitizationSession,
    activePersona: PersonaProfile?,
    onToggleOcrBox: (String) -> Unit,
    onCycleOcrStyle: (String) -> Unit,
    onSetAllOcrRedacted: (Boolean) -> Unit,
    onUpdateOptions: (
        stripMetadata: Boolean?,
        attachPersona: Boolean?,
        wrapAsGhost: Boolean?,
        ghostTtl: GhostTtlOption?,
        ghostViewOnce: Boolean?
    ) -> Unit,
    onCopyCleanUrl: (String) -> Unit,
    onCleanAndForward: (sendViaP2p: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    if (session is SanitizationSession.Idle) return

    val palette = VedaXThemeColors.current
    var showAdvancedOptions by remember(session::class) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        var studioVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { studioVisible = true }

        AnimatedVisibility(
            visible = studioVisible,
            enter = scaleIn(
                initialScale = 0.95f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(220))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.bgTop, palette.bgMiddle, palette.bgBottom)
                        )
                    )
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("close_share_interceptor")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = "Clean & Share",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.innerSurface)
                                    .border(1.dp, palette.borderSubtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Local privacy lock active",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (session is SanitizationSession.ImageReady ||
                            session is SanitizationSession.PdfReady ||
                            session is SanitizationSession.UrlReady
                        ) {
                            val wrapAsGhost = when (session) {
                                is SanitizationSession.ImageReady -> session.wrapAsGhost
                                is SanitizationSession.PdfReady -> session.wrapAsGhost
                                is SanitizationSession.UrlReady -> session.wrapAsGhost
                                else -> false
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Button(
                                    onClick = { onCleanAndForward(false) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = PaleIris
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("clean_and_forward_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.horizontalGradient(listOf(RoyalAmethyst, ImperialPurple)),
                                                RoundedCornerShape(16.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = if (wrapAsGhost) Icons.Default.AutoFixHigh else Icons.Default.Send,
                                                contentDescription = null,
                                                tint = PaleIris,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (wrapAsGhost) "Save & Share Secret" else "Share Safely",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PaleIris
                                            )
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = { onCleanAndForward(true) },
                                    modifier = Modifier.testTag("forward_nearby_p2p_button")
                                ) {
                                    Icon(Icons.Default.WifiTethering, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Or send offline to a nearby phone", color = palette.textAccent)
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (session) {
                            is SanitizationSession.Processing -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 64.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(color = palette.brandHighlight)
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = session.statusMessage,
                                            color = palette.textAccent,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }

                            is SanitizationSession.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.alertContainer,
                                    border = BorderStroke(1.dp, palette.alertAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = session.message,
                                        color = palette.alertAccent,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }

                            is SanitizationSession.ImageReady -> {
                                val redactedCount = session.ocrBoxes.count { it.isRedacted }

                                // Zoomable Photo Preview Card matching mockup Screen 3
                                var zoomScale by remember(session.sourceUri) { mutableFloatStateOf(1f) }
                                var panOffset by remember(session.sourceUri) { mutableStateOf(Offset.Zero) }
                                val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
                                    val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                                    zoomScale = nextScale
                                    panOffset = if (nextScale <= 1.02f) Offset.Zero else panOffset + offsetChange
                                }

                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.borderSubtle),
                                    shadowElevation = if (palette.isLight) 4.dp else 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val aspect = (session.bitmap.width.toFloat() / session.bitmap.height.coerceAtLeast(1).toFloat())
                                            .coerceIn(0.7f, 1.75f)

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(aspect)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(ObsidianVoid)
                                        ) {
                                            BoxWithConstraints(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .transformable(state = transformState)
                                                    .graphicsLayer(
                                                        scaleX = zoomScale,
                                                        scaleY = zoomScale,
                                                        translationX = panOffset.x,
                                                        translationY = panOffset.y
                                                    )
                                            ) {
                                                val density = LocalDensity.current
                                                val boxW = with(density) { maxWidth.toPx() }
                                                val boxH = with(density) { maxHeight.toPx() }

                                                Image(
                                                    bitmap = session.bitmap.asImageBitmap(),
                                                    contentDescription = "Photo preview",
                                                    contentScale = ContentScale.FillBounds,
                                                    modifier = Modifier.fillMaxSize()
                                                )

                                                session.ocrBoxes.forEach { box ->
                                                    val leftDp = with(density) { (box.leftNorm * boxW).toDp() }
                                                    val topDp = with(density) { (box.topNorm * boxH).toDp() }
                                                    val wDp = with(density) { ((box.rightNorm - box.leftNorm) * boxW).coerceAtLeast(24f).toDp() }
                                                    val hDp = with(density) { ((box.bottomNorm - box.topNorm) * boxH).coerceAtLeast(20f).toDp() }

                                                    Box(
                                                        modifier = Modifier
                                                            .offset(x = leftDp, y = topDp)
                                                            .size(width = wDp, height = hDp)
                                                            .background(
                                                                when {
                                                                    box.isRedacted && box.style == RedactionStyle.BLACKOUT -> Color.Black.copy(alpha = 0.88f)
                                                                    box.isRedacted && box.style == RedactionStyle.PIXEL_BLUR -> RoyalAmethyst.copy(alpha = 0.74f)
                                                                    else -> palette.alertAccent.copy(alpha = 0.24f)
                                                                },
                                                                shape = RoundedCornerShape(4.dp)
                                                            )
                                                            .border(
                                                                width = 1.5.dp,
                                                                color = if (box.isRedacted) palette.textAccent else palette.alertAccent,
                                                                shape = RoundedCornerShape(4.dp)
                                                            )
                                                            .clickable { onToggleOcrBox(box.id) }
                                                            .testTag("ocr_box_${box.id}")
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Preparing photo for sharing",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                                        if (zoomScale <= 1.02f) panOffset = Offset.Zero
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = palette.textAccent, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(
                                                    onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(4f) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = palette.textAccent, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        zoomScale = 1f
                                                        panOffset = Offset.Zero
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset zoom", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                // Green Checkmark Status Pills matching Screen 3 mockup
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CleanStatusCheckPill(
                                        label = if (session.stripMetadata) {
                                            "GPS Location Removed"
                                        } else {
                                            "GPS Location Kept (Toggle Below)"
                                        },
                                        active = session.stripMetadata
                                    )
                                    CleanStatusCheckPill(
                                        label = if (session.exifFindings.isEmpty()) {
                                            "Camera Metadata Erased"
                                        } else {
                                            "Camera Metadata Erased (${session.exifFindings.size} tags)"
                                        },
                                        active = session.stripMetadata
                                    )
                                    CleanStatusCheckPill(
                                        label = if (session.ocrBoxes.isEmpty()) {
                                            "Faces & Text Checked"
                                        } else {
                                            "Faces & Text Blurred ($redactedCount/${session.ocrBoxes.size})"
                                        },
                                        active = true
                                    )
                                }

                                if (session.ocrBoxes.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { onSetAllOcrRedacted(true) }) {
                                            Text("Blur All Text", color = palette.textAccent)
                                        }
                                        TextButton(onClick = { onSetAllOcrRedacted(false) }) {
                                            Text("Show All", color = palette.textSecondary)
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        session.ocrBoxes.forEach { box ->
                                            FilterChip(
                                                selected = box.isRedacted,
                                                onClick = { onCycleOcrStyle(box.id) },
                                                shape = RoundedCornerShape(12.dp),
                                                label = {
                                                    Text(
                                                        "${box.category.label}: ${box.textSnippet} (${if (box.style == RedactionStyle.BLACKOUT) "Black" else "Blur"})",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ImperialPurple,
                                                    selectedLabelColor = PaleIris,
                                                    containerColor = palette.cardSurface,
                                                    labelColor = palette.textSecondary
                                                )
                                            )
                                        }
                                    }
                                }

                                // "Hide Private Info & Location" Switch Card matching Screen 3 mockup
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.borderSubtle),
                                    shadowElevation = if (palette.isLight) 3.dp else 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                text = "Hide Private Info & Location",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "Removes metadata & sensitive details",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                        Switch(
                                            checked = session.stripMetadata,
                                            onCheckedChange = { onUpdateOptions(it, null, null, null, null) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = PaleIris,
                                                checkedTrackColor = ImperialPurple,
                                                uncheckedThumbColor = palette.textSecondary,
                                                uncheckedTrackColor = palette.innerSurface
                                            ),
                                            modifier = Modifier.testTag("strip_exif_switch")
                                        )
                                    }
                                }

                                ExpandableMoreOptionsSection(
                                    expanded = showAdvancedOptions,
                                    onToggleExpand = { showAdvancedOptions = !showAdvancedOptions },
                                    activePersona = activePersona,
                                    attachPersona = session.attachPersona,
                                    wrapAsGhost = session.wrapAsGhost,
                                    ghostTtl = session.ghostTtl,
                                    ghostViewOnce = session.ghostViewOnce,
                                    onUpdateOptions = onUpdateOptions
                                )
                            }

                            is SanitizationSession.PdfReady -> {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.borderSubtle),
                                    shadowElevation = if (palette.isLight) 4.dp else 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(palette.iconTileBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Description, contentDescription = null, tint = palette.textAccent)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(session.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                                Text("Preparing PDF for sharing", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                            }
                                        }
                                        session.metadataFindings.forEach { finding ->
                                            CleanStatusCheckPill(
                                                label = "Removed ${finding.tag}: ${finding.originalValue}",
                                                active = session.stripMetadata
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Hide Author & Software Info", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                            Text("${session.metadataFindings.size} metadata tags stripped", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                        }
                                        Switch(
                                            checked = session.stripMetadata,
                                            onCheckedChange = { onUpdateOptions(it, null, null, null, null) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = PaleIris, checkedTrackColor = ImperialPurple)
                                        )
                                    }
                                }

                                ExpandableMoreOptionsSection(
                                    expanded = showAdvancedOptions,
                                    onToggleExpand = { showAdvancedOptions = !showAdvancedOptions },
                                    activePersona = activePersona,
                                    attachPersona = session.attachPersona,
                                    wrapAsGhost = session.wrapAsGhost,
                                    ghostTtl = session.ghostTtl,
                                    ghostViewOnce = session.ghostViewOnce,
                                    onUpdateOptions = onUpdateOptions
                                )
                            }

                            is SanitizationSession.UrlReady -> {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = palette.cardSurface,
                                    border = BorderStroke(1.dp, palette.borderSubtle),
                                    shadowElevation = if (palette.isLight) 4.dp else 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CleanStatusCheckPill(
                                            label = if (session.result.removedParams.isEmpty()) {
                                                "Link Already Clean"
                                            } else {
                                                "Removed ${session.result.removedParams.size} Tracking Tag(s)"
                                            },
                                            active = true
                                        )
                                        Text(
                                            text = session.result.cleanUrl,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary
                                        )
                                        if (session.result.removedParams.isNotEmpty()) {
                                            Text(
                                                text = session.result.originalUrl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.alertAccent,
                                                textDecoration = TextDecoration.LineThrough,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onCopyCleanUrl(session.result.cleanUrl) },
                                    border = BorderStroke(1.dp, palette.brandHighlight),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("copy_clean_url_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Copy Clean Link", color = palette.textPrimary)
                                }

                                ExpandableMoreOptionsSection(
                                    expanded = showAdvancedOptions,
                                    onToggleExpand = { showAdvancedOptions = !showAdvancedOptions },
                                    activePersona = activePersona,
                                    attachPersona = session.attachPersona,
                                    wrapAsGhost = session.wrapAsGhost,
                                    ghostTtl = session.ghostTtl,
                                    ghostViewOnce = session.ghostViewOnce,
                                    onUpdateOptions = onUpdateOptions
                                )
                            }

                            SanitizationSession.Idle -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanStatusCheckPill(
    label: String,
    active: Boolean
) {
    val palette = VedaXThemeColors.current
    Surface(
        shape = CircleShape,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        shadowElevation = if (palette.isLight) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = if (active) palette.verifiedAccent else palette.warningAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpandableMoreOptionsSection(
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    activePersona: PersonaProfile?,
    attachPersona: Boolean,
    wrapAsGhost: Boolean,
    ghostTtl: GhostTtlOption,
    ghostViewOnce: Boolean,
    onUpdateOptions: (Boolean?, Boolean?, Boolean?, GhostTtlOption?, Boolean?) -> Unit
) {
    val palette = VedaXThemeColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "More Sharing Options",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = buildString {
                            append(if (attachPersona) "Profile attached" else "No profile attached")
                            append(" • ")
                            append(if (wrapAsGhost) "Self-destructing (${ghostTtl.label})" else "Normal share")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle sharing options",
                    tint = palette.textAccent
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include ${activePersona?.name ?: "Active"} Profile",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Adds only your visible profile details",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = attachPersona,
                            onCheckedChange = { onUpdateOptions(null, it, null, null, null) },
                            colors = SwitchDefaults.colors(checkedThumbColor = PaleIris, checkedTrackColor = ImperialPurple),
                            modifier = Modifier.testTag("attach_persona_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Make It Self-Destruct",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Locks inside a timed AES-256 Vault secret",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = wrapAsGhost,
                            onCheckedChange = { onUpdateOptions(null, null, it, null, null) },
                            colors = SwitchDefaults.colors(checkedThumbColor = PaleIris, checkedTrackColor = ImperialPurple),
                            modifier = Modifier.testTag("wrap_ghost_switch")
                        )
                    }

                    AnimatedVisibility(visible = wrapAsGhost) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GhostTtlOption.entries.forEach { option ->
                                    FilterChip(
                                        selected = ghostTtl == option,
                                        onClick = { onUpdateOptions(null, null, null, option, null) },
                                        shape = RoundedCornerShape(12.dp),
                                        label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ImperialPurple,
                                            selectedLabelColor = PaleIris,
                                            containerColor = palette.innerSurface,
                                            labelColor = palette.textSecondary
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                                    Text("Delete after 1 view", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                                Switch(
                                    checked = ghostViewOnce,
                                    onCheckedChange = { onUpdateOptions(null, null, null, null, it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = PaleIris, checkedTrackColor = ImperialPurple)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
