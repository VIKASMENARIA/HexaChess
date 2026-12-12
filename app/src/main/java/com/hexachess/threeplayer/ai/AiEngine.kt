package com.hexachess.threeplayer.ai

import com.hexachess.threeplayer.game.*
import kotlinx.serialization.Serializable

/**
 * AI difficulty levels for bot players.
 */
@Serializable
enum class AiDifficulty {
    EASY,
    MEDIUM,
    HARD
}

/**
 * AI bot engine for 3-player hexagonal chess.
 *
 * Provides different difficulty levels:
 * - EASY: Random valid moves with basic capture priority.
 * - MEDIUM: Minimax (depth 2-3) with material evaluation.
 * - HARD: Minimax with Alpha-Beta pruning (depth 4+), evaluating
 *   material, center control, king safety, and multi-opponent threats.
 */
class AiEngine(private val difficulty: AiDifficulty) {

    companion object {
        // Center control bonus — hex distance from origin
        private val CENTER_BONUS = mapOf(
            0 to 30, 1 to 20, 2 to 10, 3 to 5, 4 to 2, 5 to 0
        )

        // King safety: penalty for exposed king (few friendly pieces nearby)
        private const val KING_SAFETY_RADIUS = 2
        private const val KING_SAFETY_BONUS_PER_ALLY = 15
    }

    /**
     * Compute the best move for the given game state.
     * The AI plays as state.currentTurn.
     */
    fun computeBestMove(state: GameState): Move? {
        val legalMoves = MoveValidator.getLegalMoves(state.board, state.currentTurn)
        if (legalMoves.isEmpty()) return null

        return when (difficulty) {
            AiDifficulty.EASY -> computeEasyMove(state.board, legalMoves)
            AiDifficulty.MEDIUM -> computeMediumMove(state, legalMoves)
            AiDifficulty.HARD -> computeHardMove(state, legalMoves)
        }
    }

    // ── EASY: Random with capture priority ──────────────────────

    private fun computeEasyMove(board: HexBoard, moves: List<Move>): Move {
        // Prefer captures, weighted by captured piece value
        val captures = moves.filter { it.capturedPiece != null }
        if (captures.isNotEmpty() && Math.random() > 0.3) {
            // 70% chance to take the best capture
            return captures.maxByOrNull { it.capturedPiece!!.type.materialValue }!!
        }
        // Otherwise, pick a random move
        return moves.random()
    }

    // ── MEDIUM: Minimax depth 2–3 ───────────────────────────────

    private fun computeMediumMove(state: GameState, moves: List<Move>): Move {
        val depth = if (moves.size > 30) 2 else 3
        val aiColor = state.currentTurn

        var bestMove = moves[0]
        var bestScore = Int.MIN_VALUE

        for (move in moves) {
            val newBoard = state.board.applyMove(move)
            val score = minimax(
                board = newBoard,
                depth = depth - 1,
                maximizingColor = aiColor,
                currentTurn = aiColor.next(),
                eliminatedPlayers = state.eliminatedPlayers,
                alpha = Int.MIN_VALUE,
                beta = Int.MAX_VALUE,
                useAlphaBeta = false
            )
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
        }

        return bestMove
    }

    // ── HARD: Minimax with Alpha-Beta pruning, depth 4+ ────────

    private fun computeHardMove(state: GameState, moves: List<Move>): Move {
        val depth = when {
            moves.size > 40 -> 3
            moves.size > 20 -> 4
            else -> 5
        }
        val aiColor = state.currentTurn

        var bestMove = moves[0]
        var bestScore = Int.MIN_VALUE
        var alpha = Int.MIN_VALUE
        val beta = Int.MAX_VALUE

        // Sort moves to improve pruning: captures first, then checks
        val sortedMoves = moves.sortedByDescending { move ->
            var score = 0
            if (move.capturedPiece != null) score += move.capturedPiece.type.materialValue
            // Bonus for moves toward center
            val dist = move.to.distanceTo(HexCoord.of(0, 0))
            score += (5 - dist) * 5
            score
        }

        for (move in sortedMoves) {
            val newBoard = state.board.applyMove(move)
            val score = minimax(
                board = newBoard,
                depth = depth - 1,
                maximizingColor = aiColor,
                currentTurn = aiColor.next(),
                eliminatedPlayers = state.eliminatedPlayers,
                alpha = alpha,
                beta = beta,
                useAlphaBeta = true
            )
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            alpha = maxOf(alpha, score)
        }

        return bestMove
    }

    // ── Core Minimax Algorithm ──────────────────────────────────

