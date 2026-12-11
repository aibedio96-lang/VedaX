package com.example.engine

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class P2pTransferState {
    data object Idle : P2pTransferState()
    data class Advertising(val payloadTitle: String) : P2pTransferState()
    data object Discovering : P2pTransferState()
    data class PeerFound(val endpointId: String, val endpointName: String) : P2pTransferState()
    data class Connected(val endpointId: String, val peerName: String) : P2pTransferState()
    data class TransferSuccess(val summary: String) : P2pTransferState()
    data class Error(val message: String) : P2pTransferState()
}

class NearbyP2pManager(private val context: Context) {

    companion object {
        private const val SERVICE_ID = "com.aistudio.vedax.nearby.ghost.v1"
        private const val MAX_WIRE_PAYLOAD_BYTES = 3 * 1024 * 1024
    }

    private enum class TransferRole {
        IDLE,
        ADVERTISING,
        DISCOVERING
    }

    private val connectionsClient by lazy { Nearby.getConnectionsClient(context.applicationContext) }

    private val _state = MutableStateFlow<P2pTransferState>(P2pTransferState.Idle)
    val state: StateFlow<P2pTransferState> = _state.asStateFlow()

    private val _receivedWirePayload = MutableStateFlow<String?>(null)
    val receivedWirePayload: StateFlow<String?> = _receivedWirePayload.asStateFlow()

    private var currentRole: TransferRole = TransferRole.IDLE
    private var pendingOutgoingPayload: ByteArray? = null
    private var pendingPayloadTitle: String = ""
    private var activeEndpointId: String? = null

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (currentRole != TransferRole.DISCOVERING || endpointId != activeEndpointId) {
                return
            }
            if (payload.type == Payload.Type.BYTES) {
                val bytes = payload.asBytes() ?: return
                if (bytes.isEmpty() || bytes.size > MAX_WIRE_PAYLOAD_BYTES) {
                    _state.value = P2pTransferState.Error("Rejected oversized or empty P2P payload")
                    stopAll(preserveOutcomeState = true)
                    return
                }
                val text = String(bytes, Charsets.UTF_8)
                _receivedWirePayload.value = text
                _state.value = P2pTransferState.TransferSuccess("Received offline Ghost drop")
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.status == PayloadTransferUpdate.Status.SUCCESS &&
                currentRole == TransferRole.ADVERTISING &&
                pendingOutgoingPayload != null
            ) {
                _state.value = P2pTransferState.TransferSuccess("Delivered \"$pendingPayloadTitle\" offline")
                pendingOutgoingPayload = null
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            if (currentRole == TransferRole.IDLE || (activeEndpointId != null && activeEndpointId != endpointId)) {
                connectionsClient.rejectConnection(endpointId)
                return
            }
            activeEndpointId = endpointId
            connectionsClient.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK &&
                currentRole != TransferRole.IDLE &&
                activeEndpointId == endpointId
            ) {
                runCatching { connectionsClient.stopDiscovery() }
                runCatching { connectionsClient.stopAdvertising() }
                _state.value = P2pTransferState.Connected(endpointId, "VedaX Peer")
                if (currentRole == TransferRole.ADVERTISING) {
                    pendingOutgoingPayload?.let { bytes ->
                        connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
                    }
                }
            } else {
                if (activeEndpointId == endpointId) activeEndpointId = null
                _state.value = P2pTransferState.Error("P2P connection declined or timed out")
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (activeEndpointId == endpointId) {
                activeEndpointId = null
                pendingOutgoingPayload = null
            }
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            if (currentRole != TransferRole.DISCOVERING || activeEndpointId != null) return
            _state.value = P2pTransferState.PeerFound(endpointId, info.endpointName)
            connectionsClient.requestConnection("VedaX Receiver", endpointId, connectionLifecycleCallback)
        }

        override fun onEndpointLost(endpointId: String) {
            if (currentRole == TransferRole.DISCOVERING && _state.value is P2pTransferState.PeerFound) {
                _state.value = P2pTransferState.Discovering
            }
        }
    }

    fun startOfflineBroadcast(localEndpointName: String, payloadTitle: String, wireBytes: ByteArray) {
        if (wireBytes.isEmpty() || wireBytes.size > MAX_WIRE_PAYLOAD_BYTES) {
            _state.value = P2pTransferState.Error("Payload exceeds 3 MB P2P limit")
            return
        }
        stopAll()
        currentRole = TransferRole.ADVERTISING
        pendingOutgoingPayload = wireBytes
        pendingPayloadTitle = payloadTitle
        val options = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build()
        connectionsClient.startAdvertising(
            localEndpointName,
            SERVICE_ID,
            connectionLifecycleCallback,
            options
        ).addOnSuccessListener {
            _state.value = P2pTransferState.Advertising(payloadTitle)
        }.addOnFailureListener { err ->
            currentRole = TransferRole.IDLE
            pendingOutgoingPayload = null
            _state.value = P2pTransferState.Error(err.localizedMessage ?: "Nearby advertising unavailable")
        }
    }

    fun startOfflineReceive(localEndpointName: String) {
        stopAll()
        currentRole = TransferRole.DISCOVERING
        val options = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build()
        connectionsClient.startDiscovery(
            SERVICE_ID,
            discoveryCallback,
            options
        ).addOnSuccessListener {
            _state.value = P2pTransferState.Discovering
        }.addOnFailureListener { err ->
            currentRole = TransferRole.IDLE
            _state.value = P2pTransferState.Error(err.localizedMessage ?: "Nearby discovery unavailable")
        }
    }

    fun clearReceivedPayload() {
        _receivedWirePayload.value = null
    }

    fun stopAll(preserveOutcomeState: Boolean = false) {
        runCatching { connectionsClient.stopAdvertising() }
        runCatching { connectionsClient.stopDiscovery() }
        runCatching { connectionsClient.stopAllEndpoints() }
        currentRole = TransferRole.IDLE
        activeEndpointId = null
        pendingOutgoingPayload = null
        if (!preserveOutcomeState) {
            _state.value = P2pTransferState.Idle
        }
    }
}
