package com.hexachess.threeplayer.game

/**
 * MoveValidator handles full legality checks:
 * - Filters pseudo-legal moves to remove those that leave the king in check.
 * - Detects check, checkmate, and stalemate for the 3-king variant.
 * - Determines if a square is attacked by any opponent.
 */
object MoveValidator {

    /**
     * Returns all fully legal moves for the given player.
     * A move is legal if it doesn't leave (or place) the player's own king in check.
     */
    fun getLegalMoves(board: HexBoard, color: PlayerColor): List<Move> {
        if (color in board.eliminatedPlayers) return emptyList()

        val pseudoMoves = mutableListOf<Move>()
        for ((coord, piece) in board.piecesOf(color)) {
            pseudoMoves.addAll(MoveGenerator.generatePseudoLegalMoves(board, coord, piece))
        }

        return pseudoMoves.filter { move ->
            val newBoard = board.applyMove(move)
            !isInCheck(newBoard, color)
        }
    }

    /**
     * Returns legal moves for a specific piece at a coordinate.
     */
    fun getLegalMovesForPiece(board: HexBoard, coord: HexCoord): List<Move> {
        val piece = board.pieceAt(coord) ?: return emptyList()
        if (piece.color in board.eliminatedPlayers) return emptyList()

        val pseudoMoves = MoveGenerator.generatePseudoLegalMoves(board, coord, piece)
        return pseudoMoves.filter { move ->
            val newBoard = board.applyMove(move)
            !isInCheck(newBoard, piece.color)
        }
    }

    /**
     * Checks if the given player's king is currently in check.
     * In a 3-player game, the king can be attacked by either (or both) opponents.
     */
    fun isInCheck(board: HexBoard, color: PlayerColor): Boolean {
        val kingPos = board.kingPosition(color) ?: return false // King captured = definitely in check

        // Check if any opponent piece can attack the king's position
        return PlayerColor.entries
            .filter { it != color && it !in board.eliminatedPlayers }
            .any { opponentColor -> isSquareAttackedBy(board, kingPos, opponentColor) }
    }

    /**
     * Checks if a specific square is attacked by any piece of the given color.
     * Used for check detection and king move validation.
     */
    fun isSquareAttackedBy(board: HexBoard, target: HexCoord, attackerColor: PlayerColor): Boolean {
        for ((coord, piece) in board.piecesOf(attackerColor)) {
            if (canPieceAttack(board, coord, piece, target)) return true
        }
        return false
    }

    /**
     * Can a specific piece at 'from' attack the 'target' square?
     * This uses simplified attack patterns (pawns attack diagonally, not forward).
     */
    private fun canPieceAttack(board: HexBoard, from: HexCoord, piece: Piece, target: HexCoord): Boolean {
        return when (piece.type) {
            PieceType.PAWN -> canPawnAttack(from, piece.color, target)
            PieceType.KNIGHT -> canKnightAttack(from, target)
            PieceType.BISHOP -> canSlideAttack(board, from, target, HexCoord.DIAGONAL_DIRECTIONS)
            PieceType.ROOK -> canSlideAttack(board, from, target, HexCoord.AXIAL_DIRECTIONS)
            PieceType.QUEEN -> canSlideAttack(board, from, target, HexCoord.AXIAL_DIRECTIONS + HexCoord.DIAGONAL_DIRECTIONS)
            PieceType.KING -> canKingAttack(from, target)
        }
    }

    private fun canSlideAttack(
        board: HexBoard,
        from: HexCoord,
        target: HexCoord,
        directions: List<HexCoord>
    ): Boolean {
        for (dir in directions) {
            var current = from
            while (true) {
                current = current + dir
                if (!board.isValidCell(current)) break
                if (current == target) return true
                if (board.isOccupied(current)) break // Blocked by any piece
            }
        }
        return false
    }

    private fun canKnightAttack(from: HexCoord, target: HexCoord): Boolean {
        // Use the same KNIGHT_OFFSETS pattern
        val axials = HexCoord.AXIAL_DIRECTIONS
        for (i in axials.indices) {
            val primary = axials[i]
            val adj1 = axials[(i + 1) % 6]
            val adj2 = axials[(i + 5) % 6]
            if (from + primary * 2 + adj1 == target) return true
            if (from + primary * 2 + adj2 == target) return true
        }
        return false
    }

    private fun canKingAttack(from: HexCoord, target: HexCoord): Boolean {
        val allDirs = HexCoord.AXIAL_DIRECTIONS + HexCoord.DIAGONAL_DIRECTIONS
        return allDirs.any { from + it == target }
    }

