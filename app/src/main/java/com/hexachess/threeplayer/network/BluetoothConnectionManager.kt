package com.hexachess.threeplayer.network

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.hexachess.threeplayer.game.Move
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages Bluetooth RFCOMM connections for 3-player local multiplayer and 2-player classical.
 * Enhanced with:
 * - Dynamic required client handling for 2-Player Classical vs 3-Player Hex lobbies.
 * - Explicit GameStart broadcasting when host launches match.
 * - Thread-safe, non-conflating SharedFlow message queuing.
 * - Heartbeat/ping mechanism for early drop detection & auto-reconnect.
 * - Sequence numbering & ACK reconciliation.
 */
@SuppressLint("MissingPermission")
class BluetoothConnectionManager(context: Context) : MultiplayerTransport {

    companion object {
        private const val SERVICE_NAME = "HexaChess3P"
        private val SERVICE_UUID: UUID = UUID.fromString("a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        private const val TAG = "BTConnectionManager"
        private const val HEARTBEAT_INTERVAL_MS = 2500L
        private const val HEARTBEAT_TIMEOUT_MS = 7500L
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val nextSeqNum = AtomicLong(1L)
    @Volatile private var lastHeartbeatReceivedTimestamp: Long = System.currentTimeMillis()
    private var heartbeatJob: Job? = null

    private var serverSocket: BluetoothServerSocket? = null
    private val connectedSockets = mutableListOf<BluetoothSocket>()
    private val writers = mutableListOf<PrintWriter>()

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _messageQueue = MutableSharedFlow<NetworkMessage>(
        extraBufferCapacity = 128,
        onBufferOverflow = BufferOverflow.SUSPEND
    )
    override val incomingMessagesFlow: Flow<NetworkMessage> = _messageQueue.asSharedFlow()

    private val _receivedMessages = MutableStateFlow<NetworkMessage?>(null)
    override val incomingMessages: StateFlow<NetworkMessage?> = _receivedMessages.asStateFlow()
    val receivedMessages: StateFlow<NetworkMessage?> = _receivedMessages.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDevice>> = _discoveredDevices.asStateFlow()

    private val _connectedPlayerCount = MutableStateFlow(0)
    val connectedPlayerCount: StateFlow<Int> = _connectedPlayerCount.asStateFlow()

    /** Check if Bluetooth is available and enabled */
    fun isBluetoothAvailable(): Boolean = bluetoothAdapter?.isEnabled == true

    // ── Host Mode ───────────────────────────────────────────────

    fun startHosting(isClassical: Boolean = false) {
        if (bluetoothAdapter == null) {
            _connectionState.value = ConnectionState.ERROR
            return
        }

        _connectionState.value = ConnectionState.HOST_WAITING
        scope.launch {
            try {
                serverSocket = bluetoothAdapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                val requiredClients = if (isClassical) 1 else 2

                while (isActive && connectedSockets.size < requiredClients) {
                    val socket = serverSocket?.accept() ?: break
                    connectedSockets.add(socket)
                    val writer = PrintWriter(socket.outputStream, true)
                    writers.add(writer)

                    val index = connectedSockets.size - 1
                    startListening(socket, "Player${index + 2}")

                    _connectedPlayerCount.value = connectedSockets.size

                    val colorName = if (isClassical) "BLACK" else if (index == 0) "BLACK" else "RED"
                    val response = NetworkMessage.JoinResponse(accepted = true, assignedColor = colorName)
                    writer.println(json.encodeToString<NetworkMessage>(response))

                    if (connectedSockets.size >= requiredClients) {
                        _connectionState.value = ConnectionState.CONNECTED
                        startHeartbeatMonitor()
                        break
                    }
                }

            } catch (e: Exception) {
                if (_connectionState.value != ConnectionState.DISCONNECTED) {
                    _connectionState.value = ConnectionState.ERROR
                }
            }
        }
    }

    override fun sendGameStart(isClassical: Boolean) {
        val playersMap = if (isClassical) {
            mapOf("Host" to "WHITE", "Player2" to "BLACK")
        } else {
            mapOf("Host" to "WHITE", "Player2" to "BLACK", "Player3" to "RED")
        }
        broadcast(NetworkMessage.GameStart(players = playersMap, hostStarts = true, isClassical = isClassical))
    }

    // ── Client Mode ─────────────────────────────────────────────

    fun connectToHost(device: BluetoothDevice) {
        _connectionState.value = ConnectionState.CONNECTING

        scope.launch {
            try {
                val socket = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                socket.connect()

                connectedSockets.add(socket)
                val writer = PrintWriter(socket.outputStream, true)
                writers.add(writer)

                startListening(socket, "Host")

                _connectionState.value = ConnectionState.CONNECTED
                _connectedPlayerCount.value = 1
                startHeartbeatMonitor()

            } catch (e: Exception) {
                _connectionState.value = ConnectionState.ERROR
            }
        }
    }

    fun getPairedDevices(): List<BluetoothDevice> {
        return bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
    }

    // ── Heartbeat & Auto-Reconnect ────────────────────────────────

    private fun startHeartbeatMonitor() {
        heartbeatJob?.cancel()
        lastHeartbeatReceivedTimestamp = System.currentTimeMillis()

        heartbeatJob = scope.launch {
            while (isActive && _connectionState.value == ConnectionState.CONNECTED) {
                delay(HEARTBEAT_INTERVAL_MS)
                broadcast(NetworkMessage.HeartbeatMessage(sender = "Self"))

                val elapsedSinceLast = System.currentTimeMillis() - lastHeartbeatReceivedTimestamp
                if (elapsedSinceLast > HEARTBEAT_TIMEOUT_MS && connectedSockets.isNotEmpty()) {
                    _connectionState.value = ConnectionState.RECONNECTING
                    delay(1500L)
                    if (connectedSockets.any { it.isConnected }) {
                        _connectionState.value = ConnectionState.CONNECTED
                        lastHeartbeatReceivedTimestamp = System.currentTimeMillis()
                    }
                }
            }
        }
    }

    // ── Messaging & ACK ──────────────────────────────────────────

    fun sendMove(move: Move, senderName: String) {
        val seq = nextSeqNum.getAndIncrement()
        val message = NetworkMessage.MoveMessage(move = move, senderName = senderName, seqNum = seq)
        broadcast(message)
    }

    override fun sendClassicMove(move: com.hexachess.threeplayer.classic.ClassicMove, fen: String, whiteMs: Long, blackMs: Long) {
        val seq = nextSeqNum.getAndIncrement()
        val message = NetworkMessage.ClassicMoveMessage(
            moveNotation = move.notation,
            fen = fen,
            whiteTimeMs = whiteMs,
            blackTimeMs = blackMs,
            seqNum = seq
        )
        broadcast(message)
    }

    override fun sendAck(seqNum: Long, fen: String, sender: String) {
        broadcast(NetworkMessage.AckMessage(seqNum = seqNum, fen = fen, sender = sender))
    }

    override fun sendStateReconciliation(fen: String, moveHistory: List<String>, turnNumber: Int) {
        broadcast(NetworkMessage.StateReconciliation(fen = fen, moveHistoryNotations = moveHistory, turnNumber = turnNumber))
    }

    override fun sendDrawOffer() {
        broadcast(NetworkMessage.DrawOffer("Opponent"))
    }

    override fun sendDrawResponse(accepted: Boolean) {
        broadcast(NetworkMessage.DrawResponse(accepted))
    }

    override fun sendResign() {
        broadcast(NetworkMessage.ResignNotification("Opponent"))
    }

    override fun sendRematchRequest() {
        broadcast(NetworkMessage.RematchRequest("Opponent"))
    }

    override fun sendRematchResponse(accepted: Boolean) {
        broadcast(NetworkMessage.RematchResponse(accepted))
    }

    private fun broadcast(message: NetworkMessage) {
        val jsonStr = json.encodeToString<NetworkMessage>(message)
        scope.launch {
            writers.forEach { writer ->
                try {
                    writer.println(jsonStr)
                } catch (_: Exception) {}
            }
        }
    }

    private fun startListening(socket: BluetoothSocket, senderLabel: String) {
        scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.inputStream))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    try {
                        val message = json.decodeFromString<NetworkMessage>(line)
                        lastHeartbeatReceivedTimestamp = System.currentTimeMillis()

                        _receivedMessages.value = message
                        _messageQueue.emit(message)

                        if (serverSocket != null && (message is NetworkMessage.MoveMessage || message is NetworkMessage.ClassicMoveMessage)) {
                            relayToOthers(socket, line)
                        }
                    } catch (_: Exception) {}
                }
            } catch (e: Exception) {
                handleDisconnection(socket, senderLabel)
            }
        }
    }

    private fun relayToOthers(senderSocket: BluetoothSocket, jsonStr: String) {
        connectedSockets.forEachIndexed { index, socket ->
            if (socket != senderSocket) {
                try {
                    writers[index].println(jsonStr)
                } catch (_: Exception) {}
            }
        }
    }

    private fun handleDisconnection(socket: BluetoothSocket, label: String) {
        val index = connectedSockets.indexOf(socket)
        if (index >= 0) {
            connectedSockets.removeAt(index)
            if (index < writers.size) writers.removeAt(index)
        }
        _connectedPlayerCount.value = connectedSockets.size

        scope.launch {
            val discMsg = NetworkMessage.PlayerDisconnected(playerName = label)
            _receivedMessages.value = discMsg
            _messageQueue.emit(discMsg)
        }

        if (connectedSockets.isEmpty()) {
            _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

    // ── Cleanup ─────────────────────────────────────────────────

    override fun disconnect() {
        heartbeatJob?.cancel()
        _connectionState.value = ConnectionState.DISCONNECTED
        scope.launch {
            try {
                serverSocket?.close()
                connectedSockets.forEach { it.close() }
            } catch (_: Exception) {}
            connectedSockets.clear()
            writers.clear()
            _connectedPlayerCount.value = 0
        }
    }

    fun destroy() {
        disconnect()
        scope.cancel()
    }
}
