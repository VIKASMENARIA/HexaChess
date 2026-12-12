package com.hexachess.threeplayer.game

/**
 * MoveGenerator computes all valid moves for a piece on the hexagonal board.
 *
 * Hex movement rules:
 * - Rook: slides along the 6 axial directions (edge-to-edge).
 * - Bishop: slides along the 6 diagonal directions (vertex-to-vertex).
 * - Queen: slides along all 12 directions (axial + diagonal).
 * - King: moves one step in any of the 12 directions.
 * - Knight: jumps in an L-shape adapted for hex grids.
 * - Pawn: moves toward the opponent's sector with capture on adjacent diagonals.
 */
object MoveGenerator {

    /**
     * Hex Knight move offsets.
     * On a hex grid the "L-shape" is: move 2 steps in one axial direction
     * then 1 step in an adjacent (non-opposite) axial direction.
     * This yields 12 possible knight destinations.
     */
    private val KNIGHT_OFFSETS: List<HexCoord> = buildList {
        val axials = HexCoord.AXIAL_DIRECTIONS
        for (i in axials.indices) {
            val primary = axials[i]
            // Adjacent directions are at index (i+1)%6 and (i+5)%6
            val adj1 = axials[(i + 1) % 6]
            val adj2 = axials[(i + 5) % 6]
            add(primary * 2 + adj1)
            add(primary * 2 + adj2)
        }
    }.distinct()

    /**
     * Generate all pseudo-legal moves for a piece at the given coordinate.
     * "Pseudo-legal" means we check board boundaries and basic capture rules
     * but do NOT yet verify whether the move leaves the player's own king in check.
     * That filtering is done by MoveValidator.
     */
    fun generatePseudoLegalMoves(
        board: HexBoard,
        coord: HexCoord,
        piece: Piece
    ): List<Move> {
        if (piece.color in board.eliminatedPlayers) return emptyList()

        return when (piece.type) {
            PieceType.PAWN   -> generatePawnMoves(board, coord, piece)
            PieceType.KNIGHT -> generateKnightMoves(board, coord, piece)
            PieceType.BISHOP -> generateSlidingMoves(board, coord, piece, HexCoord.DIAGONAL_DIRECTIONS)
            PieceType.ROOK   -> generateSlidingMoves(board, coord, piece, HexCoord.AXIAL_DIRECTIONS)
            PieceType.QUEEN  -> generateSlidingMoves(board, coord, piece, HexCoord.AXIAL_DIRECTIONS + HexCoord.DIAGONAL_DIRECTIONS)
            PieceType.KING   -> generateKingMoves(board, coord, piece)
        }
    }

    // ── Sliding pieces (Rook, Bishop, Queen) ────────────────────

    private fun generateSlidingMoves(
        board: HexBoard,
        from: HexCoord,
        piece: Piece,
        directions: List<HexCoord>
    ): List<Move> {
        val moves = mutableListOf<Move>()
        for (dir in directions) {
            var current = from
            while (true) {
                current = current + dir
                if (!board.isValidCell(current)) break

                val targetPiece = board.pieceAt(current)
                if (targetPiece == null) {
                    // Empty cell — can move here
                    moves.add(Move(from = from, to = current, piece = piece))
                } else if (targetPiece.color != piece.color) {
                    // Enemy piece — can capture, then stop sliding
                    moves.add(Move(from = from, to = current, piece = piece, capturedPiece = targetPiece))
                    break
                } else {
                    // Friendly piece — blocked
                    break
                }
            }
        }
        return moves
    }

    // ── Knight ──────────────────────────────────────────────────

    private fun generateKnightMoves(
        board: HexBoard,
        from: HexCoord,
        piece: Piece
    ): List<Move> {
        val moves = mutableListOf<Move>()
        for (offset in KNIGHT_OFFSETS) {
            val target = from + offset
            if (!board.isValidCell(target)) continue

            val targetPiece = board.pieceAt(target)
            if (targetPiece == null) {
                moves.add(Move(from = from, to = target, piece = piece))
            } else if (targetPiece.color != piece.color) {
                moves.add(Move(from = from, to = target, piece = piece, capturedPiece = targetPiece))
            }
        }
        return moves
    }

    // ── King ────────────────────────────────────────────────────

    private fun generateKingMoves(
        board: HexBoard,
        from: HexCoord,
        piece: Piece
    ): List<Move> {
        val moves = mutableListOf<Move>()
        val allDirs = HexCoord.AXIAL_DIRECTIONS + HexCoord.DIAGONAL_DIRECTIONS
        for (dir in allDirs) {
            val target = from + dir
            if (!board.isValidCell(target)) continue

            val targetPiece = board.pieceAt(target)
            if (targetPiece == null) {
                moves.add(Move(from = from, to = target, piece = piece))
            } else if (targetPiece.color != piece.color) {
                moves.add(Move(from = from, to = target, piece = piece, capturedPiece = targetPiece))
            }
        }
        return moves
    }