    /**
     * Minimax for 3-player game.
     * For simplicity, we use a 2-perspective approach:
     * - Maximizing color wants to maximize their own evaluation.
     * - All other players are treated as "minimizing" (adversarial).
     */
    private fun minimax(
        board: HexBoard,
        depth: Int,
        maximizingColor: PlayerColor,
        currentTurn: PlayerColor,
        eliminatedPlayers: Set<PlayerColor>,
        alpha: Int,
        beta: Int,
        useAlphaBeta: Boolean
    ): Int {
        // Base case: depth 0 or game over
        if (depth == 0) {
            return evaluate(board, maximizingColor, eliminatedPlayers)
        }

        // Skip eliminated players
        var effectiveTurn = currentTurn
        var skipCount = 0
        while (effectiveTurn in eliminatedPlayers && skipCount < 3) {
            effectiveTurn = effectiveTurn.next()
            skipCount++
        }
        if (skipCount >= 3) return evaluate(board, maximizingColor, eliminatedPlayers)

        val moves = MoveValidator.getLegalMoves(board, effectiveTurn)

        // No legal moves — check/stalemate
        if (moves.isEmpty()) {
            return if (MoveValidator.isInCheck(board, effectiveTurn)) {
                if (effectiveTurn == maximizingColor) -50000 + depth // Lose faster is worse
                else 50000 - depth // Opponent loses = good
            } else {
                0 // Stalemate
            }
        }

        val isMaximizing = effectiveTurn == maximizingColor
        var currentAlpha = alpha
        var currentBeta = beta

        if (isMaximizing) {
            var maxEval = Int.MIN_VALUE
            for (move in moves) {
                val newBoard = board.applyMove(move)
                val newEliminated = eliminatedPlayers.toMutableSet()
                // Check if this move causes a checkmate
                val nextTurn = effectiveTurn.next()
                val eval = minimax(newBoard, depth - 1, maximizingColor, nextTurn, newEliminated, currentAlpha, currentBeta, useAlphaBeta)
                maxEval = maxOf(maxEval, eval)
                if (useAlphaBeta) {
                    currentAlpha = maxOf(currentAlpha, eval)
                    if (currentBeta <= currentAlpha) break
                }
            }
            return maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (move in moves) {
                val newBoard = board.applyMove(move)
                val newEliminated = eliminatedPlayers.toMutableSet()
                val nextTurn = effectiveTurn.next()
                val eval = minimax(newBoard, depth - 1, maximizingColor, nextTurn, newEliminated, currentAlpha, currentBeta, useAlphaBeta)
                minEval = minOf(minEval, eval)
                if (useAlphaBeta) {
                    currentBeta = minOf(currentBeta, eval)
                    if (currentBeta <= currentAlpha) break
                }
            }
            return minEval
        }
    }

    // ── Board Evaluation ────────────────────────────────────────

    /**
     * Evaluate the board from the perspective of the given player.
     * Higher scores are better for that player.
     */
    private fun evaluate(board: HexBoard, color: PlayerColor, eliminatedPlayers: Set<PlayerColor>): Int {
        var score = 0

        // 1. Material advantage
        val myMaterial = board.materialValue(color)
        val opponentMaterial = PlayerColor.entries
            .filter { it != color && it !in eliminatedPlayers }
            .sumOf { board.materialValue(it) }
        score += myMaterial - (opponentMaterial / 2) // Divide by 2 since there are 2 opponents

        // 2. Center control
        for ((coord, piece) in board.piecesOf(color)) {
            val dist = coord.distanceTo(HexCoord.of(0, 0))
            score += CENTER_BONUS.getOrDefault(dist, 0)
        }

        // 3. King safety
        val kingPos = board.kingPosition(color)
        if (kingPos != null) {
            val allCoords = HexBoard.ALL_COORDS
            val nearbyAllies = allCoords.count { coord ->
                coord.distanceTo(kingPos) <= KING_SAFETY_RADIUS &&
                board.pieceAt(coord)?.color == color &&
                board.pieceAt(coord)?.type != PieceType.KING
            }
            score += nearbyAllies * KING_SAFETY_BONUS_PER_ALLY

            // Penalty if king is in check
            if (MoveValidator.isInCheck(board, color)) {
                score -= 200
            }
        }

        // 4. Mobility (number of legal moves — simplified for performance)
        // Only at leaf nodes do we approximate with piece count
        val pieceCount = board.piecesOf(color).size
        score += pieceCount * 10

        // 5. Multi-opponent threat: bonus for threatening multiple opponents
        val opponents = PlayerColor.entries.filter { it != color && it !in eliminatedPlayers }
        for (opp in opponents) {
            val oppKing = board.kingPosition(opp)
            if (oppKing != null && MoveValidator.isInCheck(board, opp)) {
                score += 150 // Bonus for putting an opponent in check
            }
        }

        return score
    }
}
