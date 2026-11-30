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
    }

    private val connectionsClient by lazy { Nearby.getConnectionsClient(context.applicationContext) }

    private val _state = MutableStateFlow<P2pTransferState>(P2pTransferState.Idle)
    val state: StateFlow<P2pTransferState> = _state.asStateFlow()

    private val _receivedWirePayload = MutableStateFlow<String?>(null)
    val receivedWirePayload: StateFlow<String?> = _receivedWirePayload.asStateFlow()

    private var pendingOutgoingPayload: ByteArray? = null
    private var pendingPayloadTitle: String = ""
    private var activeEndpointId: String? = null

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                val bytes = payload.asBytes() ?: return
                val text = String(bytes, Charsets.UTF_8)
                _receivedWirePayload.value = text
                _state.value = P2pTransferState.TransferSuccess("Received offline Ghost drop")
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.status == PayloadTransferUpdate.Status.SUCCESS && pendingOutgoingPayload != null) {
                _state.value = P2pTransferState.TransferSuccess("Delivered \"$pendingPayloadTitle\" offline")
                pendingOutgoingPayload = null
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            connectionsClient.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                activeEndpointId = endpointId
                _state.value = P2pTransferState.Connected(endpointId, "VedaX Peer")
                pendingOutgoingPayload?.let { bytes ->
                    connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
                }
            } else {
                _state.value = P2pTransferState.Error("P2P connection declined or timed out")
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (activeEndpointId == endpointId) activeEndpointId = null
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            _state.value = P2pTransferState.PeerFound(endpointId, info.endpointName)
            connectionsClient.requestConnection("VedaX Receiver", endpointId, connectionLifecycleCallback)
        }

        override fun onEndpointLost(endpointId: String) {
            if (_state.value is P2pTransferState.PeerFound) {
                _state.value = P2pTransferState.Discovering
            }
        }
    }

    fun startOfflineBroadcast(localEndpointName: String, payloadTitle: String, wireBytes: ByteArray) {
        stopAll()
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
            _state.value = P2pTransferState.Error(err.localizedMessage ?: "Nearby advertising unavailable")
        }
    }

    fun startOfflineReceive(localEndpointName: String) {
        stopAll()
        val options = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build()
        connectionsClient.startDiscovery(
            SERVICE_ID,
            discoveryCallback,
            options
        ).addOnSuccessListener {
            _state.value = P2pTransferState.Discovering
        }.addOnFailureListener { err ->
            _state.value = P2pTransferState.Error(err.localizedMessage ?: "Nearby discovery unavailable")
        }
    }

    fun clearReceivedPayload() {
        _receivedWirePayload.value = null
    }

    fun stopAll() {
        runCatching { connectionsClient.stopAdvertising() }
        runCatching { connectionsClient.stopDiscovery() }
        runCatching { connectionsClient.stopAllEndpoints() }
        activeEndpointId = null
        pendingOutgoingPayload = null
        _state.value = P2pTransferState.Idle
    }
}
