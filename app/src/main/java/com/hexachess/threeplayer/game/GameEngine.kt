package com.hexachess.threeplayer.game

import kotlinx.serialization.Serializable

/**
 * Immutable snapshot of the entire game state.
 * Used for undo, state sync over network, and ViewModel state management.
 */
data class GameState(
    val board: HexBoard,
    val currentTurn: PlayerColor,
    val moveHistory: List<Move>,
    val capturedPieces: Map<PlayerColor, List<Piece>>,
    val eliminatedPlayers: Set<PlayerColor>,
    val playersInCheck: Set<PlayerColor>,
    val gameStatus: GameStatus,
    val turnNumber: Int,
    val selectedCell: HexCoord? = null,
    val validMoves: List<Move> = emptyList(),
    val lastMove: Move? = null
) {
    companion object {
        fun initial(policy: EliminationPolicy = EliminationPolicy.REMOVE_PIECES): GameState {
            return GameState(
                board = HexBoard.createInitialBoard(policy),
                currentTurn = PlayerColor.WHITE,
                moveHistory = emptyList(),
                capturedPieces = mapOf(
                    PlayerColor.WHITE to emptyList(),
                    PlayerColor.BLACK to emptyList(),
                    PlayerColor.RED to emptyList()
                ),
                eliminatedPlayers = emptySet(),
                playersInCheck = emptySet(),
                gameStatus = GameStatus.IN_PROGRESS,
                turnNumber = 1
            )
        }
    }
}

/**
 * GameEngine is the central game logic coordinator.
 * It orchestrates move execution, validation, and status evaluation.
 */
class GameEngine(
    private val eliminationPolicy: EliminationPolicy = EliminationPolicy.REMOVE_PIECES
) {
    private var state: GameState = GameState.initial(eliminationPolicy)
    private val stateHistory = mutableListOf<GameState>()

    fun getState(): GameState = state

    fun resetGame() {
        state = GameState.initial(eliminationPolicy)
        stateHistory.clear()
    }

    /**
     * Select a cell on the board. If it contains a piece belonging to the
     * current player, compute and store valid moves.
     */
    fun selectCell(coord: HexCoord): GameState {
        if (state.gameStatus != GameStatus.IN_PROGRESS) return state

        val piece = state.board.pieceAt(coord)

        if (piece != null && piece.color == state.currentTurn) {
            // Selecting own piece — show valid moves
            val validMoves = MoveValidator.getLegalMovesForPiece(state.board, coord)
            state = state.copy(selectedCell = coord, validMoves = validMoves)
        } else if (state.selectedCell != null) {
            // A piece is already selected; check if this is a valid move target
            val move = state.validMoves.find { it.to == coord }
            if (move != null) {
                return executeMove(move)
            } else {
                // Deselect
                state = state.copy(selectedCell = null, validMoves = emptyList())
            }
        }

        return state
    }

    /**
     * Execute a validated move and advance the game state.
     */
    fun executeMove(move: Move): GameState {
        if (state.gameStatus != GameStatus.IN_PROGRESS) return state

        // Save current state for undo
        stateHistory.add(state)

        // Apply the move to the board
        val newBoard = state.board.applyMove(move)

        // Update captured pieces
        val newCaptured = state.capturedPieces.toMutableMap()
        if (move.capturedPiece != null) {
            val capturedList = (newCaptured[state.currentTurn] ?: emptyList()).toMutableList()
            capturedList.add(move.capturedPiece)
            newCaptured[state.currentTurn] = capturedList
        }

        // Determine next active turn (skip eliminated players)
        var nextTurn = state.currentTurn.next()
        val newEliminated = state.eliminatedPlayers.toMutableSet()

        // Check if any player was checkmated by this move
        val statusResult = MoveValidator.evaluateGameStatus(newBoard, nextTurn, newEliminated)

        if (statusResult.eliminatedPlayer != null) {
            newEliminated.add(statusResult.eliminatedPlayer)
        }

        // Apply elimination to board
        var finalBoard = newBoard
        for (eliminated in newEliminated - state.eliminatedPlayers) {
            finalBoard = finalBoard.eliminatePlayer(eliminated)
        }

        // Skip eliminated players for next turn
        var skipCount = 0
        while (nextTurn in newEliminated && skipCount < 3) {
            nextTurn = nextTurn.next()
            skipCount++
        }

        // Annotate move with check/checkmate info
        val annotatedMove = move.copy(
            isCheck = statusResult.inCheck.isNotEmpty(),
            isCheckmate = statusResult.status != GameStatus.IN_PROGRESS &&
                          statusResult.status != GameStatus.DRAW
        )

        val newTurnNumber = if (nextTurn == PlayerColor.WHITE) state.turnNumber + 1 else state.turnNumber

        state = GameState(
            board = finalBoard,
            currentTurn = nextTurn,
            moveHistory = state.moveHistory + annotatedMove,
            capturedPieces = newCaptured,
            eliminatedPlayers = newEliminated,
            playersInCheck = statusResult.inCheck,
            gameStatus = statusResult.status,
            turnNumber = newTurnNumber,
            selectedCell = null,
            validMoves = emptyList(),
            lastMove = annotatedMove
        )

        return state
    }

    /**
     * Undo the last move, restoring the previous state.
     */
    fun undoLastMove(): GameState {
        if (stateHistory.isNotEmpty()) {
            state = stateHistory.removeAt(stateHistory.lastIndex)
        }
        return state
    }

    /**
     * Get all legal moves for the current player (used by AI).
     */
    fun getAllLegalMovesForCurrentPlayer(): List<Move> {
        return MoveValidator.getLegalMoves(state.board, state.currentTurn)
    }

    /**
     * Restore state from a serialized/network state.
     */
    fun restoreState(newState: GameState) {
        stateHistory.add(state)
        state = newState
    }
}
