package com.example

import com.example.crypto.KeystoreCryptoManager
import com.example.data.GhostPayloadType
import com.example.data.GhostPayloadWireEnvelope
import com.example.data.VedaXRepository
import com.example.engine.OcrRedactionEngine
import com.example.engine.SanitizerEngine
import com.example.engine.SensitivePiiCategory
import com.example.services.ClipboardShieldController
import com.example.services.NfcPayloadBridge
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class VedaXCoreEngineTest {

    @Test
    fun `url sanitizer strips tracking params while preserving functional params`() {
        val raw = "https://store.example.com/product?item=99&utm_source=ig&fbclid=abc123&si=xyz&sort=asc"
        val res = SanitizerEngine.cleanUrls(raw)

        assertEquals("https://store.example.com/product?item=99&sort=asc", res.cleanUrl)
        assertEquals(3, res.removedParams.size)
        assertTrue(res.removedParams.any { it.first == "utm_source" })
        assertTrue(res.removedParams.any { it.first == "fbclid" })
        assertTrue(res.removedParams.any { it.first == "si" })
    }

    @Test
    fun `url sanitizer cleans multiple urls and tracker fragments in shared text`() {
        val raw = "First https://a.example/x?id=1&utm_medium=social and second https://b.example/y?fbclid=99#utm_campaign=spring"
        val res = SanitizerEngine.cleanUrls(raw)

        assertEquals("First https://a.example/x?id=1 and second https://b.example/y", res.cleanUrl)
        assertEquals(3, res.removedParams.size)
    }

    @Test
    fun `ocr classifier detects email, phone, upi, and govt id locally`() {
        val ocr = OcrRedactionEngine()
        assertEquals(SensitivePiiCategory.EMAIL, ocr.classifyText("Reach me at alice.sec@example.org"))
        assertEquals(SensitivePiiCategory.UPI, ocr.classifyText("Pay via alice.pay@okicici"))
        assertEquals(SensitivePiiCategory.PHONE, ocr.classifyText("Call +1 555-234-9810"))
        assertEquals(SensitivePiiCategory.GOV_ID, ocr.classifyText("ID: 123-45-6789"))
        assertNull(ocr.classifyText("Regular non-sensitive caption text"))
    }

    @Test
    fun `keystore crypto computes sha256 hash chain and verifies ecdsa signatures`() {
        val crypto = KeystoreCryptoManager()
        val msg = "VedaX-Block-1".toByteArray(Charsets.UTF_8)
        val sig = crypto.signPayload(msg)
        assertTrue(crypto.verifyLocalSignature(msg, sig))
        assertTrue(crypto.verifySignatureWithPublicKey(msg, sig, crypto.getLocalPublicKeyBase64()))

        val block1 = crypto.computeLedgerBlockHash(
            prevHash = KeystoreCryptoManager.GENESIS_HASH,
            timestamp = 1700000000L,
            personaName = "Work",
            channel = "QR_HANDSHAKE",
            payloadDigest = crypto.sha256Hex(msg)
        )
        val block2 = crypto.computeLedgerBlockHash(
            prevHash = block1,
            timestamp = 1700000060L,
            personaName = "Courier",
            channel = "NFC_HCE",
            payloadDigest = crypto.sha256Hex("drop")
        )
        assertEquals(64, block1.length)
        assertFalse(block1 == block2)
    }

    @Test
    fun `nfc payload bridge refuses reads unless explicitly broadcasting`() {
        NfcPayloadBridge.setBroadcasting(false)
        NfcPayloadBridge.updateActivePayload("Work", "{\"persona\":\"Work\"}")
        assertNull(NfcPayloadBridge.getActiveBroadcastPayloadOrNull())

        NfcPayloadBridge.setBroadcasting(true)
        assertNotNull(NfcPayloadBridge.getActiveBroadcastPayloadOrNull())

        NfcPayloadBridge.setBroadcasting(false)
        assertNull(NfcPayloadBridge.getActiveBroadcastPayloadOrNull())
    }

    @Test
    fun `ghost wire envelope verifier rejects tampered digest, forged did, and expired payloads`() {
        val crypto = KeystoreCryptoManager()
        val now = 1_700_000_000_000L
        val secretBytes = "door-code-9921".toByteArray(Charsets.UTF_8)
        val digest = crypto.sha256Hex(secretBytes)
        val sig = crypto.signPayload(digest.toByteArray(Charsets.UTF_8))
        val did = crypto.getLocalDidFingerprint()
        val pubB64 = crypto.getLocalPublicKeyBase64()

        val validEnv = GhostPayloadWireEnvelope(
            tokenId = "GX-AB12CD34",
            payloadType = GhostPayloadType.TEXT.name,
            title = "Gate PIN",
            contentBase64 = Base64.getEncoder().encodeToString(secretBytes),
            isViewOnce = true,
            expiresAt = now + 60_000L,
            senderDid = did,
            sha256Digest = digest,
            ecdsaSignature = sig,
            senderPublicKeyBase64 = pubB64
        )
        val validJson = Json.encodeToString(validEnv)
        assertNotNull(VedaXRepository.verifyGhostWireEnvelope(validJson, crypto, now))

        // Tampered payload bytes with original digest must fail
        val tamperedBytesJson = Json.encodeToString(
            validEnv.copy(contentBase64 = Base64.getEncoder().encodeToString("evil-code".toByteArray()))
        )
        assertNull(VedaXRepository.verifyGhostWireEnvelope(tamperedBytesJson, crypto, now))

        // Spoofed DID with mismatched public key must fail
        val spoofedDidJson = Json.encodeToString(validEnv.copy(senderDid = "did:vedax:0000000000000000"))
        assertNull(VedaXRepository.verifyGhostWireEnvelope(spoofedDidJson, crypto, now))

        // Expired payload must fail
        assertNull(VedaXRepository.verifyGhostWireEnvelope(validJson, crypto, now + 120_000L))

        // Unsafe tokenId pattern must fail
        val badTokenJson = Json.encodeToString(validEnv.copy(tokenId = "../../evil"))
        assertNull(VedaXRepository.verifyGhostWireEnvelope(badTokenJson, crypto, now))
    }

    @Test
    fun `clipboard classifier identifies otp and wallet addresses`() {
        assertEquals("One-Time Passcode (OTP)", ClipboardShieldController.classifySensitiveClipboardText("482910"))
        assertEquals(
            "Crypto Wallet Address",
            ClipboardShieldController.classifySensitiveClipboardText("0x742d35Cc6634C0532925a3b844Bc454e4438f44e")
        )
    }

    @Test
    fun `keystore password hashing verifies matching password and rejects wrong password`() {
        val crypto = KeystoreCryptoManager()
        val (salt1, hash1) = crypto.hashPasswordWithSalt("VedaX#2026")
        val (salt2, hash2) = crypto.hashPasswordWithSalt("VedaX#2026")

        assertFalse(salt1 == salt2)
        assertFalse(hash1 == hash2)
        assertTrue(crypto.verifyPassword("VedaX#2026", salt1, hash1))
        assertTrue(crypto.verifyPassword("VedaX#2026", salt2, hash2))
        assertFalse(crypto.verifyPassword("WrongPass!", salt1, hash1))
        assertFalse(crypto.verifyPassword("", salt1, hash1))
    }
}
