package com.example.services

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ClipboardShieldStatus(
    val isArmed: Boolean = true,
    val countdownSecondsRemaining: Int? = null,
    val totalCountdownSeconds: Int = 30,
    val detectedCategory: String? = null,
    val lastWipedAt: Long? = null,
    val totalWipesCount: Int = 0
)

/**
 * Coordinates Ephemeral Clipboard Shield detection, timed auto-wipe countdowns,
 * and immediate empty-clip overwriting.
 */
object ClipboardShieldController {

    private val scope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    private var countdownJob: Job? = null

    private val _status = MutableStateFlow(ClipboardShieldStatus())
    val status: StateFlow<ClipboardShieldStatus> = _status.asStateFlow()

    private var lastObservedHash: Int? = null

    private val otpRegex = Regex("""\b\d{4,8}\b""")
    private val ethWalletRegex = Regex("""\b0x[a-fA-F0-9]{40}\b""")
    private val btcWalletRegex = Regex("""\b(?:bc1|[13])[a-zA-HJ-NP-Z0-9]{25,39}\b""")
    private val ibanOrBankRegex = Regex("""\b[A-Z]{2}\d{2}[A-Z0-9]{11,30}\b""")
    private val cardRegex = Regex("""\b(?:\d[ \-]*?){13,19}\b""")
    private val seedPhraseHintRegex = Regex("""^(?:[a-z]+\s+){11,23}[a-z]+$""")

    fun setArmed(armed: Boolean) {
        _status.value = _status.value.copy(isArmed = armed)
        if (!armed) {
            countdownJob?.cancel()
            _status.value = _status.value.copy(
                countdownSecondsRemaining = null,
                detectedCategory = null
            )
        }
    }

    fun inspectCurrentClipboard(context: Context, wipeDurationSeconds: Int, forceArmIfAnyText: Boolean = false) {
        if (!_status.value.isArmed && !forceArmIfAnyText) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = cm.primaryClip ?: return
        if (clip.itemCount == 0) return
        val text = clip.getItemAt(0).text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) {
            lastObservedHash = null
            return
        }
        val currentHash = text.hashCode()
        if (currentHash == lastObservedHash && _status.value.countdownSecondsRemaining != null) return

        val category = classifySensitiveClipboardText(text)
            ?: if (forceArmIfAnyText) "Copied Secret" else null

        if (category != null) {
            lastObservedHash = currentHash
            startCountdown(context, wipeDurationSeconds, category)
        }
    }

    fun classifySensitiveClipboardText(text: String): String? {
        if (ethWalletRegex.containsMatchIn(text) || btcWalletRegex.containsMatchIn(text)) {
            return "Crypto Wallet Address"
        }
        if (seedPhraseHintRegex.matches(text)) {
            return "Recovery Seed Phrase"
        }
        if (ibanOrBankRegex.containsMatchIn(text) || cardRegex.containsMatchIn(text)) {
            return "Bank / Card Detail"
        }
        if (otpRegex.matches(text)) {
            return "One-Time Passcode (OTP)"
        }
        val hasUpper = text.any { it.isUpperCase() }
        val hasLower = text.any { it.isLowerCase() }
        val hasDigit = text.any { it.isDigit() }
        val hasSymbol = text.any { !it.isLetterOrDigit() && !it.isWhitespace() }
        if (text.length in 8..64 && !text.contains(" ") && (hasUpper && hasLower && hasDigit || hasSymbol && hasDigit)) {
            return "Password / API Token"
        }
        return null
    }

    fun startCountdown(context: Context, durationSeconds: Int, categoryLabel: String) {
        countdownJob?.cancel()
        val safeDuration = durationSeconds.coerceIn(5, 300)
        _status.value = _status.value.copy(
            isArmed = true,
            countdownSecondsRemaining = safeDuration,
            totalCountdownSeconds = safeDuration,
            detectedCategory = categoryLabel
        )

        // Start foreground countdown notification service safely
        runCatching {
            val svcIntent = Intent(context.applicationContext, ClipboardShieldService::class.java).apply {
                action = ClipboardShieldService.ACTION_START_COUNTDOWN
                putExtra(ClipboardShieldService.EXTRA_SECONDS, safeDuration)
                putExtra(ClipboardShieldService.EXTRA_CATEGORY, categoryLabel)
            }
            ContextCompat.startForegroundService(context.applicationContext, svcIntent)
        }

        countdownJob = scope.launch {
            var remaining = safeDuration
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _status.value = _status.value.copy(countdownSecondsRemaining = remaining)
            }
            wipeClipboardNow(context)
        }
    }

    fun copySensitiveWithShield(context: Context, label: String, secret: String, wipeDurationSeconds: Int) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, secret).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        cm.setPrimaryClip(clip)
        lastObservedHash = secret.hashCode()
        val category = classifySensitiveClipboardText(secret) ?: label
        startCountdown(context, wipeDurationSeconds, category)
    }

    fun wipeClipboardNow(context: Context, fromAutoTimer: Boolean = false) {
        if (fromAutoTimer && _status.value.countdownSecondsRemaining == null) {
            return
        }
        countdownJob?.cancel()
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (cm != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    cm.clearPrimaryClip()
                }
            }
            val emptyClip = ClipData.newPlainText("", "").apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    description.extras = PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
            }
            runCatching { cm.setPrimaryClip(emptyClip) }
        }
        lastObservedHash = null
        _status.value = _status.value.copy(
            countdownSecondsRemaining = null,
            detectedCategory = null,
            lastWipedAt = System.currentTimeMillis(),
            totalWipesCount = _status.value.totalWipesCount + 1
        )
        runCatching {
            val stopIntent = Intent(context.applicationContext, ClipboardShieldService::class.java).apply {
                action = ClipboardShieldService.ACTION_STOP_COUNTDOWN
            }
            context.applicationContext.startService(stopIntent)
        }
    }
}
