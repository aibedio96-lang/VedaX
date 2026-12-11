package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.SecuritySettingsState
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VedaXSurfaceCard
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.VedaXThemeColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecuritySettingsScreen(
    settings: SecuritySettingsState,
    didFingerprint: String,
    cacheBytes: Long,
    onUpdateSettings: ((SecuritySettingsState) -> SecuritySettingsState) -> Unit,
    onSetOrUpdatePassword: (currentPassword: String?, newPassword: String) -> String?,
    onRemovePassword: (currentPassword: String) -> String?,
    onPurgeCacheNow: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val palette = VedaXThemeColors.current
    val context = LocalContext.current
    val fingerprintHardwareReady = remember {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }
    val deviceLockReady = remember {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showRemovePasswordDialog by remember { mutableStateOf(false) }
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textAccent
                        )
                    }
                }
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Fingerprint detector, vault password & cleaning defaults",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // Theme Polarity
        item {
            VedaXSurfaceCard(
                elevated = true,
                borderColor = palette.brandHighlight.copy(alpha = 0.55f),
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (settings.useLightLavenderTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = palette.textAccent
                        )
                        Column {
                            Text(
                                text = "Light Lavender Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (settings.useLightLavenderTheme) {
                                    "Clean crisp white & soft lavender UI"
                                } else {
                                    "Dark #663399 twilight theme"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = settings.useLightLavenderTheme,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(useLightLavenderTheme = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PaleIris,
                            checkedTrackColor = ImperialPurple,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.innerSurface
                        ),
                        modifier = Modifier.testTag("theme_mode_switch")
                    )
                }
            }
        }

        // Pre-Open Fingerprint Detector & Vault Password
        item {
            VedaXSurfaceCard(contentPadding = PaddingValues(20.dp)) {
                Text(
                    text = "Vault Security & Pre-Open Lock",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(8.dp))

                SettingToggleRow(
                    title = "Fingerprint Detector on Open",
                    subtitle = when {
                        fingerprintHardwareReady -> "Fingerprint scanner verified & active on app open"
                        deviceLockReady -> "Device PIN / Pattern detector active on open"
                        else -> "No biometric enrolled — add a Vault Password below"
                    },
                    checked = settings.biometricLockEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(biometricLockEnabled = checked) } }
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Vault Password",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (settings.hasVaultPassword) {
                                "Active (PBKDF2-SHA256 encrypted)"
                            } else {
                                "Not set — recommended as fallback unlock"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.hasVaultPassword) palette.verifiedAccent else palette.textSecondary
                        )
                    }
                    StatusBadgePill(
                        text = if (settings.hasVaultPassword) "Set" else "Off",
                        accentColor = if (settings.hasVaultPassword) palette.verifiedAccent else palette.textSecondary,
                        containerColor = if (settings.hasVaultPassword) palette.verifiedContainer else palette.innerSurface
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            currentPwd = ""
                            newPwd = ""
                            confirmPwd = ""
                            dialogError = null
                            showPasswordDialog = true
                        },
                        border = BorderStroke(1.dp, palette.brandHighlight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_set_password_button")
                    ) {
                        Icon(Icons.Default.Password, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (settings.hasVaultPassword) "Change Password" else "Set Password",
                            color = palette.textPrimary
                        )
                    }
                    if (settings.hasVaultPassword) {
                        OutlinedButton(
                            onClick = {
                                currentPwd = ""
                                dialogError = null
                                showRemovePasswordDialog = true
                            },
                            border = BorderStroke(1.dp, palette.alertAccent.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_remove_password_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.alertAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", color = palette.alertAccent)
                        }
                    }
                }
            }
        }

        // Clipboard Wipe Timer
        item {
            VedaXSurfaceCard(contentPadding = PaddingValues(20.dp)) {
                SectionHeaderRow(
                    title = "Clipboard Auto-Erase",
                    subtitle = "Clear copied secrets after"
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 120).forEach { sec ->
                        FilterChip(
                            selected = settings.clipboardWipeSeconds == sec,
                            onClick = { onUpdateSettings { it.copy(clipboardWipeSeconds = sec) } },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text("${sec}s", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImperialPurple,
                                selectedLabelColor = PaleIris,
                                containerColor = palette.innerSurface,
                                labelColor = palette.textSecondary
                            ),
                            modifier = Modifier.testTag("wipe_timer_${sec}s")
                        )
                    }
                }
            }
        }

        // Default Cleaning Rules
        item {
            VedaXSurfaceCard(contentPadding = PaddingValues(20.dp)) {
                Text(
                    text = "Automatic File Cleaning",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(8.dp))

                SettingToggleRow(
                    title = "Remove Photo Location & Camera Info",
                    subtitle = "Strips GPS and device tags automatically",
                    checked = settings.stripExifByDefault,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(stripExifByDefault = checked) } }
                )
                SettingToggleRow(
                    title = "Remove Hidden PDF Details",
                    subtitle = "Clears author and software tags",
                    checked = settings.stripPdfMetadataByDefault,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(stripPdfMetadataByDefault = checked) } }
                )
                SettingToggleRow(
                    title = "Clean Tracking Links",
                    subtitle = "Strips utm, fbclid, and tracking codes",
                    checked = settings.stripUrlTrackersByDefault,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(stripUrlTrackersByDefault = checked) } }
                )
            }
        }

        // Temp Storage
        item {
            VedaXSurfaceCard(contentPadding = PaddingValues(20.dp)) {
                Text("Clear Temp Files Every", style = MaterialTheme.typography.titleSmall, color = palette.textAccent)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15 to "15 Min", 60 to "1 Hour", 1440 to "24 Hours", 0 to "Manual").forEach { (mins, label) ->
                        FilterChip(
                            selected = settings.cacheCleanupIntervalMinutes == mins,
                            onClick = { onUpdateSettings { it.copy(cacheCleanupIntervalMinutes = mins) } },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImperialPurple,
                                selectedLabelColor = PaleIris,
                                containerColor = palette.innerSurface,
                                labelColor = palette.textSecondary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onPurgeCacheNow,
                    border = BorderStroke(1.dp, palette.brandHighlight),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("purge_cache_now_button")
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Temp Cache (${cacheBytes / 1024} KB)", color = palette.textPrimary)
                }
            }
        }

        // Offline Crypto Guarantee Card
        item {
            VedaXSurfaceCard(
                borderColor = palette.verifiedAccent.copy(alpha = 0.45f),
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = palette.verifiedAccent)
                    Text(
                        text = "Offline Privacy Guarantee",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadgePill(
                        text = "Zero Cloud",
                        accentColor = palette.verifiedAccent,
                        containerColor = palette.verifiedContainer,
                        icon = Icons.Default.VerifiedUser
                    )
                    StatusBadgePill(
                        text = "AES-256-GCM",
                        accentColor = palette.textAccent,
                        containerColor = palette.innerSurface,
                        icon = Icons.Default.Fingerprint
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Device ID: $didFingerprint",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textAccent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "All photo redactions, metadata removal, and encrypted keys stay 100% inside your phone's secure storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            containerColor = palette.cardSurface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text(if (settings.hasVaultPassword) "Change Vault Password" else "Set Vault Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (settings.hasVaultPassword) {
                        OutlinedTextField(
                            value = currentPwd,
                            onValueChange = { currentPwd = it; dialogError = null },
                            label = { Text("Current Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.brandHighlight,
                                unfocusedBorderColor = palette.borderSubtle,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; dialogError = null },
                        label = { Text("New Password (4+ chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.brandHighlight,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it; dialogError = null },
                        label = { Text("Confirm New Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.brandHighlight,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (dialogError != null) {
                        Text(dialogError!!, style = MaterialTheme.typography.labelSmall, color = palette.alertAccent)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPwd != confirmPwd) {
                            dialogError = "New passwords do not match."
                            return@TextButton
                        }
                        val err = onSetOrUpdatePassword(if (settings.hasVaultPassword) currentPwd else null, newPwd)
                        if (err != null) {
                            dialogError = err
                        } else {
                            showPasswordDialog = false
                        }
                    }
                ) {
                    Text("Save", color = palette.textAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (showRemovePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showRemovePasswordDialog = false },
            containerColor = palette.cardSurface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Remove Vault Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your current Vault Password to remove password protection.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = currentPwd,
                        onValueChange = { currentPwd = it; dialogError = null },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.brandHighlight,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (dialogError != null) {
                        Text(dialogError!!, style = MaterialTheme.typography.labelSmall, color = palette.alertAccent)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val err = onRemovePassword(currentPwd)
                        if (err != null) {
                            dialogError = err
                        } else {
                            showRemovePasswordDialog = false
                        }
                    }
                ) {
                    Text("Remove", color = palette.alertAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemovePasswordDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = VedaXThemeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PaleIris,
                checkedTrackColor = ImperialPurple,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.innerSurface
            )
        )
    }
}
