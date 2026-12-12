package com.hexachess.threeplayer.ui.screens

import android.bluetooth.BluetoothDevice
import android.net.wifi.p2p.WifiP2pDevice
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexachess.threeplayer.network.BluetoothConnectionManager
import com.hexachess.threeplayer.network.ConnectionState
import com.hexachess.threeplayer.network.WifiDirectConnectionManager
import com.hexachess.threeplayer.ui.theme.*

enum class NetworkProtocol {
    BLUETOOTH,
    WIFI_DIRECT
}

enum class LobbyRole {
    SELECT,
    HOST,
    JOIN
}

@android.annotation.SuppressLint("MissingPermission")
@Composable
fun MultiplayerLobbyScreen(
    bluetoothManager: BluetoothConnectionManager?,
    wifiManager: WifiDirectConnectionManager?,
    isClassical: Boolean = false,
    onStartGame: (isHost: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedProtocol by remember { mutableStateOf(NetworkProtocol.BLUETOOTH) }
    var lobbyRole by remember { mutableStateOf(LobbyRole.SELECT) }

    // Bluetooth states
    val btState by (bluetoothManager?.connectionState?.collectAsState() ?: remember { mutableStateOf(ConnectionState.DISCONNECTED) })
    val btPlayerCount by (bluetoothManager?.connectedPlayerCount?.collectAsState() ?: remember { mutableIntStateOf(0) })

    // Wi-Fi Direct states
    val wifiState by (wifiManager?.connectionState?.collectAsState() ?: remember { mutableStateOf(ConnectionState.DISCONNECTED) })
    val wifiPeers by (wifiManager?.discoveredPeers?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val wifiPlayerCount by (wifiManager?.connectedPlayerCount?.collectAsState() ?: remember { mutableIntStateOf(0) })

    val activeState = if (selectedProtocol == NetworkProtocol.BLUETOOTH) btState else wifiState
    val connectedPlayers = if (selectedProtocol == NetworkProtocol.BLUETOOTH) btPlayerCount else wifiPlayerCount

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HexDarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Top Navigation & Protocol Switcher ──────────────────────
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (lobbyRole != LobbyRole.SELECT) {
                            lobbyRole = LobbyRole.SELECT
                            bluetoothManager?.disconnect()
                            wifiManager?.disconnect()
                        } else {
                            onBack()
                        }
                    }) {
                        Text("←", fontSize = 24.sp, color = Color.White)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Local Multiplayer (P2P)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Protocol Tabs (Bluetooth vs Wi-Fi Direct)
                TabRow(
                    selectedTabIndex = selectedProtocol.ordinal,
                    containerColor = Color(0xFF141923),
                    contentColor = HexDarkPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, HexDarkOutline, RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedProtocol == NetworkProtocol.BLUETOOTH,
                        onClick = {
                            selectedProtocol = NetworkProtocol.BLUETOOTH
                            lobbyRole = LobbyRole.SELECT
                        },
                        text = { Text("Bluetooth RFCOMM", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = selectedProtocol == NetworkProtocol.WIFI_DIRECT,
                        onClick = {
                            selectedProtocol = NetworkProtocol.WIFI_DIRECT
                            lobbyRole = LobbyRole.SELECT
                            wifiManager?.initialize()
                        },
                        text = { Text("Wi-Fi Direct P2P", fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            // ── Main Content Area ───────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (lobbyRole) {
                    LobbyRole.SELECT -> {
                        // Choose Host or Join
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Choose Your Role",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Text(
                                text = "One player hosts the match as White,\nand two players join as Black and Red.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF8B949E),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Host Button Card
                            RoleSelectionCard(
                                title = if (isClassical) "Host 2-Player Match" else "Host 3-Player Match",
                                subtitle = if (isClassical) "Create lobby, play as White, wait for peer" else "Create lobby, play as White, wait for 2 peers",
                                icon = "👑",
                                accent = HexDarkPrimary,
                                onClick = {
                                    lobbyRole = LobbyRole.HOST
                                    if (selectedProtocol == NetworkProtocol.BLUETOOTH) {
                                        bluetoothManager?.startHosting(isClassical)
                                    } else {
                                        wifiManager?.startHosting(isClassical)
                                    }
                                }
                            )

                            // Join Button Card
                            RoleSelectionCard(
                                title = "Join Nearby Match",
                                subtitle = "Scan and connect to a host lobby",
                                icon = "🔗",
                                accent = HexDarkSecondary,
                                onClick = {
                                    lobbyRole = LobbyRole.JOIN
                                    if (selectedProtocol == NetworkProtocol.WIFI_DIRECT) {
                                        wifiManager?.startDiscovery(isClassical)
                                    }
                                }
                            )
                        }
                    }

                    LobbyRole.HOST -> {
                        // Host Waiting Room
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Lobby: Waiting for Players",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Keep this screen open while peers connect",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF8B949E)
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            // Slots Indicator
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                PlayerSlotBadge(label = "Host (You)", color = WhitePlayerColor, status = "Ready", isFilled = true)
                                PlayerSlotBadge(
                                    label = "Player 2",
                                    color = Color(0xFF90A4AE),
                                    status = if (connectedPlayers >= 1) "Connected" else "Waiting...",
                                    isFilled = connectedPlayers >= 1
                                )
                                if (!isClassical) {
                                    PlayerSlotBadge(
                                        label = "Player 3",
                                        color = RedPlayerColor,
                                        status = if (connectedPlayers >= 2) "Connected" else "Waiting...",
                                        isFilled = connectedPlayers >= 2
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(40.dp))

                            // Connection status indicator
                            ConnectionStatusBadge(state = activeState)

                            Spacer(modifier = Modifier.height(32.dp))

                            Button(
                                onClick = {
                                    if (selectedProtocol == NetworkProtocol.BLUETOOTH) {
                                        bluetoothManager?.sendGameStart(isClassical)
                                    } else {
                                        wifiManager?.sendGameStart(isClassical)
                                    }
                                    onStartGame(true)
                                },
                                enabled = connectedPlayers >= 1 || activeState == ConnectionState.CONNECTED,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HexDarkPrimary)
                            ) {
                                Text(
                                    text = if (isClassical) "Launch 2P Match!" else if (connectedPlayers >= 2) "Launch 3P Arena!" else "Start Match (${connectedPlayers + 1}/3 Players)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.Black
                                )
                            }
                        }
                    }

                    LobbyRole.JOIN -> {
                        // Join Scanning View
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nearby Lobbies",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                TextButton(onClick = {
                                    if (selectedProtocol == NetworkProtocol.WIFI_DIRECT) {
                                        wifiManager?.startDiscovery()
                                    }
                                }) {
                                    Text("Refresh", color = HexDarkSecondary)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (selectedProtocol == NetworkProtocol.BLUETOOTH) {
                                val pairedDevices = remember { bluetoothManager?.getPairedDevices() ?: emptyList() }
                                if (pairedDevices.isEmpty()) {
                                    EmptyStateView(
                                        message = "No paired Bluetooth devices found.\nPair with the host device in Android Bluetooth Settings first."
                                    )
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(pairedDevices) { device ->
                                            DeviceItemCard(
                                                name = device.name ?: "Unknown Device",
                                                address = device.address,
                                                onConnect = {
                                                    bluetoothManager?.connectToHost(device)
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (wifiPeers.isEmpty()) {
                                    EmptyStateView(
                                        message = "Searching for nearby Wi-Fi Direct lobbies...\nEnsure Wi-Fi is enabled on all devices."
                                    )
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(wifiPeers) { peer ->
                                            DeviceItemCard(
                                                name = peer.deviceName.ifBlank { "Wi-Fi Direct Peer" },
                                                address = peer.deviceAddress,
                                                onConnect = {
                                                    wifiManager?.connectToPeer(peer)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Footer: Disconnect / Back ───────────────────────────────
            Button(
                onClick = {
                    bluetoothManager?.disconnect()
                    wifiManager?.disconnect()
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF21262D))
            ) {
                Text("Return to Main Menu", color = Color(0xFFC9D1D9))
            }
        }
    }
}

@Composable
private fun RoleSelectionCard(
    title: String,
    subtitle: String,
    icon: String,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141923)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.15f))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, fontSize = 26.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF8B949E)
                )
            }

            Text("›", fontSize = 26.sp, color = accent)
        }
    }
}

@Composable
private fun PlayerSlotBadge(label: String, color: Color, status: String, isFilled: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (isFilled) color.copy(alpha = 0.25f) else Color(0xFF1F2430))
                .border(
                    width = 2.dp,
                    color = if (isFilled) color else Color(0xFF30363D),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isFilled) "✓" else "...",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isFilled) color else Color.Gray
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(text = status, fontSize = 10.sp, color = if (isFilled) HexDarkSecondary else Color.Gray)
    }
}

@Composable
private fun ConnectionStatusBadge(state: ConnectionState) {
    val (text, color) = when (state) {
        ConnectionState.DISCONNECTED -> "Disconnected" to Color.Gray
        ConnectionState.SEARCHING -> "Searching for Peers..." to HexDarkSecondary
        ConnectionState.CONNECTING -> "Connecting..." to HexDarkPrimary
        ConnectionState.HOST_WAITING -> "Lobby Open · Listening for Connections" to HexDarkSecondary
        ConnectionState.CONNECTED -> "Peers Connected!" to Color(0xFF4CAF50)
        ConnectionState.RECONNECTING -> "Reconnecting..." to Color(0xFFFF9800)
        ConnectionState.ERROR -> "Connection Error · Check Permissions" to Color(0xFFF44336)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(text = text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
    }
}

@Composable
private fun DeviceItemCard(name: String, address: String, onConnect: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161B26))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text(text = address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8B949E))
            }
            Button(
                onClick = onConnect,
                colors = ButtonDefaults.buttonColors(containerColor = HexDarkPrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Connect", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EmptyStateView(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF8B949E),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}
