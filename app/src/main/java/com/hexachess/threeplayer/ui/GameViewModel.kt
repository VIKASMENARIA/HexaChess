package com.hexachess.threeplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hexachess.threeplayer.ai.AiDifficulty
import com.hexachess.threeplayer.ai.AiEngine
import com.hexachess.threeplayer.audio.ChessAudioEngine
import com.hexachess.threeplayer.classic.*
import com.hexachess.threeplayer.game.*
import com.hexachess.threeplayer.network.MultiplayerTransport
import com.hexachess.threeplayer.network.NetworkMessage
import com.hexachess.threeplayer.ui.theme.BoardTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Supported game modes across both 3-Player Hex and 2-Player Classical.
 */
enum class GameMode {
    VS_AI,                   // 3-Player Hex: Human vs 2 Bots
    LOCAL_PASS,              // 3-Player Hex: Pass & Play
    MULTIPLAYER_BT,          // 3-Player Hex: Bluetooth
    MULTIPLAYER_WIFI,        // 3-Player Hex: Wi-Fi Direct
    CLASSIC_VS_AI,           // 2-Player Classical: Human vs Bot
    CLASSIC_PASS_AND_PLAY,   // 2-Player Classical: Pass & Play
    CLASSIC_MULTIPLAYER_BT,  // 2-Player Classical: Bluetooth
    CLASSIC_MULTIPLAYER_WIFI // 2-Player Classical: Wi-Fi Direct
}

/**
 * Screen navigation routes.
 */
enum class Screen {
    MAIN_MENU,
    GAME,
    CLASSIC_GAME,
    MULTIPLAYER_LOBBY
}

/**
 * UI State for navigation and dialogs.
 */
data class AppUiState(
    val currentScreen: Screen = Screen.MAIN_MENU,
    val gameMode: GameMode? = null,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val showDifficultyPicker: Boolean = false,
    val showMultiplayerOptions: Boolean = false,
    val isClassicalAiPicker: Boolean = false,
    val isClassicalMultiplayer: Boolean = false
)

/**
 * Unified Game ViewModel powering both 3-Player Hex and 2-Player Classical Chess.
 */
class GameViewModel : ViewModel() {

    // ── 3-Player Hex Engine & State ─────────────────────────────
    private val gameEngine = GameEngine()
    private val _gameState = MutableStateFlow(gameEngine.getState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private var aiBlack: AiEngine? = null
    private var aiRed: AiEngine? = null
    private var localPlayerColor: PlayerColor = PlayerColor.WHITE

    // ── 2-Player Classical Engine & State ───────────────────────
    private val classicEngine = ClassicEngine()
    private val _classicState = MutableStateFlow(classicEngine.getState())
    val classicState: StateFlow<ClassicGameState> = _classicState.asStateFlow()

    private var classicAi: ClassicAiEngine? = null
    private var classicLocalColor: ClassicColor = ClassicColor.WHITE

    // ── Navigation & Shared State ───────────────────────────────
    private val _appUiState = MutableStateFlow(AppUiState())
    val appUiState: StateFlow<AppUiState> = _appUiState.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    // ── Board Theme, Flip & Audio ───────────────────────────────
    private val _boardTheme = MutableStateFlow(BoardTheme.CLASSIC_WOOD)
    val boardTheme: StateFlow<BoardTheme> = _boardTheme.asStateFlow()

    fun setBoardTheme(theme: BoardTheme) {
        _boardTheme.value = theme
    }

    private val _isBoardFlipped = MutableStateFlow(false)
    val isBoardFlipped: StateFlow<Boolean> = _isBoardFlipped.asStateFlow()

    fun toggleBoardFlip() {
        _isBoardFlipped.value = !_isBoardFlipped.value
    }

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        ChessAudioEngine.isMuted = _isMuted.value
    }

    // ── Chess Clock & Timer ─────────────────────────────────────
    private val _clockState = MutableStateFlow(ChessClockState.fromPreset(TimeControlPreset.RAPID_10_0))
    val clockState: StateFlow<ChessClockState> = _clockState.asStateFlow()

    private var clockJob: Job? = null

    fun setTimeControl(preset: TimeControlPreset) {
        _clockState.value = ChessClockState.fromPreset(preset)
    }

