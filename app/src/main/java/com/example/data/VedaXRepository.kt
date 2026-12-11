package com.example.data

import android.util.Base64
import com.example.crypto.KeystoreCryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

data class DecryptedPersonaField(
    val id: Long,
    val personaId: Long,
    val fieldType: PersonaFieldType,
    val label: String,
    val value: String,
    val isExposed: Boolean
)

data class PersonaProfile(
    val id: Long,
    val name: String,
    val roleLabel: String,
    val accentIndex: Int,
    val isActive: Boolean,
    val fields: List<DecryptedPersonaField>
)

data class LedgerVerificationResult(
    val totalEntries: Int,
    val isChainIntact: Boolean,
    val verifiedSignatures: Int,
    val didFingerprint: String
)

@Serializable
data class SignedPersonaHandshakeEnvelope(
    val protocol: String = "VEDAX-1",
    val did: String,
    val personaName: String,
    val roleLabel: String,
    val fields: Map<String, String>,
    val issuedAt: Long,
    val sha256Digest: String,
    val ecdsaSignature: String
)

@Serializable
data class GhostPayloadWireEnvelope(
    val tokenId: String,
    val payloadType: String,
    val title: String,
    val contentBase64: String,
    val isViewOnce: Boolean,
    val expiresAt: Long,
    val senderDid: String,
    val sha256Digest: String,
    val ecdsaSignature: String,
    val senderPublicKeyBase64: String? = null
)

