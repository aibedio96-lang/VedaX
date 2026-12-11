package com.example.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore cryptography engine:
 * - AES-256-GCM master encryption for persona fields & local ghost containers
 * - Per-share ephemeral Ghost wrapping keys (deletable for cryptographic kill-switch)
 * - ECDSA P-256 (SHA256withECDSA) signing & DID-style fingerprint for offline authenticity
 * - SHA-256 hash-chaining for tamper-evident local audit ledger
 */
class KeystoreCryptoManager {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val MASTER_AES_ALIAS = "vedax_master_aes_256_v1"
        private const val IDENTITY_ECDSA_ALIAS = "vedax_identity_ecdsa_p256_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val GCM_IV_LENGTH_BYTES = 12
        const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"
    }

    private fun getKeyStore(): KeyStore? {
        return try {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrCreateAesKey(alias: String): SecretKey {
        val ks = getKeyStore()
        if (ks != null) {
            val existing = (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.secretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGen.init(spec)
            return keyGen.generateKey()
        }
        // Fallback only for headless JVM unit tests where AndroidKeyStore provider is absent
        return jvmFallbackKeys.getOrPut(alias) {
            KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        }
    }

    fun encryptString(plaintext: String, keyAlias: String = MASTER_AES_ALIAS): String {
        if (plaintext.isEmpty()) return ""
        val key = getOrCreateAesKey(keyAlias)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return b64Encode(combined)
    }

    fun decryptString(encoded: String, keyAlias: String = MASTER_AES_ALIAS): String? {
        if (encoded.isEmpty()) return ""
        return try {
            val combined = b64Decode(encoded)
            if (combined.size <= GCM_IV_LENGTH_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
            val key = getExistingAesKey(keyAlias) ?: return null
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun encryptBytes(plainBytes: ByteArray, keyAlias: String): ByteArray {
        val key = getOrCreateAesKey(keyAlias)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainBytes)
        return ByteArray(iv.size + ciphertext.size).apply {
            System.arraycopy(iv, 0, this, 0, iv.size)
            System.arraycopy(ciphertext, 0, this, iv.size, ciphertext.size)
        }
    }

    fun decryptBytes(combined: ByteArray, keyAlias: String): ByteArray? {
        return try {
            if (combined.size <= GCM_IV_LENGTH_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
            val key = getExistingAesKey(keyAlias) ?: return null
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            null
        }
    }

    private fun getExistingAesKey(alias: String): SecretKey? {
        val ks = getKeyStore()
        if (ks != null) {
            val entry = ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry
            if (entry != null) return entry.secretKey
            return if (alias == MASTER_AES_ALIAS) getOrCreateAesKey(alias) else null
        }
        return jvmFallbackKeys[alias] ?: if (alias == MASTER_AES_ALIAS) getOrCreateAesKey(alias) else null
    }

    /**
     * Cryptographic Kill-Switch: Permanently destroys the Keystore wrapping key for a Ghost Share.
     */
    fun destroyKey(alias: String) {
        try {
            getKeyStore()?.deleteEntry(alias)
        } catch (_: Exception) {
        }
        jvmFallbackKeys.remove(alias)
    }

    fun keyExists(alias: String): Boolean {
        val ks = getKeyStore()
        return if (ks != null) {
            try {
                ks.containsAlias(alias)
            } catch (_: Exception) {
                false
            }
        } else {
            jvmFallbackKeys.containsKey(alias)
        }
    }

    private fun ensureSigningKeyPair(): Pair<PrivateKey, PublicKey> {
        val ks = getKeyStore()
        if (ks != null) {
            val existing = ks.getEntry(IDENTITY_ECDSA_ALIAS, null) as? KeyStore.PrivateKeyEntry
            if (existing != null) {
                return existing.privateKey to existing.certificate.publicKey
            }
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                IDENTITY_ECDSA_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
            kpg.initialize(spec)
            val kp = kpg.generateKeyPair()
            return kp.private to kp.public
        }
        val kp = jvmFallbackSigningPair ?: KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec("secp256r1"))
        }.generateKeyPair().also { jvmFallbackSigningPair = it }
        return kp.private to kp.public
    }

    /**
     * Returns a decentralized-style local key fingerprint: did:vedax:<16-char-hex>
     */
    fun getLocalDidFingerprint(): String {
        val (_, pub) = ensureSigningKeyPair()
        return deriveDidFromPublicKeyBytes(pub.encoded)
    }

    fun deriveDidFromPublicKeyBytes(publicKeyBytes: ByteArray): String {
        val digest = sha256Hex(publicKeyBytes)
        return "did:vedax:${digest.take(16)}"
    }

    fun getLocalPublicKeyBase64(): String {
        val (_, pub) = ensureSigningKeyPair()
        return b64Encode(pub.encoded)
    }

    fun signPayload(payload: ByteArray): String {
        return try {
            val (priv, _) = ensureSigningKeyPair()
            val sig = Signature.getInstance("SHA256withECDSA")
            sig.initSign(priv)
            sig.update(payload)
            b64Encode(sig.sign())
        } catch (_: Exception) {
            ""
        }
    }

    fun verifyLocalSignature(payload: ByteArray, signatureBase64: String): Boolean {
        if (signatureBase64.isEmpty()) return false
        return try {
            val (_, pub) = ensureSigningKeyPair()
            val sig = Signature.getInstance("SHA256withECDSA")
            sig.initVerify(pub)
            sig.update(payload)
            sig.verify(b64Decode(signatureBase64))
        } catch (_: Exception) {
            false
        }
    }

    fun verifySignatureWithPublicKey(
        payload: ByteArray,
        signatureBase64: String,
        publicKeyBase64: String
    ): Boolean {
        if (signatureBase64.isBlank() || publicKeyBase64.isBlank()) return false
        return try {
            val pubBytes = b64Decode(publicKeyBase64)
            val keySpec = java.security.spec.X509EncodedKeySpec(pubBytes)
            val keyFactory = java.security.KeyFactory.getInstance("EC")
            val pubKey = keyFactory.generatePublic(keySpec)
            val sig = Signature.getInstance("SHA256withECDSA")
            sig.initVerify(pubKey)
            sig.update(payload)
            sig.verify(b64Decode(signatureBase64))
        } catch (_: Exception) {
            false
        }
    }

    private fun b64Encode(bytes: ByteArray): String {
        return try {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: RuntimeException) {
            java.util.Base64.getEncoder().encodeToString(bytes)
        }
    }

    private fun b64Decode(encoded: String): ByteArray {
        return try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (_: RuntimeException) {
            java.util.Base64.getDecoder().decode(encoded)
        }
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    fun computeLedgerBlockHash(
        prevHash: String,
        timestamp: Long,
        personaName: String,
        channel: String,
        payloadDigest: String
    ): String {
        val canonical = "$prevHash|$timestamp|$personaName|$channel|$payloadDigest"
        return sha256Hex(canonical)
    }

    fun hashPasswordWithSalt(password: String): Pair<String, String> {
        val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashBytes = derivePasswordKey(password, salt)
        val hashHex = hashBytes.joinToString("") { "%02x".format(it) }
        return saltHex to hashHex
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        if (password.isEmpty() || saltHex.length < 16 || expectedHashHex.isEmpty()) return false
        return try {
            val salt = hexToBytes(saltHex)
            val actual = derivePasswordKey(password, salt)
            val expected = hexToBytes(expectedHashHex)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }

    private fun derivePasswordKey(password: String, salt: ByteArray): ByteArray {
        val chars = password.toCharArray()
        return try {
            val spec = javax.crypto.spec.PBEKeySpec(chars, salt, 120_000, 256)
            javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } catch (_: Exception) {
            // Fallback iterated SHA-256 only if PBKDF2 provider is unavailable
            val md = MessageDigest.getInstance("SHA-256")
            var acc = password.toByteArray(Charsets.UTF_8) + salt
            repeat(10_000) {
                md.reset()
                acc = md.digest(acc + salt)
            }
            acc
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private object TestKeysHolder {
        val aes = mutableMapOf<String, SecretKey>()
        var ecPair: java.security.KeyPair? = null
    }

    private val jvmFallbackKeys get() = TestKeysHolder.aes
    private var jvmFallbackSigningPair
        get() = TestKeysHolder.ecPair
        set(value) { TestKeysHolder.ecPair = value }
}
