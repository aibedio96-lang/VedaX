package com.example

import com.example.crypto.KeystoreCryptoManager
import com.example.engine.OcrRedactionEngine
import com.example.engine.SanitizerEngine
import com.example.engine.SensitivePiiCategory
import com.example.services.ClipboardShieldController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun `clipboard classifier identifies otp and wallet addresses`() {
        assertEquals("One-Time Passcode (OTP)", ClipboardShieldController.classifySensitiveClipboardText("482910"))
        assertEquals(
            "Crypto Wallet Address",
            ClipboardShieldController.classifySensitiveClipboardText("0x742d35Cc6634C0532925a3b844Bc454e4438f44e")
        )
    }
}
