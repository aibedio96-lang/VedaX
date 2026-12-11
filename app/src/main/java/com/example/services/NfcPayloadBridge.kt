package com.example.services

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicReference

/**
 * Shared in-memory bridge between VedaXViewModel and VedaXHostApduService
 * so HCE tap responses always mirror the user's current field toggles in <1ms.
 */
object NfcPayloadBridge {
    private val emptyPayload = ByteArray(0)
    private val activePayloadBytes = AtomicReference<ByteArray>(emptyPayload)

    private val _isBroadcasting = MutableStateFlow(false)
    val isBroadcasting: StateFlow<Boolean> = _isBroadcasting.asStateFlow()

    private val _lastTapTimestamp = MutableStateFlow<Long?>(null)
    val lastTapTimestamp: StateFlow<Long?> = _lastTapTimestamp.asStateFlow()

    private val _activePersonaLabel = MutableStateFlow("Work")
    val activePersonaLabel: StateFlow<String> = _activePersonaLabel.asStateFlow()

    fun updateActivePayload(personaName: String, payloadJsonOrVCard: String) {
        _activePersonaLabel.value = personaName
        activePayloadBytes.set(payloadJsonOrVCard.toByteArray(Charsets.UTF_8))
    }

    fun setBroadcasting(enabled: Boolean) {
        _isBroadcasting.value = enabled
        if (!enabled) {
            clearPayload()
        }
    }

    fun clearPayload() {
        activePayloadBytes.set(emptyPayload)
    }

    /**
     * Returns the persona handshake bytes only while NFC HCE broadcasting is explicitly armed.
     */
    fun getActiveBroadcastPayloadOrNull(): ByteArray? {
        if (!_isBroadcasting.value) return null
        val bytes = activePayloadBytes.get()
        return if (bytes.isNotEmpty()) bytes else null
    }

    fun notifyTapServed() {
        _lastTapTimestamp.value = System.currentTimeMillis()
    }
}
