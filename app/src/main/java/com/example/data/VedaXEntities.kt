package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PersonaFieldType(val displayName: String) {
    ALIAS("Alias / Display Name"),
    PHONE("Secondary / VoIP Number"),
    EMAIL("Burner Email"),
    SOCIAL("Social Handle"),
    DELIVERY_NOTE("Delivery / Drop Note")
}

enum class ShareChannel(val label: String) {
    SHARE_SHEET("Share Sheet"),
    QR_HANDSHAKE("Dynamic QR"),
    NFC_HCE("NFC Tap (HCE)"),
    NEARBY_P2P("Nearby P2P Drop"),
    CLIPBOARD_WIPE("Clipboard Shield"),
    GHOST_REVOKE("Kill-Switch")
}

enum class GhostPayloadType(val label: String) {
    IMAGE("Sanitized Image"),
    PDF("Clean Document"),
    TEXT("Encrypted Note / URL"),
    PERSONA("Identity Token")
}

@Entity(tableName = "identity_personas")
data class IdentityPersonaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val roleLabel: String,
    val accentIndex: Int = 0,
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "persona_fields",
    foreignKeys = [
        ForeignKey(
            entity = IdentityPersonaEntity::class,
            parentColumns = ["id"],
            childColumns = ["personaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("personaId")]
)
data class PersonaFieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personaId: Long,
    val fieldType: String,
    val label: String,
    val encryptedValue: String,
    val isExposed: Boolean = true
)

@Entity(tableName = "share_audit_logs")
data class ShareAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personaId: Long,
    val personaName: String,
    val channel: String,
    val exposedFieldsSummary: String,
    val payloadDigest: String,
    val prevBlockHash: String,
    val blockHash: String,
    val ecdsaSignature: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ghost_tokens")
data class GhostTokenEntity(
    @PrimaryKey val tokenId: String,
    val payloadType: String,
    val title: String,
    val encryptedPayloadBase64: String,
    val localCachePath: String?,
    val wrappedKeyAlias: String,
    val payloadSha256: String,
    val ecdsaSignature: String,
    val createdAt: Long,
    val expiresAt: Long,
    val isViewOnce: Boolean,
    val isRevoked: Boolean = false,
    val viewCount: Int = 0,
    val isReceived: Boolean = false
)
