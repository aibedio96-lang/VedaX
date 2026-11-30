package com.example.ui.screens

import android.nfc.NfcAdapter
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PersonaProfile
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VedaXLogo
import com.example.ui.theme.DeepAubergine
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.VedaXThemeColors
import com.example.ui.theme.VerifiedMint
import com.example.ui.theme.VerifiedMintContainer
import com.example.ui.theme.VibrantOrchid
import com.example.viewmodel.QrPayloadMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicQrHandshakeModal(
    persona: PersonaProfile,
    qrBitmap: android.graphics.Bitmap?,
    qrMode: QrPayloadMode,
    payloadPreview: String,
    onModeChange: (QrPayloadMode) -> Unit,
    onToggleField: (Long, Boolean) -> Unit,
    onCopyPayload: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VedaXThemeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgMiddle,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Identity Pass",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Luminous #663399 live firewall QR pass",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_qr_modal")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close QR display", tint = palette.textAccent)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Luminous #663399 Apple Wallet-style Pass Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ImperialPurple,
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(SoftLilac.copy(alpha = 0.7f), VibrantOrchid.copy(alpha = 0.5f))
                    )
                ),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ImperialPurple,
                                    RoyalAmethyst,
                                    DeepPlum
                                )
                            )
                        )
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pass Top Header Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            VedaXLogo(size = 34.dp, contentDescriptionText = "VedaX Pass Emblem")
                            Column {
                                Text(
                                    text = persona.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PaleIris
                                )
                                Text(
                                    text = persona.roleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftLilac,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        StatusBadgePill(
                            text = "ECDSA P-256",
                            accentColor = VerifiedMint,
                            containerColor = VerifiedMintContainer,
                            icon = Icons.Default.VerifiedUser
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Mode Pills
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QrPayloadMode.entries.forEach { mode ->
                            FilterChip(
                                selected = qrMode == mode,
                                onClick = { onModeChange(mode) },
                                shape = RoundedCornerShape(12.dp),
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepAubergine,
                                    selectedLabelColor = PaleIris,
                                    containerColor = DeepPlum.copy(alpha = 0.65f),
                                    labelColor = ElectricLavender
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = qrMode == mode,
                                    borderColor = VibrantOrchid.copy(alpha = 0.5f),
                                    selectedBorderColor = SoftLilac
                                ),
                                modifier = Modifier.testTag("qr_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Crisp QR Window inside Pass
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = PaleIris,
                        border = BorderStroke(2.dp, SoftLilac.copy(alpha = 0.85f)),
                        modifier = Modifier.size(240.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Dynamic VedaX QR Code for ${persona.name}",
                                    modifier = Modifier
                                        .size(216.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                VedaXLogo(size = 72.dp)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Perforated Wallet Pass Tear-Line
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    ) {
                        drawLine(
                            color = ElectricLavender.copy(alpha = 0.45f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EXPOSED ATTRIBUTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricLavender
                        )
                        Text(
                            text = "${persona.fields.count { it.isExposed }}/${persona.fields.size} LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PaleIris
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Live Field Firewall",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textAccent,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            persona.fields.forEach { field ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (field.isExposed) palette.brandHighlight.copy(alpha = 0.65f) else palette.borderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(field.label, style = MaterialTheme.typography.labelMedium, color = palette.textAccent)
                            Text(
                                text = if (field.isExposed) field.value else "Hidden from QR",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (field.isExposed) palette.textPrimary else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = field.isExposed,
                            onCheckedChange = { onToggleField(field.id, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PaleIris,
                                checkedTrackColor = ImperialPurple,
                                uncheckedThumbColor = palette.textSecondary,
                                uncheckedTrackColor = palette.innerSurface
                            ),
                            modifier = Modifier.testTag("qr_field_toggle_${field.id}")
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { onCopyPayload(payloadPreview) },
                border = BorderStroke(1.dp, palette.brandHighlight),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("qr_copy_shielded_button")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy Handshake (Clipboard Shield)", color = palette.textPrimary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcBroadcastModal(
    persona: PersonaProfile,
    lastTapTimestamp: Long?,
    onDismiss: () -> Unit
) {
    val palette = VedaXThemeColors.current
    val context = LocalContext.current
    val nfcAdapter = NfcAdapter.getDefaultAdapter(context)
    val isNfcReady = nfcAdapter != null && nfcAdapter.isEnabled
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val transition = rememberInfiniteTransition(label = "nfc_wave")
    val waveScale by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Reverse),
        label = "nfc_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgMiddle,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NFC HCE Broadcast",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_nfc_modal")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Stop NFC broadcast", tint = palette.textAccent)
                }
            }

            Spacer(Modifier.height(20.dp))

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .scale(waveScale)
                        .border(2.dp, VibrantOrchid.copy(alpha = 0.5f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(ImperialPurple, RoyalAmethyst))
                        )
                        .border(1.5.dp, SoftLilac, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Nfc,
                        contentDescription = "NFC HCE Active",
                        tint = PaleIris,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            StatusBadgePill(
                text = when {
                    nfcAdapter == null -> "NFC Hardware Unavailable on Device"
                    !nfcAdapter.isEnabled -> "Enable NFC in Android Settings"
                    else -> "HCE Armed • AID F0564544415801"
                },
                accentColor = if (isNfcReady) palette.verifiedAccent else palette.warningAccent,
                containerColor = if (isNfcReady) palette.verifiedContainer else palette.warningContainer
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Tap phones back-to-back to transmit \"${persona.name}\" (${persona.fields.count { it.isExposed }} exposed fields) signed with ECDSA P-256.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            if (lastTapTimestamp != null) {
                val formatted = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastTapTimestamp))
                Spacer(Modifier.height(12.dp))
                StatusBadgePill(
                    text = "APDU Handshake Served at $formatted",
                    accentColor = palette.textAccent,
                    containerColor = palette.cardSurface
                )
            }
        }
    }
}