    private fun startClockIfNeeded() {
        if (_clockState.value.isUnlimited) return
        if (clockJob?.isActive == true) return

        _clockState.value = _clockState.value.copy(isRunning = true)
        clockJob = viewModelScope.launch(Dispatchers.Default) {
            var lastTime = System.currentTimeMillis()
            while (isActive && _clockState.value.isRunning && _classicState.value.status == ClassicGameStatus.IN_PROGRESS) {
                delay(100)
                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now

                val curClock = _clockState.value
                val turn = _classicState.value.currentTurn

                if (turn == ClassicColor.WHITE) {
                    val remaining = (curClock.whiteTimeMs - delta).coerceAtLeast(0)
                    if (remaining == 0L) {
                        _clockState.value = curClock.copy(whiteTimeMs = 0, isFlagged = true, flaggedColor = ClassicColor.WHITE, isRunning = false)
                        _classicState.value = _classicState.value.copy(status = ClassicGameStatus.BLACK_WINS)
                        ChessAudioEngine.playVictory()
                        break
                    }
                    _clockState.value = curClock.copy(whiteTimeMs = remaining)
                } else {
                    val remaining = (curClock.blackTimeMs - delta).coerceAtLeast(0)
                    if (remaining == 0L) {
                        _clockState.value = curClock.copy(blackTimeMs = 0, isFlagged = true, flaggedColor = ClassicColor.BLACK, isRunning = false)
                        _classicState.value = _classicState.value.copy(status = ClassicGameStatus.WHITE_WINS)
                        ChessAudioEngine.playVictory()
                        break
                    }
                    _clockState.value = curClock.copy(blackTimeMs = remaining)
                }
            }
        }
    }

    private fun pauseClock() {
        clockJob?.cancel()
        _clockState.value = _clockState.value.copy(isRunning = false)
    }

    private fun addIncrement(color: ClassicColor) {
        val incMs = _clockState.value.preset.incrementSeconds * 1000L
        if (incMs > 0 && !_clockState.value.isUnlimited) {
            val cur = _clockState.value
            _clockState.value = if (color == ClassicColor.WHITE) {
                cur.copy(whiteTimeMs = cur.whiteTimeMs + incMs)
            } else {
                cur.copy(blackTimeMs = cur.blackTimeMs + incMs)
            }
        }
    }

    // ── Move Hints & Analysis ───────────────────────────────────
    private val _suggestedMove = MutableStateFlow<ClassicMove?>(null)
    val suggestedMove: StateFlow<ClassicMove?> = _suggestedMove.asStateFlow()

    fun requestHint() {
        viewModelScope.launch(Dispatchers.Default) {
            val hintEngine = ClassicAiEngine(depth = 3)
            val best = hintEngine.computeBestMove(_classicState.value)
            _suggestedMove.value = best
        }
    }

    fun clearHint() {
        _suggestedMove.value = null
    }

    // ── Navigation Methods ──────────────────────────────────────
    private var gameMode: GameMode = GameMode.VS_AI

    fun navigateToMainMenu() {
        pauseClock()
        _appUiState.value = AppUiState(currentScreen = Screen.MAIN_MENU)
    }

    fun navigateTo(screen: Screen) {
        _appUiState.value = _appUiState.value.copy(currentScreen = screen)
    }

    fun showDifficultyPicker(isClassical: Boolean = false) {
        _appUiState.value = _appUiState.value.copy(
            showDifficultyPicker = true,
            isClassicalAiPicker = isClassical
        )
    }

    fun hideDifficultyPicker() {
        _appUiState.value = _appUiState.value.copy(showDifficultyPicker = false)
    }

    fun showMultiplayerOptions(isClassical: Boolean = false) {
        _appUiState.value = _appUiState.value.copy(
            showMultiplayerOptions = true,
            isClassicalMultiplayer = isClassical,
            currentScreen = Screen.MULTIPLAYER_LOBBY
        )
    }

    // ══════════════════════════════════════════════════════════════
    // ── 3-PLAYER HEXAGONAL GAME LOGIC ───────────────────────────
    // ══════════════════════════════════════════════════════════════

    fun startAiGame(difficulty: AiDifficulty) {
        gameMode = GameMode.VS_AI
        localPlayerColor = PlayerColor.WHITE
        aiBlack = AiEngine(difficulty)
        aiRed = AiEngine(difficulty)

        gameEngine.resetGame()
        _gameState.value = gameEngine.getState()
        _appUiState.value = AppUiState(
            currentScreen = Screen.GAME,
            gameMode = GameMode.VS_AI,
            aiDifficulty = difficulty
        )
    }

    fun startLocalPassAndPlay() {
        gameMode = GameMode.LOCAL_PASS
        aiBlack = null
        aiRed = null

        gameEngine.resetGame()
        _gameState.value = gameEngine.getState()
        _appUiState.value = AppUiState(
            currentScreen = Screen.GAME,
            gameMode = GameMode.LOCAL_PASS
        )
    }

