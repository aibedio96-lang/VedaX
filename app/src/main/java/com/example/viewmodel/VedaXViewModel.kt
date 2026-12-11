package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.crypto.KeystoreCryptoManager
import com.example.data.GhostPayloadType
import com.example.data.GhostTokenEntity
import com.example.data.LedgerVerificationResult
import com.example.data.PersonaFieldType
import com.example.data.PersonaProfile
import com.example.data.SecurityPreferences
import com.example.data.SecuritySettingsState
import com.example.data.ShareAuditEntity
import com.example.data.ShareChannel
import com.example.data.VedaXDatabase
import com.example.data.VedaXRepository
import com.example.engine.MetadataFinding
import com.example.engine.NearbyP2pManager
import com.example.engine.OcrRedactionBox
import com.example.engine.OcrRedactionEngine
import com.example.engine.P2pTransferState
import com.example.engine.QrCodeEngine
import com.example.engine.RedactionStyle
import com.example.engine.SanitizerEngine
import com.example.engine.UrlSanitizationResult
import com.example.services.ClipboardShieldController
import com.example.services.ClipboardShieldStatus
import com.example.services.NfcPayloadBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GhostTtlOption(val label: String, val millis: Long) {
    MIN_15("15 Min", 15 * 60_000L),
    HOUR_1("1 Hour", 60 * 60_000L),
    HOUR_24("24 Hours", 24 * 60 * 60_000L)
}

enum class QrPayloadMode(val label: String) {
    VCARD("Universal vCard"),
    CRYPTO_TOKEN("Signed DID Token")
}

sealed class SanitizationSession {
    data object Idle : SanitizationSession()
    data class Processing(val statusMessage: String) : SanitizationSession()
    data class ImageReady(
        val sourceUri: Uri,
        val bitmap: Bitmap,
        val exifFindings: List<MetadataFinding>,
        val ocrBoxes: List<OcrRedactionBox>,
        val stripMetadata: Boolean = true,
        val attachPersona: Boolean = false,
        val wrapAsGhost: Boolean = false,
        val ghostTtl: GhostTtlOption = GhostTtlOption.HOUR_1,
        val ghostViewOnce: Boolean = true
    ) : SanitizationSession()

    data class PdfReady(
        val sourceUri: Uri,
        val displayName: String,
        val metadataFindings: List<MetadataFinding>,
        val stripMetadata: Boolean = true,
        val attachPersona: Boolean = false,
        val wrapAsGhost: Boolean = false,
        val ghostTtl: GhostTtlOption = GhostTtlOption.HOUR_1,
        val ghostViewOnce: Boolean = true
    ) : SanitizationSession()

    data class UrlReady(
        val result: UrlSanitizationResult,
        val attachPersona: Boolean = false,
        val wrapAsGhost: Boolean = false,
        val ghostTtl: GhostTtlOption = GhostTtlOption.MIN_15,
        val ghostViewOnce: Boolean = true
    ) : SanitizationSession()

    data class Error(val message: String) : SanitizationSession()
}

sealed class GhostViewerPayload {
    data class TextView(val token: GhostTokenEntity, val content: String) : GhostViewerPayload()
    data class ImageView(val token: GhostTokenEntity, val bitmap: Bitmap) : GhostViewerPayload()
    data class BinarySavedView(val token: GhostTokenEntity, val byteCount: Int) : GhostViewerPayload()
}

class VedaXViewModel(application: Application) : AndroidViewModel(application) {

    private val crypto = KeystoreCryptoManager()
    private val securityPrefs = SecurityPreferences(application)
    private val db = VedaXDatabase.getInstance(application)
    private val repository = VedaXRepository(db.vedaXDao(), crypto, securityPrefs)
    private val sanitizerEngine = SanitizerEngine(application)
    private val ocrEngine = OcrRedactionEngine()
    val nearbyP2p = NearbyP2pManager(application)

    val personas: StateFlow<List<PersonaProfile>> = repository.personas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePersona: StateFlow<PersonaProfile?> = repository.activePersona
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val auditLogs: StateFlow<List<ShareAuditEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ghostTokens: StateFlow<List<GhostTokenEntity>> = repository.ghostTokens
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<SecuritySettingsState> = repository.settings

    val clipboardStatus: StateFlow<ClipboardShieldStatus> = ClipboardShieldController.status
    val nfcBroadcasting: StateFlow<Boolean> = NfcPayloadBridge.isBroadcasting
    val nfcLastTap: StateFlow<Long?> = NfcPayloadBridge.lastTapTimestamp
    val p2pState: StateFlow<P2pTransferState> = nearbyP2p.state