    private fun canPawnAttack(from: HexCoord, color: PlayerColor, target: HexCoord): Boolean {
        val captureDirs = when (color) {
            PlayerColor.WHITE -> listOf(HexCoord.DIR_NW, HexCoord.DIR_NE, HexCoord.DIR_W, HexCoord.DIR_E)
            PlayerColor.BLACK -> listOf(HexCoord.DIR_E, HexCoord.DIR_SE, HexCoord.DIR_NE, HexCoord.DIR_SW)
            PlayerColor.RED -> listOf(HexCoord.DIR_W, HexCoord.DIR_SW, HexCoord.DIR_NW, HexCoord.DIR_SE)
        }
        return captureDirs.any { from + it == target }
    }

    // ── Game State Detection ────────────────────────────────────

    /**
     * Determines if the given player is in checkmate.
     * Checkmate = king is in check AND no legal moves exist.
     */
    fun isCheckmate(board: HexBoard, color: PlayerColor): Boolean {
        if (color in board.eliminatedPlayers) return false
        return isInCheck(board, color) && getLegalMoves(board, color).isEmpty()
    }

    /**
     * Determines if the given player is in stalemate.
     * Stalemate = king is NOT in check AND no legal moves exist.
     */
    fun isStalemate(board: HexBoard, color: PlayerColor): Boolean {
        if (color in board.eliminatedPlayers) return false
        return !isInCheck(board, color) && getLegalMoves(board, color).isEmpty()
    }

    /**
     * Evaluate the complete game status after a move.
     * In a 3-player game:
     * - If 2 players are eliminated, the remaining player wins.
     * - If a player is checkmated, they are eliminated.
     * - If all remaining players are stalemated, it's a draw.
     */
    fun evaluateGameStatus(
        board: HexBoard,
        currentTurn: PlayerColor,
        eliminatedPlayers: Set<PlayerColor>
    ): GameStatusResult {
        val activePlayers = PlayerColor.entries.filter { it !in eliminatedPlayers }

        // Check if only one player remains
        if (activePlayers.size == 1) {
            return GameStatusResult(
                status = when (activePlayers[0]) {
                    PlayerColor.WHITE -> GameStatus.WHITE_WINS
                    PlayerColor.BLACK -> GameStatus.BLACK_WINS
                    PlayerColor.RED -> GameStatus.RED_WINS
                },
                eliminatedPlayer = null,
                inCheck = emptySet()
            )
        }

        // Check for checkmate/stalemate of current player
        val newlyEliminated = mutableSetOf<PlayerColor>()
        val inCheck = mutableSetOf<PlayerColor>()

        for (player in activePlayers) {
            if (isInCheck(board, player)) {
                inCheck.add(player)
            }
            if (isCheckmate(board, player)) {
                newlyEliminated.add(player)
            }
        }

        // If someone was just checkmated
        if (newlyEliminated.isNotEmpty()) {
            val remaining = activePlayers.filter { it !in newlyEliminated }
            if (remaining.size == 1) {
                return GameStatusResult(
                    status = when (remaining[0]) {
                        PlayerColor.WHITE -> GameStatus.WHITE_WINS
                        PlayerColor.BLACK -> GameStatus.BLACK_WINS
                        PlayerColor.RED -> GameStatus.RED_WINS
                    },
                    eliminatedPlayer = newlyEliminated.firstOrNull(),
                    inCheck = inCheck
                )
            }
            return GameStatusResult(
                status = GameStatus.IN_PROGRESS,
                eliminatedPlayer = newlyEliminated.firstOrNull(),
                inCheck = inCheck
            )
        }

        // Check for stalemate of current turn player
        if (isStalemate(board, currentTurn)) {
            // In 3-player, stalemate for one player might just skip their turn
            // If ALL remaining players are stalemated, it's a draw
            val allStalemated = activePlayers.all { isStalemate(board, it) }
            if (allStalemated) {
                return GameStatusResult(
                    status = GameStatus.DRAW,
                    eliminatedPlayer = null,
                    inCheck = inCheck
                )
            }
        }

        return GameStatusResult(
            status = GameStatus.IN_PROGRESS,
            eliminatedPlayer = null,
            inCheck = inCheck
        )
    }

    data class GameStatusResult(
        val status: GameStatus,
        val eliminatedPlayer: PlayerColor?,
        val inCheck: Set<PlayerColor>
    )
}