    // ── Pawn ────────────────────────────────────────────────────

    /**
     * Pawn movement direction depends on the player color.
     * Each player's pawns advance TOWARD the board center and then through
     * toward the opposing sector.
     *
     * White pawns: advance in -r direction (northward)
     * Black pawns: advance in +q direction (toward right)
     * Red pawns: advance in +r direction and -q direction (toward left/down)
     *
     * Actually for a 3-player hex board, we define:
     * - White (bottom): pawns go NW and NE (decreasing r)
     * - Black (left): pawns go E and SE (increasing q)
     * - Red (right): pawns go W and SW (decreasing q)
     */
    private fun generatePawnMoves(
        board: HexBoard,
        from: HexCoord,
        piece: Piece
    ): List<Move> {
        val moves = mutableListOf<Move>()

        val (forwardDirs, captureDirs, homeRank, promoCheck) = getPawnDirections(piece.color)

        // Forward move (1 step, no capture)
        for (fwd in forwardDirs) {
            val target = from + fwd
            if (board.isValidCell(target) && board.isEmpty(target)) {
                addPawnMoveWithPromotion(moves, from, target, piece, null, promoCheck)
            }
        }

        // Double-step from home position
        if (!piece.hasMoved && homeRank(from)) {
            for (fwd in forwardDirs) {
                val intermediate = from + fwd
                val target = intermediate + fwd
                if (board.isValidCell(intermediate) && board.isEmpty(intermediate) &&
                    board.isValidCell(target) && board.isEmpty(target)) {
                    moves.add(Move(from = from, to = target, piece = piece))
                }
            }
        }

        // Capture moves (diagonal forward)
        for (capDir in captureDirs) {
            val target = from + capDir
            if (!board.isValidCell(target)) continue
            val targetPiece = board.pieceAt(target)
            if (targetPiece != null && targetPiece.color != piece.color) {
                addPawnMoveWithPromotion(moves, from, target, piece, targetPiece, promoCheck)
            }
        }

        return moves
    }

    /**
     * Returns pawn movement configuration for each player color.
     */
    private fun getPawnDirections(color: PlayerColor): PawnConfig {
        return when (color) {
            PlayerColor.WHITE -> PawnConfig(
                forwardDirs = listOf(HexCoord.DIR_NW, HexCoord.DIR_NE),
                captureDirs = listOf(HexCoord.DIR_NW, HexCoord.DIR_NE, HexCoord.DIR_W, HexCoord.DIR_E),
                homeRank = { coord -> coord.r == 3 },
                promoCheck = { coord -> coord.r <= -3 }
            )
            PlayerColor.BLACK -> PawnConfig(
                forwardDirs = listOf(HexCoord.DIR_E, HexCoord.DIR_SE),
                captureDirs = listOf(HexCoord.DIR_E, HexCoord.DIR_SE, HexCoord.DIR_NE, HexCoord.DIR_SW),
                homeRank = { coord -> coord.q == -3 },
                promoCheck = { coord -> coord.q >= 3 }
            )
            PlayerColor.RED -> PawnConfig(
                forwardDirs = listOf(HexCoord.DIR_W, HexCoord.DIR_SW),
                captureDirs = listOf(HexCoord.DIR_W, HexCoord.DIR_SW, HexCoord.DIR_NW, HexCoord.DIR_SE),
                homeRank = { coord -> coord.q == 3 },
                promoCheck = { coord -> coord.q <= -3 }
            )
        }
    }

    private fun addPawnMoveWithPromotion(
        moves: MutableList<Move>,
        from: HexCoord,
        to: HexCoord,
        piece: Piece,
        captured: Piece?,
        promoCheck: (HexCoord) -> Boolean
    ) {
        if (promoCheck(to)) {
            // Promote to all possible piece types
            for (promoType in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                moves.add(Move(from = from, to = to, piece = piece, capturedPiece = captured, promotion = promoType))
            }
        } else {
            moves.add(Move(from = from, to = to, piece = piece, capturedPiece = captured))
        }
    }

    private data class PawnConfig(
        val forwardDirs: List<HexCoord>,
        val captureDirs: List<HexCoord>,
        val homeRank: (HexCoord) -> Boolean,
        val promoCheck: (HexCoord) -> Boolean
    )
}