    fun onCellTapped(coord: HexCoord) {
        val currentState = _gameState.value
        if (currentState.gameStatus != GameStatus.IN_PROGRESS) return

        if (gameMode == GameMode.VS_AI && currentState.currentTurn != localPlayerColor) return

        val piece = currentState.board.pieceAt(coord)

        if (currentState.selectedCell != null) {
            val move = currentState.validMoves.find { it.to == coord }
            if (move != null) {
                executeHexMove(move)
                return
            }

            if (piece != null && piece.color == currentState.currentTurn) {
                _gameState.value = gameEngine.selectCell(coord)
                return
            }

            _gameState.value = gameEngine.selectCell(coord)
            return
        }

        if (piece != null && piece.color == currentState.currentTurn) {
            _gameState.value = gameEngine.selectCell(coord)
        }
    }

    private fun executeHexMove(move: Move) {
        _gameState.value = gameEngine.executeMove(move)
        ChessAudioEngine.playMove()
        if (gameMode == GameMode.VS_AI) {
            triggerHexAiTurnsIfNeeded()
        }
    }

    private fun triggerHexAiTurnsIfNeeded() {
        viewModelScope.launch(Dispatchers.Default) {
            while (_gameState.value.gameStatus == GameStatus.IN_PROGRESS &&
                _gameState.value.currentTurn != localPlayerColor) {

                delay(550)

                val currentTurn = _gameState.value.currentTurn
                val ai = when (currentTurn) {
                    PlayerColor.BLACK -> aiBlack
                    PlayerColor.RED -> aiRed
                    else -> null
                }

                if (ai != null) {
                    val bestMove = ai.computeBestMove(_gameState.value)
                    if (bestMove != null) {
                        _gameState.value = gameEngine.executeMove(bestMove)
                        ChessAudioEngine.playMove()
                    } else {
                        break
                    }
                } else {
                    break
                }
            }
        }
    }

    fun undoMove() {
        _gameState.value = gameEngine.undoLastMove()
    }

    fun resetGame() {
        gameEngine.resetGame()
        _gameState.value = gameEngine.getState()
        if (gameMode == GameMode.VS_AI && _gameState.value.currentTurn != localPlayerColor) {
            triggerHexAiTurnsIfNeeded()
        }
    }

    fun resignGame() {
        val currentTurn = _gameState.value.currentTurn
        val newBoard = _gameState.value.board.eliminatePlayer(currentTurn)
        val newEliminated = _gameState.value.eliminatedPlayers + currentTurn

        val remaining = PlayerColor.entries.filter { it !in newEliminated }
        val status = if (remaining.size == 1) {
            when (remaining[0]) {
                PlayerColor.WHITE -> GameStatus.WHITE_WINS
                PlayerColor.BLACK -> GameStatus.BLACK_WINS
                PlayerColor.RED -> GameStatus.RED_WINS
            }
        } else {
            GameStatus.IN_PROGRESS
        }

        _gameState.value = _gameState.value.copy(
            board = newBoard,
            eliminatedPlayers = newEliminated,
            gameStatus = status
        )
    }

    fun onNetworkMoveReceived(move: Move) {
        _gameState.value = gameEngine.executeMove(move)
    }

    fun setLocalPlayerColor(color: PlayerColor) {
        localPlayerColor = color
    }

    // ══════════════════════════════════════════════════════════════
    // ── 2-PLAYER CLASSICAL CHESS LOGIC ──────────────────────────
    // ══════════════════════════════════════════════════════════════

    fun startClassicAiGame(difficulty: AiDifficulty, preset: TimeControlPreset = TimeControlPreset.RAPID_10_0) {
        gameMode = GameMode.CLASSIC_VS_AI
        classicLocalColor = ClassicColor.WHITE
        _isBoardFlipped.value = false

        val searchDepth = when (difficulty) {
            AiDifficulty.EASY -> 2
            AiDifficulty.MEDIUM -> 3
            AiDifficulty.HARD -> 4
        }
        classicAi = ClassicAiEngine(depth = searchDepth)
        classicEngine.reset()
        _classicState.value = classicEngine.getState()
        _clockState.value = ChessClockState.fromPreset(preset)
        _appUiState.value = AppUiState(
            currentScreen = Screen.CLASSIC_GAME,
            gameMode = GameMode.CLASSIC_VS_AI,
            aiDifficulty = difficulty
        )
    }

    fun startClassicPassAndPlay(preset: TimeControlPreset = TimeControlPreset.RAPID_10_0) {
        gameMode = GameMode.CLASSIC_PASS_AND_PLAY
        classicAi = null
        classicEngine.reset()
        _classicState.value = classicEngine.getState()
        _clockState.value = ChessClockState.fromPreset(preset)
        _appUiState.value = AppUiState(
            currentScreen = Screen.CLASSIC_GAME,
            gameMode = GameMode.CLASSIC_PASS_AND_PLAY
        )
    }

