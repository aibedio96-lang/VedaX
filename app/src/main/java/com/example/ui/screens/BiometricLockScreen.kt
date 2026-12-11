package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.components.PurpleActionButton
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VedaXLogo
import com.example.ui.components.findActivity
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ImperialPurple
import com.example.ui.theme.VedaXThemeColors
import com.example.ui.theme.VibrantOrchid

@Composable
fun BiometricLockScreen(
    didFingerprint: String,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val palette = VedaXThemeColors.current
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var noDeviceLockEnrolled by remember { mutableStateOf(false) }
    var sealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        sealed = true
    }

    val sealSpring by animateFloatAsState(
        targetValue = if (sealed) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "biometric_seal_spring"
    )

    val pulseTransition = rememberInfiniteTransition(label = "lock_pulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lock_halo_scale"
    )

    val title = stringResource(R.string.biometric_title)
    val subtitle = stringResource(R.string.biometric_subtitle)

    fun launchBiometricPrompt() {
        val activity = context.findActivity() as? FragmentActivity
        if (activity == null) {
            errorMessage = "Authentication host unavailable. Reopen VedaX to unlock."
            noDeviceLockEnrolled = false
            return
        }
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val canAuth = BiometricManager.from(context).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            val unenrolled = canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ||
                canAuth == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
            noDeviceLockEnrolled = unenrolled
            errorMessage = if (unenrolled) {
                "No device PIN or biometric lock is enrolled."
            } else {
                "Biometric sensor temporarily unavailable. Try again."
            }
            return
        }
        noDeviceLockEnrolled = false

        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    noDeviceLockEnrolled = false
                    errorMessage = null
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    noDeviceLockEnrolled = false
                    errorMessage = errString.toString()
                }

                override fun onAuthenticationFailed() {
                    noDeviceLockEnrolled = false
                    errorMessage = "Biometric verification did not match. Try again."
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

    LaunchedEffect(Unit) {
        launchBiometricPrompt()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ImperialPurple.copy(alpha = if (palette.isLight) 0.20f else 0.45f),
                        palette.bgTop
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(haloScale)
                        .border(
                            width = 1.5.dp,
                            color = VibrantOrchid.copy(alpha = 0.42f),
                            shape = CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(ImperialPurple.copy(alpha = 0.28f), palette.cardSurfaceAlt)
                            ),
                            CircleShape
                        )
                        .border(1.dp, ElectricLavender.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    VedaXLogo(
                        size = 86.dp,
                        lockProgress = sealSpring,
                        contentDescriptionText = "VedaX security lock emblem"
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "VedaX",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Hardware-Locked Local Privacy Proxy",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(14.dp))
            StatusBadgePill(
                text = didFingerprint,
                accentColor = palette.textAccent,
                containerColor = palette.cardSurface,
                icon = Icons.Default.Lock
            )

            if (errorMessage != null) {
                Spacer(Modifier.height(16.dp))
                StatusBadgePill(
                    text = errorMessage!!,
                    accentColor = palette.alertAccent,
                    containerColor = palette.alertContainer
                )
            }

            Spacer(Modifier.height(32.dp))
            PurpleActionButton(
                text = "Authenticate to Unlock",
                icon = Icons.Default.Fingerprint,
                onClick = {
                    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    val canAuth = BiometricManager.from(context).canAuthenticate(authenticators)
                    val unenrolled = canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ||
                        canAuth == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
                    if (unenrolled) {
                        onUnlocked()
                    } else {
                        launchBiometricPrompt()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("biometric_unlock_button")
            )

            if (noDeviceLockEnrolled && errorMessage != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onUnlocked,
                    modifier = Modifier.testTag("biometric_fallback_continue")
                ) {
                    Text(
                        text = "Continue without enrolled device lock",
                        color = palette.textAccent
                    )
                }
            }
        }
    }
}
