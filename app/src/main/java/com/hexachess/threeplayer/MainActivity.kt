package com.hexachess.threeplayer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.hexachess.threeplayer.game.PlayerColor
import com.hexachess.threeplayer.network.BluetoothConnectionManager
import com.hexachess.threeplayer.network.NetworkMessage
import com.hexachess.threeplayer.network.WifiDirectConnectionManager
import com.hexachess.threeplayer.ui.*
import com.hexachess.threeplayer.ui.screens.ClassicGameScreen
import com.hexachess.threeplayer.ui.screens.GameScreen
import com.hexachess.threeplayer.ui.screens.MainMenuScreen
import com.hexachess.threeplayer.ui.screens.MultiplayerLobbyScreen
import com.hexachess.threeplayer.ui.theme.HexaChessTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    private var bluetoothManager: BluetoothConnectionManager? = null
    private var wifiManager: WifiDirectConnectionManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        bluetoothManager = BluetoothConnectionManager(this)
        wifiManager = WifiDirectConnectionManager(this)

        setContent {
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()
            val gameState by viewModel.gameState.collectAsState()
            val classicState by viewModel.classicState.collectAsState()
            val appUiState by viewModel.appUiState.collectAsState()
            val boardTheme by viewModel.boardTheme.collectAsState()
            val isBoardFlipped by viewModel.isBoardFlipped.collectAsState()
            val isMuted by viewModel.isMuted.collectAsState()
            val clockState by viewModel.clockState.collectAsState()
            val suggestedMove by viewModel.suggestedMove.collectAsState()

            HexaChessTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestMultiplePermissions()
                    ) { _ -> }

                    LaunchedEffect(Unit) {
                        val permissionsToRequest = mutableListOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            permissionsToRequest.addAll(
                                listOf(
                                    Manifest.permission.BLUETOOTH_SCAN,
                                    Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.BLUETOOTH_ADVERTISE
                                )
                            )
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionsToRequest.add(Manifest.permission.NEARBY_WIFI_DEVICES)
                        }

                        val ungranted = permissionsToRequest.filter {
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                it
                            ) != PackageManager.PERMISSION_GRANTED
                        }

                        if (ungranted.isNotEmpty()) {
                            permissionLauncher.launch(ungranted.toTypedArray())
                        }
                    }

                    // Observe incoming network moves via thread-safe non-conflating Flow
                    LaunchedEffect(bluetoothManager) {
                        bluetoothManager?.incomingMessagesFlow?.collect { msg ->
                            handleNetworkMessage(msg)
                        }
                    }
                    LaunchedEffect(wifiManager) {
                        wifiManager?.incomingMessagesFlow?.collect { msg ->
                            handleNetworkMessage(msg)
                        }
                    }

                    // Screen routing
                    when (appUiState.currentScreen) {
                        Screen.MAIN_MENU -> {
                            MainMenuScreen(
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = { viewModel.toggleTheme() },
                                onPlayVsAi = { difficulty ->
                                    viewModel.startAiGame(difficulty)
                                },
                                onPassAndPlay = {
                                    viewModel.startLocalPassAndPlay()
                                },
                                onLocalMultiplayer = {
                                    viewModel.showMultiplayerOptions(isClassical = false)
                                },
                                onPlayClassicVsAi = { difficulty, timeControl ->
                                    viewModel.startClassicAiGame(difficulty, timeControl)
                                },
                                onPlayClassicPassAndPlay = { timeControl ->
                                    viewModel.startClassicPassAndPlay(timeControl)
                                },
                                onPlayClassicMultiplayer = {
                                    viewModel.showMultiplayerOptions(isClassical = true)
                                }
                            )
                        }
                        Screen.MULTIPLAYER_LOBBY -> {
                            MultiplayerLobbyScreen(
                                bluetoothManager = bluetoothManager,
                                wifiManager = wifiManager,
                                isClassical = appUiState.isClassicalMultiplayer,
                                onStartGame = { _ ->
                                    if (appUiState.isClassicalMultiplayer) {
                                        viewModel.navigateTo(Screen.CLASSIC_GAME)
                                    } else {
                                        viewModel.navigateTo(Screen.GAME)
                                    }
                                },
                                onBack = {
                                    viewModel.navigateTo(Screen.MAIN_MENU)
                                }
                            )
                        }
                        Screen.GAME -> {
                            GameScreen(
                                gameState = gameState,
                                gameMode = appUiState.gameMode ?: GameMode.VS_AI,
                                onCellTapped = { coord ->
                                    viewModel.onCellTapped(coord)
                                    val lastM = viewModel.gameState.value.lastMove
                                    if (lastM != null) {
                                        bluetoothManager?.sendMove(lastM, "Player")
                                        wifiManager?.sendMove(lastM, "Player")
                                    }
                                },
                                onUndo = { viewModel.undoMove() },
                                onReset = { viewModel.resetGame() },
                                onResign = { viewModel.resignGame() },
                                onBackToMenu = { viewModel.navigateTo(Screen.MAIN_MENU) },
                                isDarkTheme = isDarkTheme
                            )
                        }
                        Screen.CLASSIC_GAME -> {
                            ClassicGameScreen(
                                state = classicState,
                                isVsAi = appUiState.gameMode == GameMode.CLASSIC_VS_AI,
                                clockState = clockState,
                                boardTheme = boardTheme,
                                isBoardFlipped = isBoardFlipped,
                                isMuted = isMuted,
                                suggestedMove = suggestedMove,
                                onSquareTapped = { square ->
                                    viewModel.onClassicSquareTapped(square)
                                    val curState = viewModel.classicState.value
                                    val lastM = curState.lastMove
                                    if (lastM != null) {
                                        bluetoothManager?.sendClassicMove(lastM, curState.toFen(), clockState.whiteTimeMs, clockState.blackTimeMs)
                                        wifiManager?.sendClassicMove(lastM, curState.toFen(), clockState.whiteTimeMs, clockState.blackTimeMs)
                                    }
                                },
                                onResolvePromotion = { promoType ->
                                    viewModel.resolvePromotion(promoType)
                                },
                                onCancelPromotion = { viewModel.cancelPromotion() },
                                onToggleBoardFlip = { viewModel.toggleBoardFlip() },
                                onSelectBoardTheme = { theme -> viewModel.setBoardTheme(theme) },
                                onToggleMute = { viewModel.toggleMute() },
                                onRequestHint = { viewModel.requestHint() },
                                onImportFen = { fen -> viewModel.loadCustomFen(fen) },
                                onUndo = { viewModel.undoClassicMove() },
                                onReset = { viewModel.resetClassicGame() },
                                onResign = { viewModel.resignClassicGame() },
                                onBackToMenu = { viewModel.navigateTo(Screen.MAIN_MENU) },
                                isDarkTheme = isDarkTheme
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleNetworkMessage(msg: NetworkMessage) {
        when (msg) {
            is NetworkMessage.MoveMessage -> {
                viewModel.onNetworkMoveReceived(msg.move)
                bluetoothManager?.sendAck(msg.seqNum, "", "Local")
                wifiManager?.sendAck(msg.seqNum, "", "Local")
            }
            is NetworkMessage.ClassicMoveMessage -> {
                viewModel.onNetworkClassicMoveReceived(msg.fen, msg.whiteTimeMs, msg.blackTimeMs)
                bluetoothManager?.sendAck(msg.seqNum, msg.fen, "Local")
                wifiManager?.sendAck(msg.seqNum, msg.fen, "Local")
            }
            is NetworkMessage.AckMessage -> {
                val localFen = viewModel.classicState.value.toFen()
                if (msg.fen.isNotEmpty() && localFen != msg.fen) {
                    bluetoothManager?.sendStateReconciliation(localFen, emptyList(), 1)
                    wifiManager?.sendStateReconciliation(localFen, emptyList(), 1)
                }
            }
            is NetworkMessage.StateReconciliation -> {
                if (msg.fen.isNotEmpty()) {
                    viewModel.loadCustomFen(msg.fen)
                }
            }
            is NetworkMessage.JoinResponse -> {
                if (msg.accepted && msg.assignedColor != null) {
                    val assignedColor = try {
                        PlayerColor.valueOf(msg.assignedColor)
                    } catch (_: Exception) {
                        PlayerColor.BLACK
                    }
                    viewModel.setLocalPlayerColor(assignedColor)
                }
            }
            is NetworkMessage.GameStart -> {
                if (msg.isClassical || viewModel.appUiState.value.isClassicalMultiplayer) {
                    viewModel.navigateTo(Screen.CLASSIC_GAME)
                } else {
                    viewModel.navigateTo(Screen.GAME)
                }
            }
            else -> {}
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bluetoothManager?.destroy()
        wifiManager?.destroy()
    }
}
