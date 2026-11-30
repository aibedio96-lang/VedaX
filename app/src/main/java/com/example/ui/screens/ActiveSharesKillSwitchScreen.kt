package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GhostTokenEntity
import com.example.engine.P2pTransferState
import com.example.ui.components.EnforceFlagSecureEffect
import com.example.ui.components.PurpleActionButton
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VedaXSurfaceCard
import com.example.ui.components.formatRemainingTtl
import com.example.ui.theme.VedaXThemeColors
import com.example.ui.theme.VibrantOrchid
import com.example.viewmodel.GhostTtlOption
import com.example.viewmodel.GhostViewerPayload

@Composable
fun ActiveSharesKillSwitchScreen(
    ghostTokens: List<GhostTokenEntity>,
    p2pState: P2pTransferState,
    activeGhostViewer: GhostViewerPayload?,
    onCreateGhostNote: (String, String, GhostTtlOption, Boolean, Boolean) -> Unit,
    onBroadcastPersonaP2p: (GhostTtlOption, Boolean) -> Unit,
    onStartNearbyReceive: () -> Unit,
    onStopNearbyP2p: () -> Unit,
    onOpenGhostViewer: (GhostTokenEntity) -> Unit,
    onCloseGhostViewer: () -> Unit,
    onRevokeToken: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onOpenSettings: (() -> Unit)? = null
) {
    val palette = VedaXThemeColors.current
    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val nearbyPermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            pendingAction?.invoke()
        }
        pendingAction = null
    }

    fun runWithNearbyPermissions(action: () -> Unit) {
        pendingAction = action
        permissionLauncher.launch(nearbyPermissions)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Vault",
                subtitle = "Self-destructing secrets & offline nearby sharing",
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showCreateNoteDialog = true },
                            border = BorderStroke(1.dp, palette.brandHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("create_ghost_note_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Secret", color = palette.textPrimary)
                        }
                        if (onOpenSettings != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.borderSubtle)
                            ) {
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("vault_settings_button")
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = "Open Settings", tint = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            )
        }

        // Plain Send Secret & Receive Nearby Buttons
        item {
            VedaXSurfaceCard(
                elevated = true,
                borderColor = VibrantOrchid.copy(alpha = 0.65f),
                contentPadding = PaddingValues(20.dp)
            ) {
                Text(
                    text = "Offline Nearby Share",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Send or receive directly with a phone next to you — no internet needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(12.dp))

                val statusBadge = when (p2pState) {
                    is P2pTransferState.Idle -> "Ready • Nearby radio off" to palette.textSecondary
                    is P2pTransferState.Advertising -> "Sharing: ${p2pState.payloadTitle}" to palette.textAccent
                    is P2pTransferState.Discovering -> "Looking for nearby VedaX phones..." to palette.warningAccent
                    is P2pTransferState.PeerFound -> "Connecting to ${p2pState.endpointName}..." to palette.textAccent
                    is P2pTransferState.Connected -> "Connected to ${p2pState.peerName}" to palette.verifiedAccent
                    is P2pTransferState.TransferSuccess -> p2pState.summary to palette.verifiedAccent
                    is P2pTransferState.Error -> p2pState.message to palette.alertAccent
                }
                StatusBadgePill(
                    text = statusBadge.first,
                    accentColor = statusBadge.second,
                    containerColor = palette.innerSurface,
                    icon = Icons.Default.WifiTethering
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PurpleActionButton(
                        text = "Send Secret",
                        icon = Icons.Default.WifiTethering,
                        onClick = {
                            runWithNearbyPermissions {
                                onBroadcastPersonaP2p(GhostTtlOption.MIN_15, true)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("p2p_drop_persona_button")
                    )
                    OutlinedButton(
                        onClick = {
                            if (p2pState is P2pTransferState.Idle || p2pState is P2pTransferState.Error || p2pState is P2pTransferState.TransferSuccess) {
                                runWithNearbyPermissions { onStartNearbyReceive() }
                            } else {
                                onStopNearbyP2p()
                            }
                        },
                        border = BorderStroke(1.dp, palette.brandHighlight),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("p2p_receive_button")
                    ) {
                        Icon(Icons.Default.Radar, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (p2pState is P2pTransferState.Discovering || p2pState is P2pTransferState.Advertising) "Stop" else "Receive Nearby",
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        if (ghostTokens.isEmpty()) {
            item {
                VedaXSurfaceCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(36.dp))
                        Text(
                            text = "Your Vault is empty",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Tap \"New Secret\" to lock a message or PIN that auto-deletes after viewing or when its timer ends.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        } else {
            items(ghostTokens, key = { it.tokenId }) { token ->
                val now = System.currentTimeMillis()
                val isExpired = now > token.expiresAt
                val isKilled = token.isRevoked || isExpired
                val totalTtl = (token.expiresAt - token.createdAt).coerceAtLeast(1L)
                val remainingFraction = ((token.expiresAt - now).coerceAtLeast(0L).toFloat() / totalTtl.toFloat()).coerceIn(0f, 1f)

                VedaXSurfaceCard(
                    borderColor = if (isKilled) palette.alertAccent.copy(alpha = 0.55f) else palette.brandHighlight.copy(alpha = 0.7f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = token.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (isKilled) "Key erased" else "Locked with AES-256",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        if (isKilled) {
                            IconButton(
                                onClick = { onDeleteRecord(token.tokenId) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = "Remove record", tint = palette.textSecondary)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (!isKilled) {
                        LinearProgressIndicator(
                            progress = { remainingFraction },
                            color = palette.warningAccent,
                            trackColor = palette.innerSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadgePill(
                            text = if (token.isRevoked) "Destroyed" else formatRemainingTtl(token.expiresAt, now),
                            accentColor = if (isKilled) palette.alertAccent else palette.warningAccent,
                            containerColor = if (isKilled) palette.alertContainer else palette.warningContainer,
                            icon = if (isKilled) Icons.Default.GppBad else Icons.Default.Timer
                        )
                        if (token.isViewOnce) {
                            StatusBadgePill(
                                text = "1-Time View",
                                accentColor = palette.textAccent,
                                containerColor = palette.innerSurface,
                                icon = Icons.Default.VisibilityOff
                            )
                        }
                    }

                    if (!isKilled) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenGhostViewer(token) },
                                border = BorderStroke(1.dp, palette.brandHighlight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_ghost_${token.tokenId}")
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open", color = palette.textPrimary)
                            }
                            OutlinedButton(
                                onClick = { onRevokeToken(token.tokenId) },
                                border = BorderStroke(1.dp, palette.alertAccent),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = palette.alertContainer,
                                    contentColor = palette.alertAccent
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("revoke_ghost_${token.tokenId}")
                            ) {
                                Icon(Icons.Default.GppBad, contentDescription = null, tint = palette.alertAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Destroy", color = palette.alertAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateNoteDialog) {
        CreateGhostNoteDialog(
            onConfirm = { title, secret, ttl, viewOnce, sendP2p ->
                showCreateNoteDialog = false
                if (sendP2p) {
                    runWithNearbyPermissions {
                        onCreateGhostNote(title, secret, ttl, viewOnce, true)
                    }
                } else {
                    onCreateGhostNote(title, secret, ttl, viewOnce, false)
                }
            },
            onDismiss = { showCreateNoteDialog = false }
        )
    }

    if (activeGhostViewer != null) {
        GhostViewerDialog(
            payload = activeGhostViewer,
            onClose = onCloseGhostViewer
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateGhostNoteDialog(
    onConfirm: (String, String, GhostTtlOption, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VedaXThemeColors.current
    var title by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var ttl by remember { mutableStateOf(GhostTtlOption.MIN_15) }
    var viewOnce by remember { mutableStateOf(true) }
    var sendP2p by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurfaceAlt,
        titleContentColor = palette.textPrimary,
        title = { Text("Create Timed Secret") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g., Door Code)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("Secret Text") },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GhostTtlOption.entries.forEach { opt ->
                        FilterChip(
                            selected = ttl == opt,
                            onClick = { ttl = opt },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text(opt.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Delete after 1 view", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    Switch(checked = viewOnce, onCheckedChange = { viewOnce = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Send to nearby phone", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    Switch(checked = sendP2p, onCheckedChange = { sendP2p = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (secret.isNotBlank()) onConfirm(title, secret, ttl, viewOnce, sendP2p)
                }
            ) {
                Text("Save Secret", color = palette.textAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        }
    )
}

@Composable
private fun GhostViewerDialog(
    payload: GhostViewerPayload,
    onClose: () -> Unit
) {
    val palette = VedaXThemeColors.current
    EnforceFlagSecureEffect()

    val token = when (payload) {
        is GhostViewerPayload.TextView -> payload.token
        is GhostViewerPayload.ImageView -> payload.token
        is GhostViewerPayload.BinarySavedView -> payload.token
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = palette.cardSurfaceAlt,
        titleContentColor = palette.textPrimary,
        title = {
            Column {
                Text(token.title)
                Spacer(Modifier.height(6.dp))
                StatusBadgePill(
                    text = if (token.isViewOnce) "Screenshots Blocked • Destroys on Close" else "Screenshots Blocked",
                    accentColor = palette.verifiedAccent,
                    containerColor = palette.verifiedContainer,
                    icon = Icons.Default.VisibilityOff
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (payload) {
                    is GhostViewerPayload.TextView -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.brandHighlight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = payload.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    is GhostViewerPayload.ImageView -> {
                        Image(
                            bitmap = payload.bitmap.asImageBitmap(),
                            contentDescription = "Protected secret image",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    is GhostViewerPayload.BinarySavedView -> {
                        Text(
                            text = "Unlocked ${payload.byteCount} bytes safely in memory. Closing wipes it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textAccent
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_ghost_viewer_button")
            ) {
                Text(if (token.isViewOnce) "Close & Destroy" else "Close", color = palette.alertAccent)
            }
        }
    )
}
