package com.hexachess.threeplayer.network

import com.hexachess.threeplayer.game.Move
import kotlinx.serialization.Serializable

/**
 * Connection states for both Bluetooth & Wi-Fi Direct networking.
 * Enhanced with RECONNECTING state for auto-reconnection without losing board state.
 */
enum class ConnectionState {
    DISCONNECTED,
    SEARCHING,
    CONNECTING,
    HOST_WAITING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

/**
 * Unified network message types for P2P communication across 2-Player Classical and 3-Player Hex games.
 * Supports sequence numbering, optimistic UI ACKs, heartbeats, and state reconciliation.
 */
@Serializable
sealed class NetworkMessage {
    /** Join response from host */
    @Serializable
    data class JoinResponse(
        val accepted: Boolean,
        val assignedColor: String? = null,
        val reason: String? = null
    ) : NetworkMessage()

    /** Game start signal from host */
    @Serializable
    data class GameStart(
        val players: Map<String, String>, // name -> color
        val hostStarts: Boolean = true,
        val isClassical: Boolean = false
    ) : NetworkMessage()

    /** A player made a 3-player hex move */
    @Serializable
    data class MoveMessage(
        val move: Move,
        val senderName: String,
        val seqNum: Long = 0L,
        val timestamp: Long = System.currentTimeMillis()
    ) : NetworkMessage()

    /** A player made a 2-player classical move */
    @Serializable
    data class ClassicMoveMessage(
        val moveNotation: String,
        val fen: String,
        val whiteTimeMs: Long,
        val blackTimeMs: Long,
        val seqNum: Long = 0L,
        val timestamp: Long = System.currentTimeMillis()
    ) : NetworkMessage()

    /** Reliable Acknowledgment (ACK) for optimistic UI move reconciliation */
    @Serializable
    data class AckMessage(
        val seqNum: Long,
        val fen: String,
        val sender: String
    ) : NetworkMessage()

    /** Heartbeat / ping packet for connection drop detection & auto-reconnect */
    @Serializable
    data class HeartbeatMessage(
        val timestamp: Long = System.currentTimeMillis(),
        val sender: String = ""
    ) : NetworkMessage()

    /** State synchronization / reconciliation for error recovery */
    @Serializable
    data class StateReconciliation(
        val fen: String,
        val moveHistoryNotations: List<String> = emptyList(),
        val turnNumber: Int = 1
    ) : NetworkMessage()

    /** Draw offer */
    @Serializable
    data class DrawOffer(val sender: String) : NetworkMessage()

    /** Draw response */
    @Serializable
    data class DrawResponse(val accepted: Boolean) : NetworkMessage()

    /** Rematch request */
    @Serializable
    data class RematchRequest(val sender: String) : NetworkMessage()

    /** Rematch response */
    @Serializable
    data class RematchResponse(val accepted: Boolean) : NetworkMessage()

    /** Resign notification */
    @Serializable
    data class ResignNotification(val resigningPlayer: String) : NetworkMessage()

    /** Player disconnected */
    @Serializable
    data class PlayerDisconnected(val playerName: String) : NetworkMessage()

    /** Lobby discovery / join request */
    @Serializable
    data class LobbyInfo(
        val hostName: String,
        val gameId: String,
        val currentPlayers: Int,
        val maxPlayers: Int = 3
    ) : NetworkMessage()

    /** Player connected notification */
    @Serializable
    data class PlayerConnected(
        val playerName: String,
        val assignedColor: String
    ) : NetworkMessage()

    /** State sync request/response for error recovery (legacy) */
    @Serializable
    data class StateSync(
        val moveHistory: List<Move>,
        val turnNumber: Int
    ) : NetworkMessage()

    /** Heartbeat / keep-alive (legacy object support) */
    @Serializable
    data object Heartbeat : NetworkMessage()
}

/**
 * Represents a discovered P2P lobby.
 */
data class DiscoveredLobby(
    val hostName: String,
    val gameId: String,
    val currentPlayers: Int,
    val connectionInfo: Any? = null // BluetoothDevice or WifiP2pDevice
)
