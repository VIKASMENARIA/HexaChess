package com.hexachess.threeplayer.network

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import com.hexachess.threeplayer.game.Move
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages Wi-Fi Direct (P2P) connections for 3-player local multiplayer and 2-player classical.
 * Enhanced with:
 * - Dynamic required client handling for 2-Player Classical vs 3-Player Hex lobbies.
 * - Explicit GameStart broadcasting when host launches match.
 * - Thread-safe, non-conflating SharedFlow message queuing.
 * - Heartbeat/ping mechanism for early drop detection & auto-reconnect.
 * - Sequence numbering & ACK reconciliation.
 */
@SuppressLint("MissingPermission")
class WifiDirectConnectionManager(private val context: Context) : MultiplayerTransport {

    companion object {
        private const val GAME_PORT = 8765
        private const val TAG = "WifiDirectManager"
        private const val HEARTBEAT_INTERVAL_MS = 2500L
        private const val HEARTBEAT_TIMEOUT_MS = 7500L
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var wifiP2pManager: WifiP2pManager? = null
    private var channel: WifiP2pManager.Channel? = null
    private var receiver: BroadcastReceiver? = null

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val nextSeqNum = AtomicLong(1L)
    @Volatile private var lastHeartbeatReceivedTimestamp: Long = System.currentTimeMillis()
    private var heartbeatJob: Job? = null

    private var serverSocket: ServerSocket? = null
    private val clientSockets = mutableListOf<Socket>()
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

    private val _discoveredPeers = MutableStateFlow<List<WifiP2pDevice>>(emptyList())
    val discoveredPeers: StateFlow<List<WifiP2pDevice>> = _discoveredPeers.asStateFlow()

    private val _connectedPlayerCount = MutableStateFlow(0)
    val connectedPlayerCount: StateFlow<Int> = _connectedPlayerCount.asStateFlow()

    private var isGroupOwner = false
    private var isClassicalMode = false

    // ── Initialization ──────────────────────────────────────────

    fun initialize() {
        wifiP2pManager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
        channel = wifiP2pManager?.initialize(context, context.mainLooper, null)

        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                        val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                        if (state != WifiP2pManager.WIFI_P2P_STATE_ENABLED) {
                            _connectionState.value = ConnectionState.ERROR
                        }
                    }
                    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                        requestPeers()
                    }
                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                        wifiP2pManager?.requestConnectionInfo(channel) { info: WifiP2pInfo? ->
                            if (info != null && info.groupFormed) {
                                isGroupOwner = info.isGroupOwner
                                if (isGroupOwner) {
                                    startTcpServer(isClassical = isClassicalMode)
                                } else {
                                    val hostAddress = info.groupOwnerAddress?.hostAddress ?: return@requestConnectionInfo
                                    connectTcpClient(hostAddress)
                                }
                            }
                        }
                    }
                }
            }
        }

        val intentFilter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }
        context.registerReceiver(receiver, intentFilter)
    }

    // ── Discovery ───────────────────────────────────────────────

    fun startDiscovery(isClassical: Boolean = false) {
        this.isClassicalMode = isClassical
        _connectionState.value = ConnectionState.SEARCHING
        wifiP2pManager?.discoverPeers(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {}
            override fun onFailure(reason: Int) {
                _connectionState.value = ConnectionState.ERROR
            }
        })
    }

    private fun requestPeers() {
        wifiP2pManager?.requestPeers(channel) { peerList ->
            _discoveredPeers.value = peerList?.deviceList?.toList() ?: emptyList()
        }
    }

    fun connectToPeer(device: WifiP2pDevice) {
        val config = WifiP2pConfig().apply {
            deviceAddress = device.deviceAddress
        }
        _connectionState.value = ConnectionState.CONNECTING

        wifiP2pManager?.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {}
            override fun onFailure(reason: Int) {
                _connectionState.value = ConnectionState.ERROR
            }
        })
    }

    // ── TCP Server (Group Owner / Host) ─────────────────────────

    fun startHosting(isClassical: Boolean = false) {
        this.isClassicalMode = isClassical
        startDiscovery(isClassical)
    }

    private fun startTcpServer(isClassical: Boolean) {
        scope.launch {
            try {
                if (serverSocket == null || serverSocket?.isClosed == true) {
                    serverSocket = ServerSocket(GAME_PORT)
                }
                _connectionState.value = ConnectionState.HOST_WAITING
                val requiredClients = if (isClassical) 1 else 2

                while (isActive && clientSockets.size < requiredClients) {
                    val client = serverSocket?.accept() ?: break
                    clientSockets.add(client)
                    val writer = PrintWriter(client.getOutputStream(), true)
                    writers.add(writer)

                    val index = clientSockets.size - 1
                    startTcpListening(client, "Player${index + 2}")
                    _connectedPlayerCount.value = clientSockets.size

                    val colorName = if (isClassical) "BLACK" else if (index == 0) "BLACK" else "RED"
                    val response = NetworkMessage.JoinResponse(accepted = true, assignedColor = colorName)
                    writer.println(json.encodeToString<NetworkMessage>(response))

                    if (clientSockets.size >= requiredClients) {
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
        broadcastTcp(NetworkMessage.GameStart(players = playersMap, hostStarts = true, isClassical = isClassical))
    }

    // ── TCP Client (Joiner) ─────────────────────────────────────

    private fun connectTcpClient(hostAddress: String) {
        scope.launch {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(hostAddress, GAME_PORT), 10000)
                clientSockets.add(socket)
                val writer = PrintWriter(socket.getOutputStream(), true)
                writers.add(writer)

                startTcpListening(socket, "Host")

                _connectionState.value = ConnectionState.CONNECTED
                _connectedPlayerCount.value = 1
                startHeartbeatMonitor()

            } catch (e: Exception) {
                _connectionState.value = ConnectionState.ERROR
            }
        }
    }

    // ── Heartbeat & Auto-Reconnect ────────────────────────────────

    private fun startHeartbeatMonitor() {
        heartbeatJob?.cancel()
        lastHeartbeatReceivedTimestamp = System.currentTimeMillis()

        heartbeatJob = scope.launch {
            while (isActive && _connectionState.value == ConnectionState.CONNECTED) {
                delay(HEARTBEAT_INTERVAL_MS)
                broadcastTcp(NetworkMessage.HeartbeatMessage(sender = "Self"))

                val elapsed = System.currentTimeMillis() - lastHeartbeatReceivedTimestamp
                if (elapsed > HEARTBEAT_TIMEOUT_MS && clientSockets.isNotEmpty()) {
                    _connectionState.value = ConnectionState.RECONNECTING
                    delay(1500L)
                    if (clientSockets.any { it.isConnected }) {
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
        broadcastTcp(message)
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
        broadcastTcp(message)
    }

    override fun sendAck(seqNum: Long, fen: String, sender: String) {
        broadcastTcp(NetworkMessage.AckMessage(seqNum = seqNum, fen = fen, sender = sender))
    }

    override fun sendStateReconciliation(fen: String, moveHistory: List<String>, turnNumber: Int) {
        broadcastTcp(NetworkMessage.StateReconciliation(fen = fen, moveHistoryNotations = moveHistory, turnNumber = turnNumber))
    }

    override fun sendDrawOffer() {
        broadcastTcp(NetworkMessage.DrawOffer("Opponent"))
    }

    override fun sendDrawResponse(accepted: Boolean) {
        broadcastTcp(NetworkMessage.DrawResponse(accepted))
    }

    override fun sendResign() {
        broadcastTcp(NetworkMessage.ResignNotification("Opponent"))
    }

    override fun sendRematchRequest() {
        broadcastTcp(NetworkMessage.RematchRequest("Opponent"))
    }

    override fun sendRematchResponse(accepted: Boolean) {
        broadcastTcp(NetworkMessage.RematchResponse(accepted))
    }

    private fun broadcastTcp(message: NetworkMessage) {
        val jsonStr = json.encodeToString<NetworkMessage>(message)
        scope.launch {
            writers.forEach { writer ->
                try {
                    writer.println(jsonStr)
                } catch (_: Exception) {}
            }
        }
    }

    private fun startTcpListening(socket: Socket, senderLabel: String) {
        scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    try {
                        val message = json.decodeFromString<NetworkMessage>(line)
                        lastHeartbeatReceivedTimestamp = System.currentTimeMillis()

                        _receivedMessages.value = message
                        _messageQueue.emit(message)

                        if (isGroupOwner && (message is NetworkMessage.MoveMessage || message is NetworkMessage.ClassicMoveMessage)) {
                            relayToOthers(socket, line)
                        }
                    } catch (_: Exception) {}
                }
            } catch (e: Exception) {
                handleDisconnection(socket, senderLabel)
            }
        }
    }

    private fun relayToOthers(senderSocket: Socket, jsonStr: String) {
        clientSockets.forEachIndexed { index, socket ->
            if (socket != senderSocket) {
                try {
                    writers[index].println(jsonStr)
                } catch (_: Exception) {}
            }
        }
    }

    private fun handleDisconnection(socket: Socket, label: String) {
        val index = clientSockets.indexOf(socket)
        if (index >= 0) {
            clientSockets.removeAt(index)
            if (index < writers.size) writers.removeAt(index)
        }
        _connectedPlayerCount.value = clientSockets.size

        scope.launch {
            val discMsg = NetworkMessage.PlayerDisconnected(playerName = label)
            _receivedMessages.value = discMsg
            _messageQueue.emit(discMsg)
        }

        if (clientSockets.isEmpty()) {
            _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

    // ── Cleanup ─────────────────────────────────────────────────

    override fun disconnect() {
        heartbeatJob?.cancel()
        _connectionState.value = ConnectionState.DISCONNECTED
        wifiP2pManager?.removeGroup(channel, null)
        scope.launch {
            try {
                serverSocket?.close()
                clientSockets.forEach { it.close() }
            } catch (_: Exception) {}
            clientSockets.clear()
            writers.clear()
            _connectedPlayerCount.value = 0
        }
    }

    fun destroy() {
        disconnect()
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Exception) {}
        scope.cancel()
    }
}
