package com.hexachess.threeplayer.network

import com.hexachess.threeplayer.classic.ClassicMove
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Modular transport interface decoupling game state sync from RFCOMM/Wi-Fi connection layers.
 */
interface MultiplayerTransport {
    val connectionState: StateFlow<ConnectionState>
    val incomingMessages: StateFlow<NetworkMessage?>
    val incomingMessagesFlow: Flow<NetworkMessage>

    fun sendGameStart(isClassical: Boolean = false)
    fun sendClassicMove(move: ClassicMove, fen: String, whiteMs: Long, blackMs: Long)
    fun sendAck(seqNum: Long, fen: String, sender: String)
    fun sendStateReconciliation(fen: String, moveHistory: List<String>, turnNumber: Int)
    fun sendDrawOffer()
    fun sendDrawResponse(accepted: Boolean)
    fun sendResign()
    fun sendRematchRequest()
    fun sendRematchResponse(accepted: Boolean)
    fun disconnect()
}