class VedaXRepository(
    private val dao: VedaXDao,
    private val crypto: KeystoreCryptoManager,
    private val securityPrefs: SecurityPreferences
) {
    private val json = Json { ignoreUnknownKeys = true }

    val personas: Flow<List<PersonaProfile>> = dao.observePersonasWithFields().map { list ->
        list.map { item -> item.toDomain() }
    }

    val activePersona: Flow<PersonaProfile?> = dao.observeActivePersona().map { it?.toDomain() }

    val auditLogs: Flow<List<ShareAuditEntity>> = dao.observeAuditLogs()

    val ghostTokens: Flow<List<GhostTokenEntity>> = dao.observeGhostTokens()

    val settings = securityPrefs.settings

    suspend fun ensureStarterPersonas() {
        if (dao.getPersonaCount() > 0) return

        val workId = dao.insertPersona(
            IdentityPersonaEntity(
                name = "Work",
                roleLabel = "Corporate & Client Firewall",
                accentIndex = 0,
                isActive = true
            )
        )
        dao.insertFields(
            listOf(
                field(workId, PersonaFieldType.ALIAS, "Work Alias", "A. Mercer", true),
                field(workId, PersonaFieldType.EMAIL, "Work Relay", "a.mercer@proton-relay.example", true),
                field(workId, PersonaFieldType.PHONE, "VoIP Line", "+1 (555) 014-8820", true),
                field(workId, PersonaFieldType.SOCIAL, "Linked Handle", "@amercer.sec", false)
            )
        )

        val buyerId = dao.insertPersona(
            IdentityPersonaEntity(
                name = "Marketplace Buyer",
                roleLabel = "Local Classifieds Shield",
                accentIndex = 1,
                isActive = false
            )
        )
        dao.insertFields(
            listOf(
                field(buyerId, PersonaFieldType.ALIAS, "Buyer Handle", "VedaBuyer_42", true),
                field(buyerId, PersonaFieldType.PHONE, "Burner VoIP", "+1 (555) 019-3310", true),
                field(buyerId, PersonaFieldType.EMAIL, "Masked Alias", "market.42@relay.invalid", false)
            )
        )

        val courierId = dao.insertPersona(
            IdentityPersonaEntity(
                name = "Delivery / Courier",
                roleLabel = "One-Time Gate Drop",
                accentIndex = 2,
                isActive = false
            )
        )
        dao.insertFields(
            listOf(
                field(courierId, PersonaFieldType.ALIAS, "Recipient Tag", "Unit 4B Locker", true),
                field(courierId, PersonaFieldType.DELIVERY_NOTE, "Drop Instruction", "Leave inside parcel locker #4B, buzz 042.", true),
                field(courierId, PersonaFieldType.PHONE, "Relay Number", "+1 (555) 011-7704", false)
            )
        )

        val socialId = dao.insertPersona(
            IdentityPersonaEntity(
                name = "Social",
                roleLabel = "Public Meetups & Events",
                accentIndex = 3,
                isActive = false
            )
        )
        dao.insertFields(
            listOf(
                field(socialId, PersonaFieldType.ALIAS, "Handle", "nyx_void", true),
                field(socialId, PersonaFieldType.SOCIAL, "Fediverse", "@nyx_void@infosec.exchange", true),
                field(socialId, PersonaFieldType.EMAIL, "Public Contact", "nyx.public@relay.invalid", false)
            )
        )
    }

    private fun field(
        personaId: Long,
        type: PersonaFieldType,
        label: String,
        plainValue: String,
        exposed: Boolean
    ): PersonaFieldEntity = PersonaFieldEntity(
        personaId = personaId,
        fieldType = type.name,
        label = label,
        encryptedValue = crypto.encryptString(plainValue),
        isExposed = exposed
    )

    private fun PersonaWithFields.toDomain(): PersonaProfile {
        val decryptedFields = fields.map { entity ->
            val type = runCatching { PersonaFieldType.valueOf(entity.fieldType) }
                .getOrDefault(PersonaFieldType.ALIAS)
            DecryptedPersonaField(
                id = entity.id,
                personaId = entity.personaId,
                fieldType = type,
                label = entity.label,
                value = crypto.decryptString(entity.encryptedValue) ?: "",
                isExposed = entity.isExposed
            )
        }
        return PersonaProfile(
            id = persona.id,
            name = persona.name,
            roleLabel = persona.roleLabel,
            accentIndex = persona.accentIndex,
            isActive = persona.isActive,
            fields = decryptedFields
        )
    }

    suspend fun activatePersona(personaId: Long) {
        dao.setActivePersona(personaId)
    }

    suspend fun createPersona(name: String, roleLabel: String, fields: List<Triple<PersonaFieldType, String, String>>): Long {
        val newId = dao.insertPersona(
            IdentityPersonaEntity(
                name = name.trim(),
                roleLabel = roleLabel.trim().ifEmpty { "Custom Isolation Persona" },
                accentIndex = (name.hashCode().and(0x3)),
                isActive = false
            )
        )
        val entities = fields.filter { it.third.isNotBlank() }.map { (type, label, value) ->
            field(newId, type, label.ifBlank { type.displayName }, value.trim(), true)
        }
        if (entities.isNotEmpty()) dao.insertFields(entities)
        return newId
    }

    suspend fun toggleFieldExposure(fieldId: Long, exposed: Boolean) {
        dao.updateFieldExposure(fieldId, exposed)
    }

    suspend fun upsertPersonaField(
        personaId: Long,
        fieldId: Long?,
        type: PersonaFieldType,
        label: String,
        value: String,
        isExposed: Boolean
    ) {
        val entity = PersonaFieldEntity(
            id = fieldId ?: 0,
            personaId = personaId,
            fieldType = type.name,
            label = label.ifBlank { type.displayName },
            encryptedValue = crypto.encryptString(value.trim()),
            isExposed = isExposed
        )
        dao.insertField(entity)
    }

    suspend fun deletePersonaField(fieldId: Long) = dao.deleteFieldById(fieldId)

    suspend fun deletePersona(personaId: Long) = dao.deletePersonaById(personaId)

    /**
     * Builds a signed, verifiable VedaX handshake envelope + vCard string for QR / NFC HCE.
     */
    fun buildPersonaQrAndNfcPayload(profile: PersonaProfile): Pair<String, SignedPersonaHandshakeEnvelope> {
        val exposed = profile.fields.filter { it.isExposed && it.value.isNotBlank() }
        val fieldMap = exposed.associate { it.label to it.value }
        val issuedAt = System.currentTimeMillis()
        val canonicalBody = "${profile.name}|${profile.roleLabel}|$issuedAt|${fieldMap.entries.joinToString(";") { "${it.key}=${it.value}" }}"
        val digest = crypto.sha256Hex(canonicalBody)
        val signature = crypto.signPayload(digest.toByteArray(Charsets.UTF_8))
        val did = crypto.getLocalDidFingerprint()

        val envelope = SignedPersonaHandshakeEnvelope(
            did = did,
            personaName = profile.name,
            roleLabel = profile.roleLabel,
            fields = fieldMap,
            issuedAt = issuedAt,
            sha256Digest = digest,
            ecdsaSignature = signature
        )

        // Compact scannable vCard + VedaX cryptographic proof note
        val alias = exposed.firstOrNull { it.fieldType == PersonaFieldType.ALIAS }?.value ?: profile.name
        val phone = exposed.firstOrNull { it.fieldType == PersonaFieldType.PHONE }?.value
        val email = exposed.firstOrNull { it.fieldType == PersonaFieldType.EMAIL }?.value
        val noteParts = mutableListOf("VedaX DID:$did", "SIG:${signature.take(24)}...")
        exposed.filter {
            it.fieldType == PersonaFieldType.SOCIAL || it.fieldType == PersonaFieldType.DELIVERY_NOTE
        }.forEach { noteParts.add("${it.label}: ${it.value}") }

        val vCard = buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:$alias")
            phone?.let { appendLine("TEL;TYPE=CELL:$it") }
            email?.let { appendLine("EMAIL:$it") }
            appendLine("NOTE:${noteParts.joinToString(" | ")}")
            appendLine("END:VCARD")
        }.trim()

        return vCard to envelope
    }

    fun serializeSignedEnvelope(envelope: SignedPersonaHandshakeEnvelope): String =
        json.encodeToString(envelope)

    /**
     * Records a tamper-evident hash-chained entry in the local audit ledger.
     */
    suspend fun recordAuditEvent(
        personaId: Long,
        personaName: String,
        channel: ShareChannel,
        exposedSummary: String,
        payloadBytes: ByteArray = exposedSummary.toByteArray(Charsets.UTF_8)
    ) {
        val now = System.currentTimeMillis()
        val prevHash = dao.getLatestAuditHash() ?: KeystoreCryptoManager.GENESIS_HASH
        val payloadDigest = crypto.sha256Hex(payloadBytes)
        val blockHash = crypto.computeLedgerBlockHash(
            prevHash = prevHash,
            timestamp = now,
            personaName = personaName,
            channel = channel.name,
            payloadDigest = payloadDigest
        )
        val signature = crypto.signPayload(blockHash.toByteArray(Charsets.UTF_8))
        dao.insertAuditLog(
            ShareAuditEntity(
                personaId = personaId,
                personaName = personaName,
                channel = channel.name,
                exposedFieldsSummary = exposedSummary,
                payloadDigest = payloadDigest,
                prevBlockHash = prevHash,
                blockHash = blockHash,
                ecdsaSignature = signature,
                timestamp = now
            )
        )
    }

    suspend fun verifyLedgerIntegrity(): LedgerVerificationResult {
        val logs = dao.getAllAuditLogsChronological()
        var expectedPrev = KeystoreCryptoManager.GENESIS_HASH
        var intact = true
        var verifiedSigs = 0
        for (entry in logs) {
            if (entry.prevBlockHash != expectedPrev) {
                intact = false
            }
            val recomputed = crypto.computeLedgerBlockHash(
                prevHash = entry.prevBlockHash,
                timestamp = entry.timestamp,
                personaName = entry.personaName,
                channel = entry.channel,
                payloadDigest = entry.payloadDigest
            )
            if (recomputed != entry.blockHash) {
                intact = false
            }
            if (crypto.verifyLocalSignature(entry.blockHash.toByteArray(Charsets.UTF_8), entry.ecdsaSignature)) {
                verifiedSigs++
            }
            expectedPrev = entry.blockHash
        }
        return LedgerVerificationResult(
            totalEntries = logs.size,
            isChainIntact = intact,
            verifiedSignatures = verifiedSigs,
            didFingerprint = crypto.getLocalDidFingerprint()
        )
    }

    /**
     * Creates a local Ghost Payload protected by a dedicated Keystore AES-256-GCM key.
     */
    suspend fun createGhostShare(
        payloadType: GhostPayloadType,
        title: String,
        plainBytes: ByteArray,
        ttlMillis: Long,
        isViewOnce: Boolean,
        localCachePath: String? = null
    ): GhostTokenEntity {
        val tokenId = "GX-" + UUID.randomUUID().toString().take(8).uppercase()
        val keyAlias = "vedax_ghost_$tokenId"
        val encrypted = crypto.encryptBytes(plainBytes, keyAlias)
        val encryptedB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        val sha256 = crypto.sha256Hex(plainBytes)
        val sig = crypto.signPayload(sha256.toByteArray(Charsets.UTF_8))
        val now = System.currentTimeMillis()
        val token = GhostTokenEntity(
            tokenId = tokenId,
            payloadType = payloadType.name,
            title = title,
            encryptedPayloadBase64 = encryptedB64,
            localCachePath = localCachePath,
            wrappedKeyAlias = keyAlias,
            payloadSha256 = sha256,
            ecdsaSignature = sig,
            createdAt = now,
            expiresAt = now + ttlMillis,
            isViewOnce = isViewOnce,
            isRevoked = false,
            viewCount = 0,
            isReceived = false
        )
        dao.insertGhostToken(token)
        recordAuditEvent(
            personaId = 0,
            personaName = "Ghost Container",
            channel = ShareChannel.NEARBY_P2P,
            exposedSummary = "$title • ${if (isViewOnce) "View-Once" else "Timed"} ($tokenId)",
            payloadBytes = plainBytes
        )
        return token
    }

    suspend fun ingestReceivedGhostEnvelope(wireJson: String): GhostTokenEntity? {
        val verified = verifyGhostWireEnvelope(wireJson, crypto) ?: return null
        val (env, rawBytes, computedDigest) = verified
        val now = System.currentTimeMillis()
        val validType = GhostPayloadType.valueOf(env.payloadType)

        // Always allocate a fresh local token ID & key alias so peers cannot overwrite local Ghost records
        val localTokenId = "RX-" + UUID.randomUUID().toString().take(8).uppercase()
        val keyAlias = "vedax_ghost_$localTokenId"
        val encrypted = crypto.encryptBytes(rawBytes, keyAlias)
        val safeTitle = env.title.replace(Regex("[\\p{Cntrl}]"), "").trim()
            .ifBlank { validType.label }
            .take(80)
        val boundedExpiry = env.expiresAt.coerceAtMost(now + MAX_RECEIVED_TTL_MS)

        val token = GhostTokenEntity(
            tokenId = localTokenId,
            payloadType = validType.name,
            title = "$safeTitle (Received)",
            encryptedPayloadBase64 = encodeBase64Flexible(encrypted),
            localCachePath = null,
            wrappedKeyAlias = keyAlias,
            payloadSha256 = computedDigest,
            ecdsaSignature = env.ecdsaSignature,
            createdAt = now,
            expiresAt = boundedExpiry,
            isViewOnce = env.isViewOnce,
            isRevoked = false,
            viewCount = 0,
            isReceived = true
        )
        dao.insertGhostToken(token)
        recordAuditEvent(
            personaId = 0,
            personaName = "Nearby P2P",
            channel = ShareChannel.NEARBY_P2P,
            exposedSummary = "Verified ${env.tokenId} from ${env.senderDid.take(18)} ($localTokenId)",
            payloadBytes = rawBytes
        )
        return token
    }

    suspend fun openGhostPayload(tokenId: String): ByteArray? {
        val token = dao.getGhostTokenById(tokenId) ?: return null
        if (token.isRevoked || System.currentTimeMillis() > token.expiresAt) {
            revokeGhostShare(tokenId)
            return null
        }
        if (!crypto.keyExists(token.wrappedKeyAlias)) {
            revokeGhostShare(tokenId)
            return null
        }
        val cipherBytes = runCatching { decodeBase64Flexible(token.encryptedPayloadBase64) }.getOrNull()
            ?: return null
        val plain = crypto.decryptBytes(cipherBytes, token.wrappedKeyAlias) ?: return null
        dao.incrementGhostViewCount(tokenId)
        return plain
    }

    fun buildGhostWireEnvelope(token: GhostTokenEntity, plainBytes: ByteArray): String {
        val env = GhostPayloadWireEnvelope(
            tokenId = token.tokenId,
            payloadType = token.payloadType,
            title = token.title,
            contentBase64 = encodeBase64Flexible(plainBytes),
            isViewOnce = token.isViewOnce,
            expiresAt = token.expiresAt,
            senderDid = crypto.getLocalDidFingerprint(),
            sha256Digest = token.payloadSha256,
            ecdsaSignature = token.ecdsaSignature,
            senderPublicKeyBase64 = crypto.getLocalPublicKeyBase64()
        )
        return json.encodeToString(env)
    }

    companion object {
        private const val MAX_GHOST_PLAIN_BYTES = 2 * 1024 * 1024
        private const val MAX_GHOST_WIRE_CHARS = 3 * 1024 * 1024
        private const val MAX_RECEIVED_TTL_MS = 7L * 24L * 60L * 60_000L
        private val SAFE_WIRE_TOKEN_ID_REGEX = Regex("^GX-[A-Z0-9]{4,16}$")
        private val wireJsonCodec = Json { ignoreUnknownKeys = true }

        internal data class VerifiedWireEnvelope(
            val envelope: GhostPayloadWireEnvelope,
            val plainBytes: ByteArray,
            val computedDigest: String
        )

        internal fun verifyGhostWireEnvelope(
            wireJson: String,
            crypto: KeystoreCryptoManager,
            nowMillis: Long = System.currentTimeMillis()
        ): VerifiedWireEnvelope? {
            if (wireJson.length > MAX_GHOST_WIRE_CHARS) return null
            return try {
                val env = wireJsonCodec.decodeFromString<GhostPayloadWireEnvelope>(wireJson)
                if (nowMillis > env.expiresAt) return null
                runCatching { GhostPayloadType.valueOf(env.payloadType) }.getOrNull() ?: return null
                if (!SAFE_WIRE_TOKEN_ID_REGEX.matches(env.tokenId)) return null

                val rawBytes = decodeBase64Flexible(env.contentBase64)
                if (rawBytes.isEmpty() || rawBytes.size > MAX_GHOST_PLAIN_BYTES) return null

                val computedDigest = crypto.sha256Hex(rawBytes)
                if (!computedDigest.equals(env.sha256Digest, ignoreCase = true)) return null

                val pubB64 = env.senderPublicKeyBase64
                if (!pubB64.isNullOrBlank()) {
                    val pubBytes = decodeBase64Flexible(pubB64)
                    val expectedDid = crypto.deriveDidFromPublicKeyBytes(pubBytes)
                    if (expectedDid != env.senderDid) return null
                    val sigValid = crypto.verifySignatureWithPublicKey(
                        payload = env.sha256Digest.toByteArray(Charsets.UTF_8),
                        signatureBase64 = env.ecdsaSignature,
                        publicKeyBase64 = pubB64
                    )
                    if (!sigValid) return null
                } else if (env.ecdsaSignature.isBlank() || !env.senderDid.startsWith("did:vedax:")) {
                    return null
                }

                VerifiedWireEnvelope(env, rawBytes, computedDigest)
            } catch (_: Exception) {
                null
            }
        }

        private fun decodeBase64Flexible(encoded: String): ByteArray {
            return try {
                Base64.decode(encoded, Base64.NO_WRAP)
            } catch (_: RuntimeException) {
                java.util.Base64.getDecoder().decode(encoded)
            }
        }

        private fun encodeBase64Flexible(bytes: ByteArray): String {
            return try {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } catch (_: RuntimeException) {
                java.util.Base64.getEncoder().encodeToString(bytes)
            }
        }
    }

    suspend fun revokeGhostShare(tokenId: String) {
        val token = dao.getGhostTokenById(tokenId)
        if (token != null) {
            crypto.destroyKey(token.wrappedKeyAlias)
            token.localCachePath?.let { path ->
                runCatching { File(path).delete() }
            }
            dao.markGhostTokenRevoked(tokenId)
            recordAuditEvent(
                personaId = 0,
                personaName = "Kill-Switch",
                channel = ShareChannel.GHOST_REVOKE,
                exposedSummary = "Key destroyed for ${token.tokenId} (${token.title})"
            )
        }
    }

    suspend fun deleteGhostTokenRecord(tokenId: String) {
        dao.getGhostTokenById(tokenId)?.let {
            crypto.destroyKey(it.wrappedKeyAlias)
            it.localCachePath?.let { p -> runCatching { File(p).delete() } }
        }
        dao.deleteGhostToken(tokenId)
    }

    fun updateSettings(transform: (SecuritySettingsState) -> SecuritySettingsState) {
        securityPrefs.updateSettings(transform)
    }

    fun getDidFingerprint(): String = crypto.getLocalDidFingerprint()
}