    private val _isUnlocked = MutableStateFlow(
        !(securityPrefs.settings.value.biometricLockEnabled || securityPrefs.settings.value.hasVaultPassword)
    )
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _passwordError = MutableStateFlow<String?>(null)
    val passwordError: StateFlow<String?> = _passwordError.asStateFlow()

    private val _sanitizationSession = MutableStateFlow<SanitizationSession>(SanitizationSession.Idle)
    val sanitizationSession: StateFlow<SanitizationSession> = _sanitizationSession.asStateFlow()

    private val _qrBitmap = MutableStateFlow<Bitmap?>(null)
    val qrBitmap: StateFlow<Bitmap?> = _qrBitmap.asStateFlow()

    private val _qrMode = MutableStateFlow(QrPayloadMode.VCARD)
    val qrMode: StateFlow<QrPayloadMode> = _qrMode.asStateFlow()

    private val _qrPayloadPreview = MutableStateFlow("")
    val qrPayloadPreview: StateFlow<String> = _qrPayloadPreview.asStateFlow()

    private val _ledgerVerification = MutableStateFlow<LedgerVerificationResult?>(null)
    val ledgerVerification: StateFlow<LedgerVerificationResult?> = _ledgerVerification.asStateFlow()

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _activeGhostViewer = MutableStateFlow<GhostViewerPayload?>(null)
    val activeGhostViewer: StateFlow<GhostViewerPayload?> = _activeGhostViewer.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _showQrModal = MutableStateFlow(false)
    val showQrModal: StateFlow<Boolean> = _showQrModal.asStateFlow()

    private val _showNfcModal = MutableStateFlow(false)
    val showNfcModal: StateFlow<Boolean> = _showNfcModal.asStateFlow()

    val didFingerprint: String = repository.getDidFingerprint()

