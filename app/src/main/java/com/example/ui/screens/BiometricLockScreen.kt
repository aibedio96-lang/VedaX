package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.components.VedaXLogo
import com.example.ui.components.findActivity
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeepAubergine
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.MutedLavenderText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PaleIris
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.VerifiedMint
import com.example.ui.theme.VibrantOrchid

private enum class FingerprintSensorStatus {
    FINGERPRINT_READY,
    DEVICE_PIN_ONLY,
    NOT_ENROLLED
}

@Composable
fun BiometricLockScreen(
    didFingerprint: String,
    hasVaultPassword: Boolean,
    passwordError: String?,
    onUnlocked: () -> Unit,
    onUnlockWithPassword: (String) -> Boolean,
    onSetupPassword: (newPassword: String) -> String?,
    onClearPasswordError: () -> Unit
) {
    val context = LocalContext.current

    val sensorStatus = remember {
        val bioManager = BiometricManager.from(context)
        val strongOrWeak = bioManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        val anyDeviceAuth = bioManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        when {
            strongOrWeak == BiometricManager.BIOMETRIC_SUCCESS -> FingerprintSensorStatus.FINGERPRINT_READY
            anyDeviceAuth == BiometricManager.BIOMETRIC_SUCCESS -> FingerprintSensorStatus.DEVICE_PIN_ONLY
            else -> FingerprintSensorStatus.NOT_ENROLLED
        }
    }

    var biometricError by remember { mutableStateOf<String?>(null) }
    var showPasswordEntry by remember(hasVaultPassword, sensorStatus) {
        mutableStateOf(hasVaultPassword && sensorStatus == FingerprintSensorStatus.NOT_ENROLLED)
    }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var showCreatePasswordDialog by remember { mutableStateOf(false) }
    var newPasswordDraft by remember { mutableStateOf("") }
    var confirmPasswordDraft by remember { mutableStateOf("") }
    var setupDialogError by remember { mutableStateOf<String?>(null) }

    var privacyMaskActive by remember { mutableStateOf(false) }
    var sealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { sealed = true }

    val sealSpring by animateFloatAsState(
        targetValue = if (sealed) 1f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "biometric_seal_spring"
    )

    val pulseTransition = rememberInfiniteTransition(label = "lock_pulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lock_halo_scale"
    )

    val title = stringResource(R.string.biometric_title)
    val subtitle = stringResource(R.string.biometric_subtitle)

    fun launchBiometricPrompt() {
        val activity = context.findActivity() as? FragmentActivity
        if (activity == null) {
            biometricError = "Authentication host unavailable. Use Vault Password."
            if (hasVaultPassword) showPasswordEntry = true
            return
        }
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val canAuth = BiometricManager.from(context).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            biometricError = if (hasVaultPassword) {
                "No fingerprint enrolled — unlock with your Vault Password."
            } else {
                "No fingerprint or screen lock detected on this device."
            }
            if (hasVaultPassword) showPasswordEntry = true
            return
        }

        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    biometricError = null
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    biometricError = errString.toString()
                    if (hasVaultPassword) {
                        showPasswordEntry = true
                    }
                }

                override fun onAuthenticationFailed() {
                    biometricError = "Fingerprint not recognized. Try again."
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    LaunchedEffect(sensorStatus) {
        if (sensorStatus != FingerprintSensorStatus.NOT_ENROLLED) {
            launchBiometricPrompt()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2B144D),
                        Color(0xFF170E2B),
                        Color(0xFF0C0B14)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Fingerprint Detector Indicator + Eye-Off Privacy Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when (sensorStatus) {
                                        FingerprintSensorStatus.FINGERPRINT_READY -> VerifiedMint
                                        FingerprintSensorStatus.DEVICE_PIN_ONLY -> ElectricLavender
                                        FingerprintSensorStatus.NOT_ENROLLED -> AlertCrimson
                                    }
                                )
                        )
                        Text(
                            text = when (sensorStatus) {
                                FingerprintSensorStatus.FINGERPRINT_READY -> "Fingerprint Detector Ready"
                                FingerprintSensorStatus.DEVICE_PIN_ONLY -> "Device PIN Lock Ready"
                                FingerprintSensorStatus.NOT_ENROLLED -> "No Fingerprint Enrolled"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PaleIris
                        )
                    }
                }

                IconButton(
                    onClick = { privacyMaskActive = !privacyMaskActive },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("lock_privacy_toggle")
                ) {
                    Icon(
                        imageVector = if (privacyMaskActive) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle lock screen privacy details",
                        tint = PaleIris.copy(alpha = 0.88f)
                    )
                }
            }

            Spacer(Modifier.weight(1f, fill = true).height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Luminous VedaX Brand Emblem
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(124.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(VibrantOrchid.copy(alpha = 0.36f), Color.Transparent)
                                ),
                                CircleShape
                            )
                    )
                    VedaXLogo(
                        size = 92.dp,
                        lockProgress = sealSpring,
                        contentDescriptionText = "VedaX security emblem"
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "VedaX",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = PaleIris
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (privacyMaskActive) "DID Hidden • Local Vault" else "Offline Privacy Shield",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedLavenderText,
                    textAlign = TextAlign.Center
                )
                if (!privacyMaskActive) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = didFingerprint,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricLavender.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(34.dp))

                // Glowing Concentric Fingerprint Detector Ring (tap to scan)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(134.dp)
                        .clip(CircleShape)
                        .clickable { launchBiometricPrompt() }
                        .testTag("fingerprint_detector_ring")
                ) {
                    Box(
                        modifier = Modifier
                            .size(122.dp)
                            .scale(haloScale)
                            .border(
                                width = 1.5.dp,
                                color = VibrantOrchid.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(ImperialPurple.copy(alpha = 0.55f), DeepAubergine.copy(alpha = 0.9f))
                                ),
                                CircleShape
                            )
                            .border(1.5.dp, ElectricLavender.copy(alpha = 0.72f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Tap fingerprint detector to unlock",
                            tint = SoftLilac,
                            modifier = Modifier.size(50.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Unlock Vault",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PaleIris
                )

                val activeError = passwordError ?: biometricError
                AnimatedVisibility(visible = activeError != null) {
                    Text(
                        text = activeError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(Modifier.height(22.dp))

                // Primary Dark Outlined Pill Button matching mockup ("Touch to Unlock")
                OutlinedButton(
                    onClick = {
                        if (sensorStatus != FingerprintSensorStatus.NOT_ENROLLED) {
                            launchBiometricPrompt()
                        } else if (hasVaultPassword) {
                            showPasswordEntry = true
                        } else {
                            showCreatePasswordDialog = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        contentColor = PaleIris
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("biometric_unlock_button")
                ) {
                    Icon(
                        imageVector = if (sensorStatus == FingerprintSensorStatus.NOT_ENROLLED && hasVaultPassword) {
                            Icons.Default.Lock
                        } else {
                            Icons.Default.Fingerprint
                        },
                        contentDescription = null,
                        tint = SoftLilac,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = when {
                            sensorStatus != FingerprintSensorStatus.NOT_ENROLLED -> "Touch to Unlock"
                            hasVaultPassword -> "Unlock with Vault Password"
                            else -> "Set Vault Password to Protect"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = PaleIris
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Vault Password Toggle / Setup Row
                if (hasVaultPassword) {
                    TextButton(
                        onClick = { showPasswordEntry = !showPasswordEntry },
                        modifier = Modifier.testTag("toggle_password_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Password,
                            contentDescription = null,
                            tint = ElectricLavender,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (showPasswordEntry) "Hide Password Field" else "Use Vault Password Instead",
                            color = ElectricLavender
                        )
                    }
                } else {
                    TextButton(
                        onClick = {
                            setupDialogError = null
                            newPasswordDraft = ""
                            confirmPasswordDraft = ""
                            showCreatePasswordDialog = true
                        },
                        modifier = Modifier.testTag("setup_vault_password_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Password,
                            contentDescription = null,
                            tint = ElectricLavender,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Add Vault Password Backup", color = ElectricLavender)
                    }
                }

                // Inline Password Unlock Form
                AnimatedVisibility(
                    visible = showPasswordEntry && hasVaultPassword,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, VibrantOrchid.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = {
                                    passwordInput = it
                                    if (passwordError != null) onClearPasswordError()
                                },
                                label = { Text("Vault Password", color = MutedLavenderText) },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (onUnlockWithPassword(passwordInput)) {
                                            passwordInput = ""
                                        }
                                    }
                                ),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Show or hide password",
                                            tint = ElectricLavender
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = VibrantOrchid,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                    focusedTextColor = PaleIris,
                                    unfocusedTextColor = PaleIris,
                                    cursorColor = ElectricLavender
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_password_input")
                            )

                            Button(
                                onClick = {
                                    if (onUnlockWithPassword(passwordInput)) {
                                        passwordInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalAmethyst,
                                    contentColor = PaleIris
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("vault_password_submit_button")
                            ) {
                                Text("Unlock Vault", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Only allow continuing without lock if NEITHER device lock NOR vault password is configured
                if (!hasVaultPassword && sensorStatus == FingerprintSensorStatus.NOT_ENROLLED) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = onUnlocked,
                        modifier = Modifier.testTag("biometric_fallback_continue")
                    ) {
                        Text(
                            text = "Continue without lock for now",
                            color = MutedLavenderText
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f, fill = true).height(20.dp))

            Text(
                text = "100% Offline • No internet required",
                style = MaterialTheme.typography.labelSmall,
                color = MutedLavenderText.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }

    if (showCreatePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePasswordDialog = false },
            containerColor = DeepAubergine,
            titleContentColor = PaleIris,
            textContentColor = MutedLavenderText,
            title = { Text("Create Vault Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Protects VedaX locally with PBKDF2-SHA256 before opening, alongside fingerprint detection.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newPasswordDraft,
                        onValueChange = {
                            newPasswordDraft = it
                            setupDialogError = null
                        },
                        label = { Text("New Password (4+ chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VibrantOrchid,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedTextColor = PaleIris,
                            unfocusedTextColor = PaleIris
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPasswordDraft,
                        onValueChange = {
                            confirmPasswordDraft = it
                            setupDialogError = null
                        },
                        label = { Text("Confirm Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VibrantOrchid,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedTextColor = PaleIris,
                            unfocusedTextColor = PaleIris
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (setupDialogError != null) {
                        Text(
                            text = setupDialogError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = AlertCrimson
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPasswordDraft != confirmPasswordDraft) {
                            setupDialogError = "Passwords do not match."
                            return@TextButton
                        }
                        val err = onSetupPassword(newPasswordDraft)
                        if (err != null) {
                            setupDialogError = err
                        } else {
                            showCreatePasswordDialog = false
                            showPasswordEntry = true
                            passwordInput = ""
                        }
                    }
                ) {
                    Text("Save Password", color = ElectricLavender, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePasswordDialog = false }) {
                    Text("Cancel", color = MutedLavenderText)
                }
            }
        )
    }
}
