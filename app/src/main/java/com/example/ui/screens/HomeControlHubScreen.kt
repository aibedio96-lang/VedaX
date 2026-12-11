package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PersonaProfile
import com.example.data.SecuritySettingsState
import com.example.services.ClipboardShieldStatus
import com.example.ui.components.PurpleActionButton
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.VedaXThemeColors
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeControlHubScreen(
    personas: List<PersonaProfile>,
    activePersona: PersonaProfile?,
    clipboardStatus: ClipboardShieldStatus,
    settings: SecuritySettingsState,
    didFingerprint: String,
    activeGhostCount: Int,
    onSelectPersona: (Long) -> Unit,
    onOpenQrModal: () -> Unit,
    onOpenNfcModal: () -> Unit,
    onToggleClipboardShield: (Boolean) -> Unit,
    onInspectClipboard: () -> Unit,
    onTestClipboardShield: () -> Unit,
    onWipeClipboardNow: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickDocument: () -> Unit,
    onCleanUrlSubmitted: (String) -> Unit,
    onDismissTip: () -> Unit,
    onOpenVault: () -> Unit,
    onToggleThemeMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = VedaXThemeColors.current
    var showUrlInputDialog by remember { mutableStateOf(false) }
    var urlDraft by remember { mutableStateOf("") }
    var showCleanChooserSheet by remember { mutableStateOf(false) }
    var showClipboardSheet by remember { mutableStateOf(false) }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val isCountingDown = clipboardStatus.countdownSecondsRemaining != null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Top Header: "VedaX" + Green "PROTECTED" badge + Settings/Theme
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "VedaX",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.verifiedContainer,
                        border = BorderStroke(1.dp, palette.verifiedAccent.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = palette.verifiedAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "PROTECTED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.verifiedAccent
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleThemeMode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (settings.useLightLavenderTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = "Switch light or dark theme",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Open Settings",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Dynamic Greeting Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = when {
                        isCountingDown -> "Secret detected in clipboard • wiping in ${clipboardStatus.countdownSecondsRemaining}s"
                        activeGhostCount > 0 -> "Your device is protected • $activeGhostCount timed item(s) in Vault"
                        else -> "Your device is fully protected"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCountingDown) palette.warningAccent else palette.textSecondary
                )
            }
        }

        // Adaptive Vault Quick Banner only when timed drops are active
        if (activeGhostCount > 0) {
            item {
                Surface(
                    onClick = onOpenVault,
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "$activeGhostCount active timed item(s) in Vault",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Card 1: Clean Photo or File (matches mockup)
        item {
            HomeActionCard(
                icon = Icons.Default.PhotoLibrary,
                title = "Clean Photo or File",
                subtitle = "Remove location, camera data & private info",
                onClick = { showCleanChooserSheet = true },
                trailingChevron = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactLavenderActionPill(
                        label = "Photo",
                        icon = Icons.Default.PhotoLibrary,
                        onClick = onPickPhoto,
                        modifier = Modifier.testTag("pick_photo_sanitize_button")
                    )
                    CompactLavenderActionPill(
                        label = "PDF",
                        icon = Icons.Default.Description,
                        onClick = onPickDocument,
                        modifier = Modifier.testTag("pick_pdf_sanitize_button")
                    )
                    CompactLavenderActionPill(
                        label = "Link",
                        icon = Icons.Default.Link,
                        onClick = { showUrlInputDialog = true },
                        modifier = Modifier.testTag("clean_url_button")
                    )
                }
            }
        }

        // Card 2: Share Safe ID (matches mockup + persona switcher & QR/NFC)
        item {
            val exposedCount = activePersona?.fields?.count { it.isExposed && it.value.isNotBlank() } ?: 0
            HomeActionCard(
                icon = Icons.Default.QrCode2,
                title = "Share Safe ID",
                subtitle = if (activePersona != null) {
                    "${activePersona.name} ($exposedCount visible) • Temporary QR or NFC profile"
                } else {
                    "Generate a temporary QR or NFC profile"
                },
                onClick = onOpenQrModal,
                trailingChevron = true
            ) {
                if (personas.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        personas.forEach { persona ->
                            val selected = persona.id == activePersona?.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPersona(persona.id) },
                                shape = RoundedCornerShape(12.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = iconForPersona(persona.name),
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (selected) PaleIris else palette.textAccent
                                    )
                                },
                                label = { Text(persona.name, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ImperialPurple,
                                    selectedLabelColor = PaleIris,
                                    containerColor = palette.innerSurface,
                                    labelColor = palette.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = palette.borderSubtle,
                                    selectedBorderColor = ImperialPurple
                                ),
                                modifier = Modifier.testTag("persona_chip_${persona.id}")
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactLavenderActionPill(
                        label = "Show QR",
                        icon = Icons.Default.QrCode2,
                        onClick = onOpenQrModal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_qr_button")
                    )
                    CompactLavenderActionPill(
                        label = "NFC Tap",
                        icon = Icons.Default.Nfc,
                        onClick = onOpenNfcModal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_nfc_button")
                    )
                }
            }
        }

        // Card 3: Wipe Clipboard (matches mockup with full-width purple "Wipe Now" button)
        item {
            HomeActionCard(
                icon = Icons.Default.CleaningServices,
                title = "Wipe Clipboard",
                subtitle = when {
                    isCountingDown -> "Wiping ${clipboardStatus.detectedCategory ?: "secret"} in ${clipboardStatus.countdownSecondsRemaining}s"
                    clipboardStatus.isArmed -> "Clear copied text & passwords immediately"
                    else -> "Auto-wipe paused • Tap options to turn on"
                },
                onClick = { showClipboardSheet = true },
                trailingChevron = false,
                trailingText = if (clipboardStatus.isArmed) "${clipboardStatus.totalCountdownSeconds}s Guard" else "Paused",
                trailingTag = "clipboard_guard_bento_button"
            ) {
                Button(
                    onClick = onWipeClipboardNow,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = PaleIris
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("clipboard_wipe_now_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(listOf(RoyalAmethyst, ImperialPurple)),
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Wipe Now",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PaleIris
                        )
                    }
                }
            }
        }

        // Dismissible Onboarding Tip (subtle footer)
        if (!settings.dismissedHomeTip) {
            item {
                AnimatedVisibility(
                    visible = !settings.dismissedHomeTip,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardSurfaceAlt,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "All cleaning happens 100% locally on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onDismissTip,
                                modifier = Modifier.testTag("dismiss_home_tip_button")
                            ) {
                                Text("Got it", color = palette.textAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    // Clean Photo / PDF / Link Picker Sheet
    if (showCleanChooserSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCleanChooserSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.cardSurface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Clean Before Sharing",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Choose what you want to strip of location tags, metadata, or tracking links.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                SheetOptionRow(
                    icon = Icons.Default.PhotoLibrary,
                    title = "Clean Photo",
                    subtitle = "Remove GPS, camera info & blur sensitive text",
                    onClick = {
                        showCleanChooserSheet = false
                        onPickPhoto()
                    }
                )
                SheetOptionRow(
                    icon = Icons.Default.Description,
                    title = "Clean PDF Document",
                    subtitle = "Flatten document & erase author/app tags",
                    onClick = {
                        showCleanChooserSheet = false
                        onPickDocument()
                    }
                )
                SheetOptionRow(
                    icon = Icons.Default.Link,
                    title = "Clean Tracking Link",
                    subtitle = "Remove utm, fbclid & referral trackers",
                    onClick = {
                        showCleanChooserSheet = false
                        showUrlInputDialog = true
                    }
                )
            }
        }
    }

    // Clipboard Guard Sheet
    if (showClipboardSheet) {
        ModalBottomSheet(
            onDismissRequest = { showClipboardSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.cardSurface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clipboard Auto-Wipe",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Automatically erases passwords & OTP codes after ${clipboardStatus.totalCountdownSeconds}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = clipboardStatus.isArmed,
                        onCheckedChange = onToggleClipboardShield,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PaleIris,
                            checkedTrackColor = ImperialPurple,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.innerSurface
                        ),
                        modifier = Modifier.testTag("clipboard_shield_switch")
                    )
                }

                AnimatedVisibility(visible = isCountingDown) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Wiping ${clipboardStatus.detectedCategory ?: "secret"} in ${clipboardStatus.countdownSecondsRemaining}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.warningAccent
                        )
                        val progress = (clipboardStatus.countdownSecondsRemaining ?: 0).toFloat() /
                            clipboardStatus.totalCountdownSeconds.coerceAtLeast(1).toFloat()
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            color = palette.warningAccent,
                            trackColor = palette.innerSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onInspectClipboard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("clipboard_inspect_button")
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check Now", color = palette.textPrimary)
                    }
                    PurpleActionButton(
                        text = "Wipe Now",
                        icon = Icons.Default.CleaningServices,
                        onClick = onWipeClipboardNow,
                        modifier = Modifier.weight(1f)
                    )
                }

                TextButton(
                    onClick = onTestClipboardShield,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("clipboard_test_otp_button")
                ) {
                    Text(
                        text = "Test with sample code (482910)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textAccent
                    )
                }
            }
        }
    }

    if (showUrlInputDialog) {
        AlertDialog(
            onDismissRequest = { showUrlInputDialog = false },
            containerColor = palette.cardSurface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Clean a Link") },
            text = {
                Column {
                    Text(
                        text = "Paste any web link to remove hidden tracking tags before you share it.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        placeholder = { Text("https://example.com/?utm_source=x&fbclid=123") },
                        singleLine = false,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.brandHighlight,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("url_input_field")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toClean = urlDraft.ifBlank {
                            "https://shop.example.com/item?id=42&utm_source=promo&fbclid=IwAR9xyz&si=track99"
                        }
                        showUrlInputDialog = false
                        urlDraft = ""
                        onCleanUrlSubmitted(toClean)
                    },
                    modifier = Modifier.testTag("url_clean_confirm_button")
                ) {
                    Text("Clean Link", color = palette.textAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlInputDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun HomeActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingChevron: Boolean,
    trailingText: String? = null,
    trailingTag: String? = null,
    footerContent: (@Composable () -> Unit)? = null
) {
    val palette = VedaXThemeColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "home_card_spring"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        shadowElevation = if (palette.isLight) 4.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.iconTileBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.textAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trailingChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textSecondary
                    )
                } else if (trailingText != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.innerSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = if (trailingTag != null) Modifier.testTag(trailingTag) else Modifier
                    ) {
                        Text(
                            text = trailingText,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            footerContent?.invoke()
        }
    }
}

@Composable
private fun CompactLavenderActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VedaXThemeColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = palette.innerSurface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = VedaXThemeColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.innerSurface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.iconTileBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.textAccent)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textSecondary)
        }
    }
}

private fun iconForPersona(name: String): ImageVector {
    val lower = name.lowercase()
    return when {
        "work" in lower -> Icons.Default.Work
        "market" in lower || "buyer" in lower -> Icons.Default.ShoppingBag
        "deliver" in lower || "courier" in lower -> Icons.Default.LocalShipping
        "social" in lower -> Icons.Default.Public
        else -> Icons.Default.Badge
    }
}
