package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DecryptedPersonaField
import com.example.data.LedgerVerificationResult
import com.example.data.PersonaFieldType
import com.example.data.PersonaProfile
import com.example.data.ShareAuditEntity
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VedaXSurfaceCard
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.PaleIris
import com.example.ui.theme.VedaXThemeColors
import com.example.ui.theme.VibrantOrchid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IdentityProfilesScreen(
    personas: List<PersonaProfile>,
    auditLogs: List<ShareAuditEntity>,
    ledgerVerification: LedgerVerificationResult?,
    onActivatePersona: (Long) -> Unit,
    onToggleFieldExposure: (Long, Boolean) -> Unit,
    onCreatePersona: (String, String, List<Triple<PersonaFieldType, String, String>>) -> Unit,
    onUpsertField: (Long, Long?, PersonaFieldType, String, String) -> Unit,
    onDeleteField: (Long) -> Unit,
    onCopyFieldShielded: (String, String) -> Unit,
    onVerifyLedger: () -> Unit
) {
    val palette = VedaXThemeColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingFieldTarget by remember { mutableStateOf<Pair<Long, DecryptedPersonaField?>?>(null) }
    var showHashDetails by remember { mutableStateOf(false) }

    val displayedLogs = remember(auditLogs) { auditLogs.take(20) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Identity Profiles",
                subtitle = "Toggle which details are visible when you share a profile",
                trailing = {
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        border = BorderStroke(1.dp, palette.brandHighlight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("create_persona_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", color = palette.textPrimary)
                    }
                }
            )
        }

        if (personas.isEmpty()) {
            item {
                VedaXSurfaceCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(36.dp))
                        Text("No profiles yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(
                            text = "Create separate profiles like Work or Marketplace so you only share what is needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        } else {
            items(personas, key = { it.id }) { persona ->
                VedaXSurfaceCard(
                    elevated = persona.isActive,
                    borderColor = if (persona.isActive) VibrantOrchid else palette.borderSubtle,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${persona.roleLabel} • Tap a row to edit",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        FilterChip(
                            selected = persona.isActive,
                            onClick = { onActivatePersona(persona.id) },
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    if (persona.isActive) "Active" else "Use This",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImperialPurple,
                                selectedLabelColor = PaleIris,
                                containerColor = palette.innerSurface,
                                labelColor = palette.textSecondary
                            ),
                            modifier = Modifier.testTag("activate_persona_${persona.id}")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Simple toggle rows with brief helper subtitle
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        persona.fields.forEach { field ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.innerSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (field.isExposed) palette.brandHighlight.copy(alpha = 0.65f) else palette.borderSubtle.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingFieldTarget = persona.id to field }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = field.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textAccent
                                        )
                                        Text(
                                            text = field.value,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (field.isExposed) palette.textPrimary else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (field.isExposed) "Included in QR & NFC" else "Hidden when sharing",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary.copy(alpha = 0.85f)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onCopyFieldShielded(field.label, field.value) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy ${field.label}", tint = palette.textAccent, modifier = Modifier.size(16.dp))
                                    }
                                    Switch(
                                        checked = field.isExposed,
                                        onCheckedChange = { onToggleFieldExposure(field.id, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = PaleIris,
                                            checkedTrackColor = ImperialPurple,
                                            uncheckedThumbColor = palette.textSecondary,
                                            uncheckedTrackColor = palette.cardSurfaceAlt
                                        ),
                                        modifier = Modifier.testTag("field_switch_${field.id}")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { editingFieldTarget = persona.id to null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = palette.textAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Detail", color = palette.textAccent)
                    }
                }
            }
        }

        // Clean Share Activity Log + Tap Verify to Check Hashes
        item {
            SectionHeaderRow(
                title = "Share Activity",
                subtitle = "Local tamper-proof record of everything you shared",
                trailing = {
                    TextButton(
                        onClick = {
                            onVerifyLedger()
                            showHashDetails = !showHashDetails
                        },
                        modifier = Modifier.testTag("verify_ledger_button")
                    ) {
                        Text(
                            text = if (showHashDetails) "Verified ✓" else "Verify",
                            color = palette.textAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
            AnimatedVisibility(visible = showHashDetails && ledgerVerification != null) {
                ledgerVerification?.let { res ->
                    Column {
                        Spacer(Modifier.height(8.dp))
                        StatusBadgePill(
                            text = if (res.isChainIntact) {
                                "Tamper-free • ${res.verifiedSignatures}/${res.totalEntries} SHA-256 Verified"
                            } else {
                                "Integrity check failed"
                            },
                            accentColor = if (res.isChainIntact) palette.verifiedAccent else palette.alertAccent,
                            containerColor = if (res.isChainIntact) palette.verifiedContainer else palette.alertContainer,
                            icon = Icons.Default.VerifiedUser
                        )
                    }
                }
            }
        }

        if (displayedLogs.isEmpty()) {
            item {
                VedaXSurfaceCard {
                    Text(
                        text = "No shares recorded yet. Whenever you clean a file or share via QR/NFC, it appears here safely on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            itemsIndexed(displayedLogs, key = { _, item -> item.id }) { index, entry ->
                val isFirst = index == 0
                val isLast = index == displayedLogs.lastIndex
                val timeStr = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(entry.timestamp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(20.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(18.dp)
                                .background(
                                    if (isFirst) androidx.compose.ui.graphics.Color.Transparent
                                    else palette.brandHighlight.copy(alpha = 0.55f)
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ImperialPurple, VibrantOrchid)))
                                .border(1.5.dp, palette.verifiedAccent, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(
                                    if (isLast) androidx.compose.ui.graphics.Color.Transparent
                                    else palette.brandHighlight.copy(alpha = 0.35f)
                                )
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.personaName} • ${entry.channel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            Text(
                                text = entry.exposedFieldsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            AnimatedVisibility(visible = showHashDetails) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(Icons.Default.Link, contentDescription = null, tint = palette.verifiedAccent, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "sha256:${entry.blockHash.take(10)} ← ${entry.prevBlockHash.take(6)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = palette.verifiedAccent, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePersonaDialog(
            onCreate = { name, role, alias, phone, email ->
                val fields = listOf(
                    Triple(PersonaFieldType.ALIAS, "Name / Alias", alias),
                    Triple(PersonaFieldType.PHONE, "Phone", phone),
                    Triple(PersonaFieldType.EMAIL, "Email", email)
                )
                onCreatePersona(name, role, fields)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingFieldTarget?.let { (personaId, existing) ->
        EditFieldDialog(
            existing = existing,
            onSave = { type, label, value ->
                onUpsertField(personaId, existing?.id, type, label, value)
                editingFieldTarget = null
            },
            onDelete = if (existing != null) {
                {
                    onDeleteField(existing.id)
                    editingFieldTarget = null
                }
            } else null,
            onDismiss = { editingFieldTarget = null }
        )
    }
}

@Composable
private fun CreatePersonaDialog(
    onCreate: (String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VedaXThemeColors.current
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurfaceAlt,
        titleContentColor = palette.textPrimary,
        title = { Text("New Identity Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name (e.g., Shopping)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("What is it for?") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) onCreate(name, role, alias, phone, email)
                }
            ) {
                Text("Save Profile", color = palette.textAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditFieldDialog(
    existing: DecryptedPersonaField?,
    onSave: (PersonaFieldType, String, String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val palette = VedaXThemeColors.current
    var selectedType by remember { mutableStateOf(existing?.fieldType ?: PersonaFieldType.ALIAS) }
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var value by remember { mutableStateOf(existing?.value ?: "") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurfaceAlt,
        titleContentColor = palette.textPrimary,
        title = { Text(if (existing == null) "Add Profile Detail" else "Edit Profile Detail") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = selectedType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        PersonaFieldType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.displayName) },
                                onClick = {
                                    selectedType = t
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value (Saved Encrypted)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary)
                )
            }
        },
        confirmButton = {
            Row {
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Detail", tint = palette.alertAccent)
                    }
                }
                TextButton(
                    onClick = {
                        if (value.isNotBlank()) onSave(selectedType, label, value)
                    }
                ) {
                    Text("Save", color = palette.textAccent)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        }
    )
}
