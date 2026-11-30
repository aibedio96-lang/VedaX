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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PersonaProfile
import com.example.data.SecuritySettingsState
import com.example.services.ClipboardShieldStatus
import com.example.ui.components.PurpleActionButton
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VedaXLogo
import com.example.ui.components.VedaXSecurityRing
import com.example.ui.components.VedaXSurfaceCard
import com.example.ui.theme.DeepAubergine
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.VedaXThemeColors
import com.example.ui.theme.VerifiedMint
import com.example.ui.theme.VibrantOrchid
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()
    var showUrlInputDialog by remember { mutableStateOf(false) }
    var urlDraft by remember { mutableStateOf("") }
    var showClipboardSheet by remember { mutableStateOf(false) }

    val armedLayers = remember(clipboardStatus.isArmed, settings, activePersona) {
        listOf(
            true,
            clipboardStatus.isArmed,
            settings.stripExifByDefault || settings.stripPdfMetadataByDefault || settings.stripUrlTrackersByDefault,
            activePersona != null
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimal Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    VedaXLogo(
                        size = 40.dp,
                        lockProgress = 1f,
                        contentDescriptionText = "VedaX logo"
                    )
                    Column {
                        Text(
                            text = "VedaX",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Offline Privacy Shield",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        IconButton(
                            onClick = onToggleThemeMode,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hub_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (settings.useLightLavenderTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = "Switch light or dark lavender theme",
                                tint = palette.textAccent
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hub_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Open Settings",
                                tint = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Hero Privacy Status Banner at Top
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ImperialPurple,
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(ElectricLavender.copy(alpha = 0.55f), VibrantOrchid.copy(alpha = 0.4f))
                    )
                ),
                shadowElevation = if (palette.isLight) 8.dp else 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ImperialPurple, RoyalAmethyst, DeepPlum)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        VedaXSecurityRing(
                            armedLayers = armedLayers,
                            ringSize = 86.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadgePill(
                                    text = "${armedLayers.count { it }}/${armedLayers.size} Active",
                                    accentColor = VerifiedMint,
                                    containerColor = DeepAubergine.copy(alpha = 0.72f),
                                    icon = Icons.Default.VerifiedUser
                                )
                                StatusBadgePill(
                                    text = "AES-256",
                                    accentColor = SoftLilac,
                                    containerColor = DeepAubergine.copy(alpha = 0.55f)
                                )
                            }
                            Text(
                                text = "Your sharing is protected",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = PaleIris
                            )
                            Text(
                                text = "Everything runs locally on your phone with zero cloud tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftLilac
                            )
                        }
                    }
                }
            }
        }

        // Adaptive Smart Suggestion OR Dismissible Welcome Tip Banner
        item {
            val isCountingDown = clipboardStatus.countdownSecondsRemaining != null
            when {
                isCountingDown -> {
                    AdaptiveSuggestionBanner(
                        title = "Secret copied (${clipboardStatus.detectedCategory ?: "Text"})",
                        subtitle = "Auto-erasing clipboard in ${clipboardStatus.countdownSecondsRemaining}s",
                        actionLabel = "Wipe Now",
                        onAction = onWipeClipboardNow,
                        accent = palette.warningAccent
                    )
                }
                activeGhostCount > 0 -> {
                    AdaptiveSuggestionBanner(
                        title = "$activeGhostCount active timed secret(s) in Vault",
                        subtitle = "Tap to view or destroy them anytime",
                        actionLabel = "Open Vault",
                        onAction = onOpenVault,
                        accent = palette.textAccent
                    )
                }
                !clipboardStatus.isArmed -> {
                    AdaptiveSuggestionBanner(
                        title = "Clipboard auto-erase is paused",
                        subtitle = "Turn it on to clear copied passwords automatically",
                        actionLabel = "Turn On",
                        onAction = { onToggleClipboardShield(true) },
                        accent = palette.warningAccent
                    )
                }
                else -> {
                    AnimatedVisibility(
                        visible = !settings.dismissedHomeTip,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.cardSurfaceAlt,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.textAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Tip: Pick a profile below to control what you share, or tap any quick tool to clean a file first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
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

        // Active Identity Card (Ultra-Clean Swipeable Wallet)
        item {
            SectionHeaderRow(
                title = "Active Identity",
                subtitle = "Swipe to switch what others see when you share"
            )
            Spacer(Modifier.height(10.dp))

            if (personas.isNotEmpty()) {
                val activeIndex = personas.indexOfFirst { it.id == activePersona?.id }.coerceAtLeast(0)
                val pagerState = rememberPagerState(
                    initialPage = activeIndex,
                    pageCount = { personas.size }
                )

                LaunchedEffect(activeIndex) {
                    if (pagerState.currentPage != activeIndex && !pagerState.isScrollInProgress) {
                        pagerState.animateScrollToPage(activeIndex)
                    }
                }

                LaunchedEffect(pagerState.settledPage) {
                    val target = personas.getOrNull(pagerState.settledPage)
                    if (target != null && target.id != activePersona?.id) {
                        onSelectPersona(target.id)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    personas.forEachIndexed { idx, persona ->
                        val selected = persona.id == activePersona?.id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onSelectPersona(persona.id)
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = iconForPersona(persona.name),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (selected) PaleIris else palette.textAccent
                                )
                            },
                            label = {
                                Text(persona.name, style = MaterialTheme.typography.labelMedium)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImperialPurple,
                                selectedLabelColor = PaleIris,
                                containerColor = palette.cardSurface,
                                labelColor = palette.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = palette.borderSubtle,
                                selectedBorderColor = VibrantOrchid
                            ),
                            modifier = Modifier.testTag("persona_chip_${persona.id}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val persona = personas[page]
                    val exposedCount = persona.fields.count { it.isExposed && it.value.isNotBlank() }

                    VedaXSurfaceCard(
                        elevated = true,
                        borderColor = if (persona.id == activePersona?.id) VibrantOrchid else palette.borderSubtle,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(listOf(ImperialPurple, VibrantOrchid))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForPersona(persona.name),
                                        contentDescription = null,
                                        tint = PaleIris,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = persona.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${persona.roleLabel} • $exposedCount of ${persona.fields.size} details visible",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PurpleActionButton(
                                text = "Show QR",
                                icon = Icons.Default.QrCode2,
                                onClick = {
                                    onSelectPersona(persona.id)
                                    onOpenQrModal()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(if (persona.id == activePersona?.id) "hub_qr_button" else "hub_qr_button_${persona.id}")
                            )
                            OutlinedButton(
                                onClick = {
                                    onSelectPersona(persona.id)
                                    onOpenNfcModal()
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, palette.borderStrong.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag(if (persona.id == activePersona?.id) "hub_nfc_button" else "hub_nfc_button_${persona.id}")
                            ) {
                                Icon(Icons.Default.Nfc, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("NFC Tap", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // 4 Quick Tools in a Clean 2-Column Bento Grid
        item {
            SectionHeaderRow(
                title = "Quick Tools",
                subtitle = "Clean files, strip link trackers, or guard clipboard"
            )
            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoActionTile(
                        title = "Clean Photo",
                        subtitle = "Remove GPS & hide text",
                        badge = "PHOTO",
                        icon = Icons.Default.PhotoLibrary,
                        onClick = onPickPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_photo_sanitize_button")
                    )
                    BentoActionTile(
                        title = "Clean PDF",
                        subtitle = "Strip author metadata",
                        badge = "PDF",
                        icon = Icons.Default.Description,
                        onClick = onPickDocument,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_pdf_sanitize_button")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoActionTile(
                        title = "Clean Link",
                        subtitle = "Strip tracking codes",
                        badge = "URL",
                        icon = Icons.Default.Link,
                        onClick = { showUrlInputDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clean_url_button")
                    )
                    BentoActionTile(
                        title = "Clipboard Guard",
                        subtitle = when {
                            clipboardStatus.countdownSecondsRemaining != null ->
                                "Wiping in ${clipboardStatus.countdownSecondsRemaining}s"
                            clipboardStatus.isArmed -> "Auto-wipe ${clipboardStatus.totalCountdownSeconds}s"
                            else -> "Paused • Tap to set"
                        },
                        badge = if (clipboardStatus.isArmed) "ON" else "OFF",
                        icon = Icons.Default.Shield,
                        onClick = { showClipboardSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clipboard_guard_bento_button")
                    )
                }
            }
        }
    }

    if (showClipboardSheet) {
        val isCountingDown = clipboardStatus.countdownSecondsRemaining != null
        ModalBottomSheet(
            onDismissRequest = { showClipboardSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.bgMiddle,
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
                            text = "Clipboard Guard",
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
                        text = "Erase Now",
                        icon = Icons.Default.CleaningServices,
                        onClick = onWipeClipboardNow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clipboard_wipe_now_button")
                    )
                }

                TextButton(
                    onClick = onTestClipboardShield,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("clipboard_test_otp_button")
                ) {
                    Text(
                        text = "Try with sample code (482910)",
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
            containerColor = palette.cardSurfaceAlt,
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
private fun AdaptiveSuggestionBanner(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    accent: androidx.compose.ui.graphics.Color
) {
    val palette = VedaXThemeColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            TextButton(onClick = onAction) {
                Text(actionLabel, color = accent, fontWeight = FontWeight.Bold)
            }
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

@Composable
private fun BentoActionTile(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VedaXThemeColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bento_tile_spring"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .height(132.dp),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        shadowElevation = if (palette.isLight) 4.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(ImperialPurple, VibrantOrchid))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = PaleIris, modifier = Modifier.size(20.dp))
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.innerSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
