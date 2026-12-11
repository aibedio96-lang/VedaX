package com.example.services

import android.nfc.cardemulation.HostApduService
import android.os.Bundle

/**
 * ISO 7816-4 Host-Based Card Emulation service serving the active VedaX Persona
 * signed handshake payload over NFC tap.
 */
class VedaXHostApduService : HostApduService() {

    companion object {
        // 00 A4 04 00 07 F0 56 45 44 41 58 01 ("VEDAX\x01")
        private val SELECT_APDU_HEADER = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00)
        private val VEDAX_AID = byteArrayOf(
            0xF0.toByte(), 0x56, 0x45, 0x44, 0x41, 0x58, 0x01
        )
        private val STATUS_SUCCESS = byteArrayOf(0x90.toByte(), 0x00)
        private val STATUS_FAILED = byteArrayOf(0x6F, 0x00)
        private val STATUS_CONDITIONS_NOT_SATISFIED = byteArrayOf(0x69, 0x85.toByte())
        private val STATUS_INS_NOT_SUPPORTED = byteArrayOf(0x6D, 0x00)
        private const val INS_READ_BINARY = 0xB0.toByte()
    }

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null || commandApdu.size < 4) {
            return STATUS_FAILED
        }

        // Check SELECT AID
        if (commandApdu.size >= 12 &&
            commandApdu[0] == SELECT_APDU_HEADER[0] &&
            commandApdu[1] == SELECT_APDU_HEADER[1] &&
            commandApdu[2] == SELECT_APDU_HEADER[2] &&
            commandApdu[3] == SELECT_APDU_HEADER[3]
        ) {
            val aidLen = commandApdu[4].toInt() and 0xFF
            if (commandApdu.size >= 5 + aidLen) {
                val receivedAid = commandApdu.copyOfRange(5, 5 + aidLen)
                if (receivedAid.contentEquals(VEDAX_AID)) {
                    val payload = NfcPayloadBridge.getActiveBroadcastPayloadOrNull()
                        ?: return STATUS_CONDITIONS_NOT_SATISFIED
                    NfcPayloadBridge.notifyTapServed()
                    val chunk = payload.copyOfRange(0, minOf(payload.size, 220))
                    return chunk + STATUS_SUCCESS
                }
            }
            return STATUS_FAILED
        }

        // Support chunked READ BINARY (00 B0 P1 P2 Le) for larger signed envelopes
        if (commandApdu[1] == INS_READ_BINARY) {
            val payload = NfcPayloadBridge.getActiveBroadcastPayloadOrNull()
                ?: return STATUS_CONDITIONS_NOT_SATISFIED
            val offset = ((commandApdu[2].toInt() and 0x7F) shl 8) or (commandApdu[3].toInt() and 0xFF)
            if (offset >= payload.size) {
                return STATUS_SUCCESS
            }
            val end = minOf(payload.size, offset + 220)
            val chunk = payload.copyOfRange(offset, end)
            return chunk + STATUS_SUCCESS
        }

        return STATUS_INS_NOT_SUPPORTED
    }

    override fun onDeactivated(reason: Int) {
        // No transient secrets kept outside active bridge
    }
}
