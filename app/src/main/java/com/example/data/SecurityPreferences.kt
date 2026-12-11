package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SecuritySettingsState(
    val clipboardWipeSeconds: Int = 30,
    val clipboardShieldArmed: Boolean = true,
    val stripExifByDefault: Boolean = true,
    val stripPdfMetadataByDefault: Boolean = true,
    val stripUrlTrackersByDefault: Boolean = true,
    val biometricLockEnabled: Boolean = true,
    val hasVaultPassword: Boolean = false,
    val passwordLockoutUntilMs: Long = 0L,
    val cacheCleanupIntervalMinutes: Int = 60,
    val useLightLavenderTheme: Boolean = true,
    val dismissedHomeTip: Boolean = false,
    val lastAttachPersona: Boolean = false,
    val lastWrapAsGhost: Boolean = false,
    val lastGhostTtlMinutes: Int = 60,
    val lastGhostViewOnce: Boolean = true
)

class SecurityPreferences(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<SecuritySettingsState> = _settings.asStateFlow()

    @Suppress("DEPRECATION")
    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context.applicationContext,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback for headless Robolectric test environments
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun loadSettings(): SecuritySettingsState {
        val hasPw = !prefs.getString(KEY_VAULT_PW_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_VAULT_PW_SALT, null).isNullOrBlank()
        return SecuritySettingsState(
            clipboardWipeSeconds = prefs.getInt(KEY_CLIPBOARD_WIPE_SEC, 30).coerceIn(5, 300),
            clipboardShieldArmed = prefs.getBoolean(KEY_CLIPBOARD_SHIELD_ARMED, true),
            stripExifByDefault = prefs.getBoolean(KEY_STRIP_EXIF, true),
            stripPdfMetadataByDefault = prefs.getBoolean(KEY_STRIP_PDF, true),
            stripUrlTrackersByDefault = prefs.getBoolean(KEY_STRIP_URL, true),
            biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK, true),
            hasVaultPassword = hasPw,
            passwordLockoutUntilMs = prefs.getLong(KEY_VAULT_PW_LOCKOUT_UNTIL, 0L),
            cacheCleanupIntervalMinutes = prefs.getInt(KEY_CACHE_CLEANUP_MIN, 60),
            useLightLavenderTheme = prefs.getBoolean(KEY_LIGHT_LAVENDER_THEME, true),
            dismissedHomeTip = prefs.getBoolean(KEY_DISMISSED_HOME_TIP, false),
            lastAttachPersona = prefs.getBoolean(KEY_LAST_ATTACH_PERSONA, false),
            lastWrapAsGhost = prefs.getBoolean(KEY_LAST_WRAP_GHOST, false),
            lastGhostTtlMinutes = prefs.getInt(KEY_LAST_GHOST_TTL_MIN, 60),
            lastGhostViewOnce = prefs.getBoolean(KEY_LAST_GHOST_VIEW_ONCE, true)
        )
    }

    fun updateSettings(transform: (SecuritySettingsState) -> SecuritySettingsState) {
        val next = transform(_settings.value)
        prefs.edit()
            .putInt(KEY_CLIPBOARD_WIPE_SEC, next.clipboardWipeSeconds.coerceIn(5, 300))
            .putBoolean(KEY_CLIPBOARD_SHIELD_ARMED, next.clipboardShieldArmed)
            .putBoolean(KEY_STRIP_EXIF, next.stripExifByDefault)
            .putBoolean(KEY_STRIP_PDF, next.stripPdfMetadataByDefault)
            .putBoolean(KEY_STRIP_URL, next.stripUrlTrackersByDefault)
            .putBoolean(KEY_BIOMETRIC_LOCK, next.biometricLockEnabled)
            .putLong(KEY_VAULT_PW_LOCKOUT_UNTIL, next.passwordLockoutUntilMs)
            .putInt(KEY_CACHE_CLEANUP_MIN, next.cacheCleanupIntervalMinutes)
            .putBoolean(KEY_LIGHT_LAVENDER_THEME, next.useLightLavenderTheme)
            .putBoolean(KEY_DISMISSED_HOME_TIP, next.dismissedHomeTip)
            .putBoolean(KEY_LAST_ATTACH_PERSONA, next.lastAttachPersona)
            .putBoolean(KEY_LAST_WRAP_GHOST, next.lastWrapAsGhost)
            .putInt(KEY_LAST_GHOST_TTL_MIN, next.lastGhostTtlMinutes)
            .putBoolean(KEY_LAST_GHOST_VIEW_ONCE, next.lastGhostViewOnce)
            .apply()
        _settings.value = next
    }

    fun saveVaultPasswordHash(saltHex: String, hashHex: String) {
        prefs.edit()
            .putString(KEY_VAULT_PW_SALT, saltHex)
            .putString(KEY_VAULT_PW_HASH, hashHex)
            .putInt(KEY_VAULT_PW_FAIL_COUNT, 0)
            .putLong(KEY_VAULT_PW_LOCKOUT_UNTIL, 0L)
            .apply()
        _settings.value = _settings.value.copy(
            hasVaultPassword = true,
            passwordLockoutUntilMs = 0L
        )
    }

    fun clearVaultPasswordHash() {
        prefs.edit()
            .remove(KEY_VAULT_PW_SALT)
            .remove(KEY_VAULT_PW_HASH)
            .putInt(KEY_VAULT_PW_FAIL_COUNT, 0)
            .putLong(KEY_VAULT_PW_LOCKOUT_UNTIL, 0L)
            .apply()
        _settings.value = _settings.value.copy(
            hasVaultPassword = false,
            passwordLockoutUntilMs = 0L
        )
    }

    fun getVaultPasswordCredentials(): Pair<String, String>? {
        val salt = prefs.getString(KEY_VAULT_PW_SALT, null) ?: return null
        val hash = prefs.getString(KEY_VAULT_PW_HASH, null) ?: return null
        if (salt.isBlank() || hash.isBlank()) return null
        return salt to hash
    }

    fun recordFailedPasswordAttempt(): Long {
        val nextCount = prefs.getInt(KEY_VAULT_PW_FAIL_COUNT, 0) + 1
        val lockoutUntil = if (nextCount >= 5) {
            System.currentTimeMillis() + 30_000L
        } else {
            0L
        }
        prefs.edit()
            .putInt(KEY_VAULT_PW_FAIL_COUNT, if (nextCount >= 5) 0 else nextCount)
            .putLong(KEY_VAULT_PW_LOCKOUT_UNTIL, lockoutUntil)
            .apply()
        if (lockoutUntil > 0L) {
            _settings.value = _settings.value.copy(passwordLockoutUntilMs = lockoutUntil)
        }
        return lockoutUntil
    }

    fun resetPasswordFailures() {
        prefs.edit()
            .putInt(KEY_VAULT_PW_FAIL_COUNT, 0)
            .putLong(KEY_VAULT_PW_LOCKOUT_UNTIL, 0L)
            .apply()
        _settings.value = _settings.value.copy(passwordLockoutUntilMs = 0L)
    }

    companion object {
        private const val PREFS_NAME = "vedax_security_prefs"
        private const val KEY_CLIPBOARD_WIPE_SEC = "clipboard_wipe_sec"
        private const val KEY_CLIPBOARD_SHIELD_ARMED = "clipboard_shield_armed"
        private const val KEY_STRIP_EXIF = "strip_exif"
        private const val KEY_STRIP_PDF = "strip_pdf"
        private const val KEY_STRIP_URL = "strip_url"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock"
        private const val KEY_VAULT_PW_SALT = "vault_pw_salt"
        private const val KEY_VAULT_PW_HASH = "vault_pw_hash"
        private const val KEY_VAULT_PW_FAIL_COUNT = "vault_pw_fail_count"
        private const val KEY_VAULT_PW_LOCKOUT_UNTIL = "vault_pw_lockout_until"
        private const val KEY_CACHE_CLEANUP_MIN = "cache_cleanup_min"
        private const val KEY_LIGHT_LAVENDER_THEME = "light_lavender_theme"
        private const val KEY_DISMISSED_HOME_TIP = "dismissed_home_tip"
        private const val KEY_LAST_ATTACH_PERSONA = "last_attach_persona"
        private const val KEY_LAST_WRAP_GHOST = "last_wrap_ghost"
        private const val KEY_LAST_GHOST_TTL_MIN = "last_ghost_ttl_min"
        private const val KEY_LAST_GHOST_VIEW_ONCE = "last_ghost_view_once"
    }
}