    init {
        viewModelScope.launch {
            repository.ensureStarterPersonas()
            refreshLedgerVerification()
            refreshCacheUsage()
            val cleanupMin = settings.value.cacheCleanupIntervalMinutes
            if (cleanupMin > 0) {
                sanitizerEngine.purgeAllTempCaches(cleanupMin)
                refreshCacheUsage()
            }
        }

        // Sync active persona into NFC HCE bridge & live QR code automatically
        viewModelScope.launch {
            activePersona.collectLatest { profile ->
                if (profile != null) {
                    syncActiveHandshakePayloads(profile, _qrMode.value)
                }
            }
        }

        // Ingest incoming Nearby P2P Ghost payloads automatically
        viewModelScope.launch {
            nearbyP2p.receivedWirePayload.collectLatest { wire ->
                if (wire != null) {
                    val token = repository.ingestReceivedGhostEnvelope(wire)
                    nearbyP2p.clearReceivedPayload()
                    if (token != null) {
                        showBanner("Received Ghost Payload ${token.tokenId} (${if (token.isViewOnce) "View-Once" else "Timed"})")
                    } else {
                        showBanner("Rejected expired or tampered P2P payload")
                    }
                }
            }
        }

        // Periodic TTL ticker for local ghost expiry cleanup
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                val now = System.currentTimeMillis()
                ghostTokens.value.filter { !it.isRevoked && now > it.expiresAt }.forEach { expired ->
                    repository.revokeGhostShare(expired.tokenId)
                }
            }
        }
    }

    @Volatile
    private var suppressNextAutoLock = false

    fun suppressAutoLockOnce() {
        suppressNextAutoLock = true
    }

    fun unlockVault() {
        _passwordError.value = null
        securityPrefs.resetPasswordFailures()
        _isUnlocked.value = true
    }

    fun clearPasswordError() {
        _passwordError.value = null
    }

    fun unlockWithPassword(candidate: String): Boolean {
        val now = System.currentTimeMillis()
        val lockoutUntil = settings.value.passwordLockoutUntilMs
        if (now < lockoutUntil) {
            val secs = ((lockoutUntil - now) / 1000L).coerceAtLeast(1L)
            _passwordError.value = "Too many attempts. Try again in ${secs}s."
            return false
        }
        val creds = securityPrefs.getVaultPasswordCredentials()
        if (creds == null) {
            _passwordError.value = "No vault password configured yet."
            return false
        }
        val (salt, hash) = creds
        return if (crypto.verifyPassword(candidate, salt, hash)) {
            unlockVault()
            true
        } else {
            val nextLockout = securityPrefs.recordFailedPasswordAttempt()
            _passwordError.value = if (nextLockout > now) {
                "Too many wrong attempts. Locked for 30s."
            } else {
                "Incorrect vault password. Try again."
            }
            false
        }
    }

    fun setOrUpdateVaultPassword(currentPassword: String?, newPassword: String): String? {
        if (newPassword.length < 4) {
            return "Password must be at least 4 characters."
        }
        if (settings.value.hasVaultPassword) {
            val creds = securityPrefs.getVaultPasswordCredentials()
            val validCurrent = creds != null &&
                !currentPassword.isNullOrEmpty() &&
                crypto.verifyPassword(currentPassword, creds.first, creds.second)
            if (!validCurrent) {
                return "Current password is incorrect."
            }
        }
        val (salt, hash) = crypto.hashPasswordWithSalt(newPassword)
        securityPrefs.saveVaultPasswordHash(salt, hash)
        _passwordError.value = null
        showBanner("Vault password saved securely")
        return null
    }

    fun removeVaultPassword(currentPassword: String): String? {
        val creds = securityPrefs.getVaultPasswordCredentials() ?: return null
        if (!crypto.verifyPassword(currentPassword, creds.first, creds.second)) {
            return "Current password is incorrect."
        }
        securityPrefs.clearVaultPasswordHash()
        _passwordError.value = null
        showBanner("Vault password removed")
        return null
    }

    fun lockVaultIfEnabled() {
        if (suppressNextAutoLock) {
            suppressNextAutoLock = false
            return
        }
        if (settings.value.biometricLockEnabled || settings.value.hasVaultPassword) {
            _isUnlocked.value = false
            _showNfcModal.value = false
            _showQrModal.value = false
            _activeGhostViewer.value = null
            NfcPayloadBridge.setBroadcasting(false)
            nearbyP2p.stopAll()
        }
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun setQrModalVisible(visible: Boolean) {
        _showQrModal.value = visible
        if (visible) {
            activePersona.value?.let { profile ->
                viewModelScope.launch {
                    val exposedCount = profile.fields.count { it.isExposed && it.value.isNotBlank() }
                    repository.recordAuditEvent(
                        personaId = profile.id,
                        personaName = profile.name,
                        channel = ShareChannel.QR_HANDSHAKE,
                        exposedSummary = "Dynamic QR displayed ($exposedCount fields)"
                    )
                    refreshLedgerVerification()
                }
            }
        }
    }

    fun setNfcModalVisible(visible: Boolean) {
        _showNfcModal.value = visible
        if (visible) {
            activePersona.value?.let { profile ->
                val (_, envelope) = repository.buildPersonaQrAndNfcPayload(profile)
                NfcPayloadBridge.updateActivePayload(profile.name, repository.serializeSignedEnvelope(envelope))
                NfcPayloadBridge.setBroadcasting(true)
                viewModelScope.launch {
                    val exposedCount = profile.fields.count { it.isExposed && it.value.isNotBlank() }
                    repository.recordAuditEvent(
                        personaId = profile.id,
                        personaName = profile.name,
                        channel = ShareChannel.NFC_HCE,
                        exposedSummary = "HCE NFC armed ($exposedCount fields)"
                    )
                    refreshLedgerVerification()
                }
            } ?: NfcPayloadBridge.setBroadcasting(false)
        } else {
            NfcPayloadBridge.setBroadcasting(false)
        }
    }

    fun setQrMode(mode: QrPayloadMode) {
        _qrMode.value = mode
        activePersona.value?.let { syncActiveHandshakePayloads(it, mode) }
    }

    private fun syncActiveHandshakePayloads(profile: PersonaProfile, mode: QrPayloadMode) {
        val (vCard, envelope) = repository.buildPersonaQrAndNfcPayload(profile)
        val signedJson = repository.serializeSignedEnvelope(envelope)
        if (_showNfcModal.value && _isUnlocked.value) {
            NfcPayloadBridge.updateActivePayload(profile.name, signedJson)
        }

        val qrContent = when (mode) {
            QrPayloadMode.VCARD -> vCard
            QrPayloadMode.CRYPTO_TOKEN -> signedJson
        }
        _qrPayloadPreview.value = qrContent
        viewModelScope.launch(Dispatchers.Default) {
            val bmp = QrCodeEngine.generateVedaXQrBitmap(qrContent)
            _qrBitmap.value = bmp
        }
    }

    // --- Module A: Share Interceptor ---

    fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return

        val mime = intent.type.orEmpty()
        val extraText = intent.getStringExtra(Intent.EXTRA_TEXT)
        val singleUri = @Suppress("DEPRECATION") intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        val multiUris = @Suppress("DEPRECATION") intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)

        when {
            !extraText.isNullOrBlank() && singleUri == null && multiUris.isNullOrEmpty() -> {
                interceptTextOrUrl(extraText)
            }
            singleUri != null -> {
                interceptFileUri(singleUri, mime)
            }
            !multiUris.isNullOrEmpty() -> {
                interceptFileUri(multiUris.first(), mime)
            }
        }
    }

    private fun rememberedTtlOption(): GhostTtlOption {
        val mins = settings.value.lastGhostTtlMinutes
        return when (mins) {
            15 -> GhostTtlOption.MIN_15
            1440 -> GhostTtlOption.HOUR_24
            else -> GhostTtlOption.HOUR_1
        }
    }

    fun interceptTextOrUrl(input: String) {
        val clean = sanitizerEngine.extractAndCleanUrls(input)
        val prefs = settings.value
        _sanitizationSession.value = SanitizationSession.UrlReady(
            result = clean,
            attachPersona = prefs.lastAttachPersona,
            wrapAsGhost = prefs.lastWrapAsGhost,
            ghostTtl = rememberedTtlOption(),
            ghostViewOnce = prefs.lastGhostViewOnce
        )
    }

    fun interceptFileUri(uri: Uri, explicitMime: String = "") {
        val app = getApplication<Application>()
        if (!SanitizerEngine.isAllowedExternalUri(app, uri)) {
            _sanitizationSession.value = SanitizationSession.Error("Blocked unsafe or internal file URI.")
            return
        }
        val resolver = app.contentResolver
        val detectedMime = explicitMime.ifBlank { resolver.getType(uri).orEmpty() }
        val isPdf = detectedMime.contains("pdf", ignoreCase = true) ||
            uri.toString().endsWith(".pdf", ignoreCase = true)
        val prefs = settings.value

        viewModelScope.launch {
            if (isPdf) {
                _sanitizationSession.value = SanitizationSession.Processing("Cleaning hidden PDF details...")
                val findings = sanitizerEngine.inspectPdfMetadata(uri)
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Document.pdf"
                _sanitizationSession.value = SanitizationSession.PdfReady(
                    sourceUri = uri,
                    displayName = name,
                    metadataFindings = findings,
                    stripMetadata = prefs.stripPdfMetadataByDefault,
                    attachPersona = prefs.lastAttachPersona,
                    wrapAsGhost = prefs.lastWrapAsGhost,
                    ghostTtl = rememberedTtlOption(),
                    ghostViewOnce = prefs.lastGhostViewOnce
                )
            } else {
                _sanitizationSession.value = SanitizationSession.Processing("Removing location tags & scanning text...")
                val findings = sanitizerEngine.inspectImageExif(uri)
                val bitmap = sanitizerEngine.loadOrientedBitmap(uri)
                if (bitmap == null) {
                    _sanitizationSession.value = SanitizationSession.Error("Could not open this image safely.")
                    return@launch
                }
                val ocrBoxes = ocrEngine.detectSensitiveRegions(bitmap)
                _sanitizationSession.value = SanitizationSession.ImageReady(
                    sourceUri = uri,
                    bitmap = bitmap,
                    exifFindings = findings,
                    ocrBoxes = ocrBoxes,
                    stripMetadata = prefs.stripExifByDefault,
                    attachPersona = prefs.lastAttachPersona,
                    wrapAsGhost = prefs.lastWrapAsGhost,
                    ghostTtl = rememberedTtlOption(),
                    ghostViewOnce = prefs.lastGhostViewOnce
                )
            }
        }
    }

    fun toggleOcrBox(boxId: String) {
        val current = _sanitizationSession.value as? SanitizationSession.ImageReady ?: return
        val updated = current.ocrBoxes.map { box ->
            if (box.id == boxId) box.copy(isRedacted = !box.isRedacted) else box
        }
        _sanitizationSession.value = current.copy(ocrBoxes = updated)
    }

    fun cycleOcrBoxStyle(boxId: String) {
        val current = _sanitizationSession.value as? SanitizationSession.ImageReady ?: return
        val updated = current.ocrBoxes.map { box ->
            if (box.id == boxId) {
                val nextStyle = if (box.style == RedactionStyle.BLACKOUT) {
                    RedactionStyle.PIXEL_BLUR
                } else {
                    RedactionStyle.BLACKOUT
                }
                box.copy(style = nextStyle, isRedacted = true)
            } else {
                box
            }
        }
        _sanitizationSession.value = current.copy(ocrBoxes = updated)
    }

    fun setAllOcrBoxesRedacted(redacted: Boolean) {
        val current = _sanitizationSession.value as? SanitizationSession.ImageReady ?: return
        _sanitizationSession.value = current.copy(
            ocrBoxes = current.ocrBoxes.map { it.copy(isRedacted = redacted) }
        )
    }

    fun updateSessionOptions(
        stripMetadata: Boolean? = null,
        attachPersona: Boolean? = null,
        wrapAsGhost: Boolean? = null,
        ghostTtl: GhostTtlOption? = null,
        ghostViewOnce: Boolean? = null
    ) {
        if (attachPersona != null || wrapAsGhost != null || ghostTtl != null || ghostViewOnce != null) {
            repository.updateSettings { current ->
                current.copy(
                    lastAttachPersona = attachPersona ?: current.lastAttachPersona,
                    lastWrapAsGhost = wrapAsGhost ?: current.lastWrapAsGhost,
                    lastGhostTtlMinutes = when (ghostTtl) {
                        GhostTtlOption.MIN_15 -> 15
                        GhostTtlOption.HOUR_1 -> 60
                        GhostTtlOption.HOUR_24 -> 1440
                        null -> current.lastGhostTtlMinutes
                    },
                    lastGhostViewOnce = ghostViewOnce ?: current.lastGhostViewOnce
                )
            }
        }

        when (val s = _sanitizationSession.value) {
            is SanitizationSession.ImageReady -> {
                _sanitizationSession.value = s.copy(
                    stripMetadata = stripMetadata ?: s.stripMetadata,
                    attachPersona = attachPersona ?: s.attachPersona,
                    wrapAsGhost = wrapAsGhost ?: s.wrapAsGhost,
                    ghostTtl = ghostTtl ?: s.ghostTtl,
                    ghostViewOnce = ghostViewOnce ?: s.ghostViewOnce
                )
            }
            is SanitizationSession.PdfReady -> {
                _sanitizationSession.value = s.copy(
                    stripMetadata = stripMetadata ?: s.stripMetadata,
                    attachPersona = attachPersona ?: s.attachPersona,
                    wrapAsGhost = wrapAsGhost ?: s.wrapAsGhost,
                    ghostTtl = ghostTtl ?: s.ghostTtl,
                    ghostViewOnce = ghostViewOnce ?: s.ghostViewOnce
                )
            }
            is SanitizationSession.UrlReady -> {
                _sanitizationSession.value = s.copy(
                    attachPersona = attachPersona ?: s.attachPersona,
                    wrapAsGhost = wrapAsGhost ?: s.wrapAsGhost,
                    ghostTtl = ghostTtl ?: s.ghostTtl,
                    ghostViewOnce = ghostViewOnce ?: s.ghostViewOnce
                )
            }
            else -> Unit
        }
    }

    fun dismissHomeTip() {
        repository.updateSettings { it.copy(dismissedHomeTip = true) }
    }

    fun dismissSanitizationSession() {
        _sanitizationSession.value = SanitizationSession.Idle
    }

    fun executeCleanAndForward(
        sendViaP2p: Boolean = false,
        onLaunchSystemChooser: (Intent) -> Unit
    ) {
        val session = _sanitizationSession.value
        val persona = activePersona.value
        val ctx = getApplication<Application>()

        viewModelScope.launch {
            when (session) {
                is SanitizationSession.ImageReady -> {
                    _sanitizationSession.value = SanitizationSession.Processing("Baking redactions & scrubbing EXIF...")
                    val redactedBitmap = withContext(Dispatchers.Default) {
                        ocrEngine.bakeRedactions(session.bitmap, session.ocrBoxes)
                    }
                    val output = sanitizerEngine.sanitizeAndWriteImage(
                        cleanBitmap = redactedBitmap,
                        findings = session.exifFindings,
                        stripExif = session.stripMetadata
                    )
                    if (redactedBitmap !== session.bitmap) redactedBitmap.recycle()

                    val attachedNote = if (session.attachPersona && persona != null) {
                        repository.buildPersonaQrAndNfcPayload(persona).first
                    } else null

                    val redactedCount = session.ocrBoxes.count { it.isRedacted }
                    repository.recordAuditEvent(
                        personaId = if (session.attachPersona) (persona?.id ?: 0L) else 0L,
                        personaName = if (session.attachPersona && persona != null) persona.name else "Sanitizer",
                        channel = if (sendViaP2p || session.wrapAsGhost) ShareChannel.NEARBY_P2P else ShareChannel.SHARE_SHEET,
                        exposedSummary = "Image: ${session.exifFindings.size} EXIF stripped, $redactedCount PII redacted",
                        payloadBytes = output.cleanBytes
                    )
                    refreshLedgerVerification()
                    refreshCacheUsage()

                    if (session.wrapAsGhost || sendViaP2p) {
                        val token = repository.createGhostShare(
                            payloadType = GhostPayloadType.IMAGE,
                            title = "Sanitized Image ($redactedCount redacted)",
                            plainBytes = output.cleanBytes,
                            ttlMillis = session.ghostTtl.millis,
                            isViewOnce = session.ghostViewOnce,
                            localCachePath = output.file.absolutePath
                        )
                        if (sendViaP2p) {
                            val wire = repository.buildGhostWireEnvelope(token, output.cleanBytes)
                            nearbyP2p.startOfflineBroadcast("VedaX-${token.tokenId}", token.title, wire.toByteArray(Charsets.UTF_8))
                            showBanner("Broadcasting Ghost Image ${token.tokenId} via Nearby P2P")
                        } else {
                            showBanner("Created Ghost Container ${token.tokenId} (${session.ghostTtl.label})")
                        }
                        _sanitizationSession.value = SanitizationSession.Idle
                    } else {
                        val contentUri = FileProvider.getUriForFile(
                            ctx,
                            "${ctx.packageName}.fileprovider",
                            output.file
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = output.mimeType
                            putExtra(Intent.EXTRA_STREAM, contentUri)
                            attachedNote?.let { putExtra(Intent.EXTRA_TEXT, it) }
                            clipData = ClipData.newRawUri("Sanitized Image", contentUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        _sanitizationSession.value = SanitizationSession.Idle
                        onLaunchSystemChooser(Intent.createChooser(shareIntent, "Forward Clean Image"))
                    }
                }

                is SanitizationSession.PdfReady -> {
                    _sanitizationSession.value = SanitizationSession.Processing("Flattening PDF & stripping metadata...")
                    val output = sanitizerEngine.sanitizePdf(session.sourceUri, session.metadataFindings)
                    if (output == null) {
                        _sanitizationSession.value = SanitizationSession.Error("Unable to sanitize this PDF.")
                        return@launch
                    }
                    repository.recordAuditEvent(
                        personaId = if (session.attachPersona) (persona?.id ?: 0L) else 0L,
                        personaName = if (session.attachPersona && persona != null) persona.name else "Sanitizer",
                        channel = if (sendViaP2p || session.wrapAsGhost) ShareChannel.NEARBY_P2P else ShareChannel.SHARE_SHEET,
                        exposedSummary = "PDF: ${session.metadataFindings.size} metadata tags purged",
                        payloadBytes = output.cleanBytes
                    )
                    refreshLedgerVerification()
                    refreshCacheUsage()

                    if (session.wrapAsGhost || sendViaP2p) {
                        val token = repository.createGhostShare(
                            payloadType = GhostPayloadType.PDF,
                            title = session.displayName,
                            plainBytes = output.cleanBytes,
                            ttlMillis = session.ghostTtl.millis,
                            isViewOnce = session.ghostViewOnce,
                            localCachePath = output.file.absolutePath
                        )
                        if (sendViaP2p) {
                            val wire = repository.buildGhostWireEnvelope(token, output.cleanBytes)
                            nearbyP2p.startOfflineBroadcast("VedaX-${token.tokenId}", token.title, wire.toByteArray(Charsets.UTF_8))
                            showBanner("Broadcasting Ghost PDF ${token.tokenId} via Nearby P2P")
                        } else {
                            showBanner("Created Ghost Container ${token.tokenId}")
                        }
                        _sanitizationSession.value = SanitizationSession.Idle
                    } else {
                        val contentUri = FileProvider.getUriForFile(
                            ctx,
                            "${ctx.packageName}.fileprovider",
                            output.file
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = output.mimeType
                            putExtra(Intent.EXTRA_STREAM, contentUri)
                            clipData = ClipData.newRawUri("Sanitized PDF", contentUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        _sanitizationSession.value = SanitizationSession.Idle
                        onLaunchSystemChooser(Intent.createChooser(shareIntent, "Forward Clean PDF"))
                    }
                }

                is SanitizationSession.UrlReady -> {
                    val cleanText = buildString {
                        append(session.result.cleanUrl)
                        if (session.attachPersona && persona != null) {
                            append("\n\n")
                            append(repository.buildPersonaQrAndNfcPayload(persona).first)
                        }
                    }
                    repository.recordAuditEvent(
                        personaId = if (session.attachPersona) (persona?.id ?: 0L) else 0L,
                        personaName = if (session.attachPersona && persona != null) persona.name else "URL Cleaner",
                        channel = if (sendViaP2p || session.wrapAsGhost) ShareChannel.NEARBY_P2P else ShareChannel.SHARE_SHEET,
                        exposedSummary = "URL: ${session.result.removedParams.size} trackers stripped"
                    )
                    refreshLedgerVerification()

                    if (session.wrapAsGhost || sendViaP2p) {
                        val plainBytes = cleanText.toByteArray(Charsets.UTF_8)
                        val token = repository.createGhostShare(
                            payloadType = GhostPayloadType.TEXT,
                            title = "Clean Link (${session.result.removedParams.size} trackers removed)",
                            plainBytes = plainBytes,
                            ttlMillis = session.ghostTtl.millis,
                            isViewOnce = session.ghostViewOnce
                        )
                        if (sendViaP2p) {
                            val wire = repository.buildGhostWireEnvelope(token, plainBytes)
                            nearbyP2p.startOfflineBroadcast("VedaX-${token.tokenId}", token.title, wire.toByteArray(Charsets.UTF_8))
                            showBanner("Broadcasting Ghost Link ${token.tokenId} via Nearby P2P")
                        } else {
                            showBanner("Created Ghost Link ${token.tokenId}")
                        }
                        _sanitizationSession.value = SanitizationSession.Idle
                    } else {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, cleanText)
                        }
                        _sanitizationSession.value = SanitizationSession.Idle
                        onLaunchSystemChooser(Intent.createChooser(shareIntent, "Forward Clean URL"))
                    }
                }

                else -> Unit
            }
        }
    }

    // --- Module B: Personas & Identity Firewall ---

    fun activatePersona(personaId: Long) {
        viewModelScope.launch {
            repository.activatePersona(personaId)
        }
    }

    fun toggleFieldExposure(fieldId: Long, exposed: Boolean) {
        viewModelScope.launch {
            repository.toggleFieldExposure(fieldId, exposed)
        }
    }

    fun createPersona(
        name: String,
        roleLabel: String,
        fields: List<Triple<PersonaFieldType, String, String>>
    ) {
        viewModelScope.launch {
            val newId = repository.createPersona(name, roleLabel, fields)
            repository.activatePersona(newId)
            showBanner("Created isolated persona \"$name\"")
        }
    }

    fun upsertField(
        personaId: Long,
        fieldId: Long?,
        type: PersonaFieldType,
        label: String,
        value: String
    ) {
        viewModelScope.launch {
            repository.upsertPersonaField(personaId, fieldId, type, label, value, true)
        }
    }

    fun deleteField(fieldId: Long) {
        viewModelScope.launch { repository.deletePersonaField(fieldId) }
    }

    fun deletePersona(personaId: Long) {
        viewModelScope.launch { repository.deletePersona(personaId) }
    }

    fun copyFieldWithShield(label: String, secret: String) {
        ClipboardShieldController.copySensitiveWithShield(
            context = getApplication(),
            label = label,
            secret = secret,
            wipeDurationSeconds = settings.value.clipboardWipeSeconds
        )
        showBanner("Copied $label — Shield wiping in ${settings.value.clipboardWipeSeconds}s")
    }

    // --- Module C: Ghost Payloads & Offline P2P ---

    fun createQuickGhostNote(title: String, secretNote: String, ttl: GhostTtlOption, viewOnce: Boolean, broadcastP2p: Boolean) {
        if (secretNote.isBlank()) return
        viewModelScope.launch {
            val bytes = secretNote.toByteArray(Charsets.UTF_8)
            val token = repository.createGhostShare(
                payloadType = GhostPayloadType.TEXT,
                title = title.ifBlank { "Ephemeral Note" },
                plainBytes = bytes,
                ttlMillis = ttl.millis,
                isViewOnce = viewOnce
            )
            refreshLedgerVerification()
            if (broadcastP2p) {
                val wire = repository.buildGhostWireEnvelope(token, bytes)
                nearbyP2p.startOfflineBroadcast("VedaX-${token.tokenId}", token.title, wire.toByteArray(Charsets.UTF_8))
                showBanner("Broadcasting ${token.tokenId} via Nearby P2P")
            } else {
                showBanner("Sealed Ghost Token ${token.tokenId}")
            }
        }
    }

    fun broadcastActivePersonaP2p(ttl: GhostTtlOption, viewOnce: Boolean) {
        val profile = activePersona.value ?: return
        viewModelScope.launch {
            val (vCard, _) = repository.buildPersonaQrAndNfcPayload(profile)
            val bytes = vCard.toByteArray(Charsets.UTF_8)
            val token = repository.createGhostShare(
                payloadType = GhostPayloadType.PERSONA,
                title = "${profile.name} Identity Drop",
                plainBytes = bytes,
                ttlMillis = ttl.millis,
                isViewOnce = viewOnce
            )
            val wire = repository.buildGhostWireEnvelope(token, bytes)
            nearbyP2p.startOfflineBroadcast("VedaX-${profile.name}", token.title, wire.toByteArray(Charsets.UTF_8))
            refreshLedgerVerification()
            showBanner("Broadcasting ${profile.name} via Nearby P2P")
        }
    }

    fun startNearbyReceive() {
        nearbyP2p.startOfflineReceive("VedaX Vault")
    }

    fun stopNearbyP2p() {
        nearbyP2p.stopAll()
    }

    fun openGhostPayloadViewer(token: GhostTokenEntity) {
        viewModelScope.launch {
            val bytes = repository.openGhostPayload(token.tokenId)
            if (bytes == null) {
                showBanner("Payload expired, revoked, or key destroyed")
                return@launch
            }
            val type = runCatching { GhostPayloadType.valueOf(token.payloadType) }.getOrDefault(GhostPayloadType.TEXT)
            _activeGhostViewer.value = when (type) {
                GhostPayloadType.IMAGE -> {
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) {
                        GhostViewerPayload.ImageView(token, bmp)
                    } else {
                        GhostViewerPayload.BinarySavedView(token, bytes.size)
                    }
                }
                GhostPayloadType.TEXT, GhostPayloadType.PERSONA -> {
                    GhostViewerPayload.TextView(token, String(bytes, Charsets.UTF_8))
                }
                GhostPayloadType.PDF -> {
                    GhostViewerPayload.BinarySavedView(token, bytes.size)
                }
            }
        }
    }

    fun closeGhostPayloadViewer() {
        val current = _activeGhostViewer.value
        _activeGhostViewer.value = null
        if (current != null) {
            val token = when (current) {
                is GhostViewerPayload.TextView -> current.token
                is GhostViewerPayload.ImageView -> {
                    current.bitmap.recycle()
                    current.token
                }
                is GhostViewerPayload.BinarySavedView -> current.token
            }
            if (token.isViewOnce) {
                viewModelScope.launch {
                    repository.revokeGhostShare(token.tokenId)
                    refreshLedgerVerification()
                    showBanner("View-Once cache wiped & key destroyed for ${token.tokenId}")
                }
            }
        }
    }

    fun revokeGhostToken(tokenId: String) {
        viewModelScope.launch {
            repository.revokeGhostShare(tokenId)
            refreshLedgerVerification()
            showBanner("Kill-Switch executed: Keystore key destroyed for $tokenId")
        }
    }

    fun deleteGhostRecord(tokenId: String) {
        viewModelScope.launch { repository.deleteGhostTokenRecord(tokenId) }
    }

    // --- Module D: Clipboard Shield & Settings ---

    fun toggleClipboardShield(armed: Boolean) {
        repository.updateSettings { it.copy(clipboardShieldArmed = armed) }
        ClipboardShieldController.setArmed(armed)
        if (armed) {
            inspectClipboardNow()
        }
    }

    fun inspectClipboardNow() {
        ClipboardShieldController.inspectCurrentClipboard(
            context = getApplication(),
            wipeDurationSeconds = settings.value.clipboardWipeSeconds
        )
    }

    fun testClipboardShieldWithSecret(sampleSecret: String) {
        ClipboardShieldController.copySensitiveWithShield(
            context = getApplication(),
            label = "Protected Secret",
            secret = sampleSecret,
            wipeDurationSeconds = settings.value.clipboardWipeSeconds
        )
    }

    fun wipeClipboardNow() {
        ClipboardShieldController.wipeClipboardNow(getApplication())
        viewModelScope.launch {
            repository.recordAuditEvent(
                personaId = 0,
                personaName = "Clipboard Shield",
                channel = ShareChannel.CLIPBOARD_WIPE,
                exposedSummary = "System clipboard overwritten with empty clip"
            )
            refreshLedgerVerification()
        }
        showBanner("Clipboard wiped cleanly")
    }

    fun updateSettings(transform: (SecuritySettingsState) -> SecuritySettingsState) {
        repository.updateSettings(transform)
    }

    fun toggleThemeMode() {
        repository.updateSettings { it.copy(useLightLavenderTheme = !it.useLightLavenderTheme) }
    }

    fun purgeAllCachesNow() {
        val count = sanitizerEngine.purgeAllTempCaches(0)
        refreshCacheUsage()
        showBanner("Purged $count temporary file(s)")
    }

    fun refreshCacheUsage() {
        _cacheBytes.value = sanitizerEngine.getCacheBytesUsed()
    }

    fun refreshLedgerVerification() {
        viewModelScope.launch {
            _ledgerVerification.value = repository.verifyLedgerIntegrity()
        }
    }

    override fun onCleared() {
        nearbyP2p.stopAll()
        super.onCleared()
    }
}