    fun startClassicMultiplayer(isHost: Boolean, transport: MultiplayerTransport) {
        classicLocalColor = if (isHost) ClassicColor.WHITE else ClassicColor.BLACK
        _isBoardFlipped.value = !isHost
        classicAi = null
        classicEngine.reset()
        _classicState.value = classicEngine.getState()
        _clockState.value = ChessClockState.fromPreset(TimeControlPreset.RAPID_10_0)
        _appUiState.value = AppUiState(
            currentScreen = Screen.CLASSIC_GAME,
            gameMode = if (isHost) GameMode.CLASSIC_MULTIPLAYER_BT else GameMode.CLASSIC_MULTIPLAYER_WIFI
        )
    }

    fun onClassicSquareTapped(sq: Square) {
        val cur = _classicState.value
        if (cur.status != ClassicGameStatus.IN_PROGRESS) return

        // In AI mode, human is White
        if (gameMode == GameMode.CLASSIC_VS_AI && cur.currentTurn != ClassicColor.WHITE) return

        val prevTurn = cur.currentTurn
        val nextState = classicEngine.selectSquare(sq)
        _classicState.value = nextState

        // Check if a move was executed
        if (nextState.lastMove != null && nextState.currentTurn != prevTurn) {
            onClassicMoveCompleted(nextState.lastMove, prevTurn)
        }
    }

    fun resolvePromotion(chosenType: ClassicPieceType) {
        val prevTurn = _classicState.value.currentTurn
        val nextState = classicEngine.resolvePromotion(chosenType)
        _classicState.value = nextState
        if (nextState.lastMove != null) {
            onClassicMoveCompleted(nextState.lastMove, prevTurn)
        }
    }

    fun cancelPromotion() {
        _classicState.value = classicEngine.cancelPromotion()
    }

    private fun onClassicMoveCompleted(move: ClassicMove, moverColor: ClassicColor) {
        // Audio triggers
        when {
            move.isCheckmate -> ChessAudioEngine.playVictory()
            move.isCheck -> ChessAudioEngine.playCheck()
            move.isCastling -> ChessAudioEngine.playCastle()
            move.capturedPiece != null || move.isEnPassant -> ChessAudioEngine.playCapture()
            else -> ChessAudioEngine.playMove()
        }

        // Clock update
        addIncrement(moverColor)
        startClockIfNeeded()

        if (_classicState.value.status != ClassicGameStatus.IN_PROGRESS) {
            pauseClock()
        }

        // Trigger AI turn if needed
        if (gameMode == GameMode.CLASSIC_VS_AI &&
            _classicState.value.currentTurn == ClassicColor.BLACK &&
            _classicState.value.status == ClassicGameStatus.IN_PROGRESS
        ) {
            triggerClassicAiTurn()
        }
    }

    private fun triggerClassicAiTurn() {
        viewModelScope.launch(Dispatchers.Default) {
            delay(450)
            val cur = _classicState.value
            if (cur.status == ClassicGameStatus.IN_PROGRESS && cur.currentTurn == ClassicColor.BLACK) {
                val bestMove = classicAi?.computeBestMove(cur)
                if (bestMove != null) {
                    val next = classicEngine.executeMove(bestMove)
                    _classicState.value = next
                    onClassicMoveCompleted(bestMove, ClassicColor.BLACK)
                }
            }
        }
    }

    fun undoClassicMove() {
        // If vs AI, undo twice so it's back to human's turn
        if (gameMode == GameMode.CLASSIC_VS_AI) {
            classicEngine.undo()
            _classicState.value = classicEngine.undo()
        } else {
            _classicState.value = classicEngine.undo()
        }
    }

    fun resetClassicGame() {
        classicEngine.reset()
        _classicState.value = classicEngine.getState()
        _clockState.value = ChessClockState.fromPreset(_clockState.value.preset)
        clearHint()
    }

    fun resignClassicGame() {
        val cur = _classicState.value
        if (cur.status != ClassicGameStatus.IN_PROGRESS) return
        val winner = if (cur.currentTurn == ClassicColor.WHITE) ClassicGameStatus.BLACK_WINS else ClassicGameStatus.WHITE_WINS
        _classicState.value = cur.copy(status = winner)
        pauseClock()
        ChessAudioEngine.playVictory()
    }

    fun loadCustomFen(fen: String) {
        try {
            val newState = ClassicEngine.fromFen(fen)
            classicEngine.setState(newState)
            _classicState.value = newState
            clearHint()
        } catch (_: Exception) {}
    }

    fun onNetworkClassicMoveReceived(fen: String, whiteMs: Long, blackMs: Long) {
        loadCustomFen(fen)
        _clockState.value = _clockState.value.copy(
            whiteTimeMs = whiteMs,
            blackTimeMs = blackMs
        )
        ChessAudioEngine.playMove()
    }
}
