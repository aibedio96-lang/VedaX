package com.example.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PersonaWithFields(
    @Embedded val persona: IdentityPersonaEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "personaId"
    )
    val fields: List<PersonaFieldEntity>
)

@Dao
interface VedaXDao {

    @Transaction
    @Query("SELECT * FROM identity_personas ORDER BY isActive DESC, id ASC")
    fun observePersonasWithFields(): Flow<List<PersonaWithFields>>

    @Transaction
    @Query("SELECT * FROM identity_personas WHERE isActive = 1 LIMIT 1")
    fun observeActivePersona(): Flow<PersonaWithFields?>

    @Query("SELECT COUNT(*) FROM identity_personas")
    suspend fun getPersonaCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersona(persona: IdentityPersonaEntity): Long

    @Update
    suspend fun updatePersona(persona: IdentityPersonaEntity)

    @Query("UPDATE identity_personas SET isActive = CASE WHEN id = :personaId THEN 1 ELSE 0 END")
    suspend fun setActivePersona(personaId: Long)

    @Query("DELETE FROM identity_personas WHERE id = :personaId")
    suspend fun deletePersonaById(personaId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFields(fields: List<PersonaFieldEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertField(field: PersonaFieldEntity): Long

    @Update
    suspend fun updateField(field: PersonaFieldEntity)

    @Query("UPDATE persona_fields SET isExposed = :exposed WHERE id = :fieldId")
    suspend fun updateFieldExposure(fieldId: Long, exposed: Boolean)

    @Query("DELETE FROM persona_fields WHERE id = :fieldId")
    suspend fun deleteFieldById(fieldId: Long)

    @Query("SELECT * FROM share_audit_logs ORDER BY id DESC")
    fun observeAuditLogs(): Flow<List<ShareAuditEntity>>

    @Query("SELECT * FROM share_audit_logs ORDER BY id ASC")
    suspend fun getAllAuditLogsChronological(): List<ShareAuditEntity>

    @Query("SELECT blockHash FROM share_audit_logs ORDER BY id DESC LIMIT 1")
    suspend fun getLatestAuditHash(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entry: ShareAuditEntity): Long

    @Query("SELECT * FROM ghost_tokens ORDER BY createdAt DESC")
    fun observeGhostTokens(): Flow<List<GhostTokenEntity>>

    @Query("SELECT * FROM ghost_tokens WHERE tokenId = :tokenId LIMIT 1")
    suspend fun getGhostTokenById(tokenId: String): GhostTokenEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGhostToken(token: GhostTokenEntity)

    @Query("UPDATE ghost_tokens SET isRevoked = 1, encryptedPayloadBase64 = '', localCachePath = NULL WHERE tokenId = :tokenId")
    suspend fun markGhostTokenRevoked(tokenId: String)

    @Query("UPDATE ghost_tokens SET viewCount = viewCount + 1 WHERE tokenId = :tokenId")
    suspend fun incrementGhostViewCount(tokenId: String)

    @Query("DELETE FROM ghost_tokens WHERE tokenId = :tokenId")
    suspend fun deleteGhostToken(tokenId: String)

    @Query("DELETE FROM ghost_tokens WHERE expiresAt < :now AND isRevoked = 1")
    suspend fun pruneExpiredRevokedTokens(now: Long)
}
