package com.hexachess.threeplayer.game

/**
 * HexBoard represents the 3-player hexagonal chess board.
 *
 * Topology:
 * - Uses a hexagonal grid with radius 5 (cells from -5..+5 in each cube axis).
 * - Total playable cells: 91 hexagons (standard hex board with radius 5).
 * - Three players occupy wedge-shaped sectors of 120° each.
 *
 * The board is stored as an immutable map from HexCoord to optional Piece.
 * All mutations return new board instances (functional/immutable style for undo support).
 */
class HexBoard private constructor(
    private val cells: Map<HexCoord, Piece?>,
    val eliminatedPlayers: Set<PlayerColor> = emptySet(),
    val eliminationPolicy: EliminationPolicy = EliminationPolicy.REMOVE_PIECES
) {
    companion object {
        /** Board radius: the hex grid extends from -RADIUS to +RADIUS on each axis */
        const val RADIUS = 5

        /** Generate all valid hex coordinates for a board of given radius */
        fun generateAllCoords(radius: Int = RADIUS): Set<HexCoord> {
            val coords = mutableSetOf<HexCoord>()
            for (q in -radius..radius) {
                for (r in -radius..radius) {
                    val s = -q - r
                    if (s in -radius..radius) {
                        coords.add(HexCoord(q, r, s))
                    }
                }
            }
            return coords
        }

        /** All valid coordinates on the standard board */
        val ALL_COORDS: Set<HexCoord> = generateAllCoords()

        /**
         * Creates a new board with the standard 3-player initial setup.
         *
         * White occupies the bottom sector (positive r direction).
         * Black occupies the upper-left sector (negative q, negative r direction).
         * Red occupies the upper-right sector (positive q, negative r direction).
         *
         * Each player gets: 1 King, 1 Queen, 2 Rooks, 2 Bishops, 2 Knights, 6 Pawns = 14 pieces.
         */
        fun createInitialBoard(policy: EliminationPolicy = EliminationPolicy.REMOVE_PIECES): HexBoard {
            val cells = mutableMapOf<HexCoord, Piece?>()

            // Initialize all cells as empty
            ALL_COORDS.forEach { cells[it] = null }

            // ── WHITE pieces (bottom sector, high r values) ─────────────────
            // Back row (r=5)
            cells[HexCoord.of(-2, 5)]  = Piece(PieceType.ROOK, PlayerColor.WHITE)
            cells[HexCoord.of(-1, 5)]  = Piece(PieceType.KNIGHT, PlayerColor.WHITE)
            cells[HexCoord.of(0, 5)]   = Piece(PieceType.KING, PlayerColor.WHITE)
            cells[HexCoord.of(1, 5)]   = Piece(PieceType.QUEEN, PlayerColor.WHITE)
            cells[HexCoord.of(2, 5)]   = Piece(PieceType.KNIGHT, PlayerColor.WHITE)
            cells[HexCoord.of(3, 5)]   = Piece(PieceType.ROOK, PlayerColor.WHITE)
            // Bishops on second row
            cells[HexCoord.of(-1, 4)]  = Piece(PieceType.BISHOP, PlayerColor.WHITE)
            cells[HexCoord.of(1, 4)]   = Piece(PieceType.BISHOP, PlayerColor.WHITE)
            // Pawns (r=3)
            cells[HexCoord.of(-2, 3)]  = Piece(PieceType.PAWN, PlayerColor.WHITE)
            cells[HexCoord.of(-1, 3)]  = Piece(PieceType.PAWN, PlayerColor.WHITE)
            cells[HexCoord.of(0, 3)]   = Piece(PieceType.PAWN, PlayerColor.WHITE)
            cells[HexCoord.of(1, 3)]   = Piece(PieceType.PAWN, PlayerColor.WHITE)
            cells[HexCoord.of(2, 3)]   = Piece(PieceType.PAWN, PlayerColor.WHITE)
            cells[HexCoord.of(3, 3)]   = Piece(PieceType.PAWN, PlayerColor.WHITE)

            // ── BLACK pieces (upper-left sector, high negative s / positive q+r pattern) ──
            // Rotate White's positions by 120° clockwise using cube coordinate rotation:
            // rotate120CW: (q,r,s) -> (-r,-s,-q)
            cells[HexCoord.of(-5, 2)]  = Piece(PieceType.ROOK, PlayerColor.BLACK)
            cells[HexCoord.of(-5, 1)]  = Piece(PieceType.KNIGHT, PlayerColor.BLACK)
            cells[HexCoord.of(-5, 0)]  = Piece(PieceType.KING, PlayerColor.BLACK)
            cells[HexCoord.of(-5, -1)] = Piece(PieceType.QUEEN, PlayerColor.BLACK)
            cells[HexCoord.of(-5, -2)] = Piece(PieceType.KNIGHT, PlayerColor.BLACK)
            cells[HexCoord.of(-5, -3)] = Piece(PieceType.ROOK, PlayerColor.BLACK)
            // Bishops
            cells[HexCoord.of(-4, 1)]  = Piece(PieceType.BISHOP, PlayerColor.BLACK)
            cells[HexCoord.of(-4, -1)] = Piece(PieceType.BISHOP, PlayerColor.BLACK)
            // Pawns
            cells[HexCoord.of(-3, 2)]  = Piece(PieceType.PAWN, PlayerColor.BLACK)
            cells[HexCoord.of(-3, 1)]  = Piece(PieceType.PAWN, PlayerColor.BLACK)
            cells[HexCoord.of(-3, 0)]  = Piece(PieceType.PAWN, PlayerColor.BLACK)
            cells[HexCoord.of(-3, -1)] = Piece(PieceType.PAWN, PlayerColor.BLACK)
            cells[HexCoord.of(-3, -2)] = Piece(PieceType.PAWN, PlayerColor.BLACK)
            cells[HexCoord.of(-3, -3)] = Piece(PieceType.PAWN, PlayerColor.BLACK)

            // ── RED pieces (upper-right sector) ─────────────────────
            // Rotate White's positions by 240° clockwise (or 120° counter-clockwise):
            // rotate120CCW: (q,r,s) -> (-s,-q,-r)
            cells[HexCoord.of(5, -2)]   = Piece(PieceType.ROOK, PlayerColor.RED)
            cells[HexCoord.of(5, -1)]   = Piece(PieceType.KNIGHT, PlayerColor.RED)
            cells[HexCoord.of(5, 0)]    = Piece(PieceType.KING, PlayerColor.RED)
            cells[HexCoord.of(5, 1)]    = Piece(PieceType.QUEEN, PlayerColor.RED)
            cells[HexCoord.of(5, 2)]    = Piece(PieceType.KNIGHT, PlayerColor.RED)
            cells[HexCoord.of(5, 3)]    = Piece(PieceType.ROOK, PlayerColor.RED)
            // Bishops
            cells[HexCoord.of(4, -1)]   = Piece(PieceType.BISHOP, PlayerColor.RED)
            cells[HexCoord.of(4, 1)]    = Piece(PieceType.BISHOP, PlayerColor.RED)
            // Pawns
            cells[HexCoord.of(3, -2)]   = Piece(PieceType.PAWN, PlayerColor.RED)
            cells[HexCoord.of(3, -1)]   = Piece(PieceType.PAWN, PlayerColor.RED)
            cells[HexCoord.of(3, 0)]    = Piece(PieceType.PAWN, PlayerColor.RED)
            cells[HexCoord.of(3, 1)]    = Piece(PieceType.PAWN, PlayerColor.RED)
            cells[HexCoord.of(3, 2)]    = Piece(PieceType.PAWN, PlayerColor.RED)
            cells[HexCoord.of(3, 3)]    = Piece(PieceType.PAWN, PlayerColor.RED)

            return HexBoard(cells, emptySet(), policy)
        }
    }

    // ── Query methods ───────────────────────────────────────────

    /** Returns true if the coordinate is a valid cell on the board */
    fun isValidCell(coord: HexCoord): Boolean = coord in cells

    /** Gets the piece at a coordinate, or null if empty or off-board */
    fun pieceAt(coord: HexCoord): Piece? = cells[coord]

    /** Returns true if a cell is empty (exists on board, no piece) */
    fun isEmpty(coord: HexCoord): Boolean = isValidCell(coord) && cells[coord] == null

    /** Returns true if a cell contains a piece belonging to the given player */
    fun isOccupiedBy(coord: HexCoord, color: PlayerColor): Boolean =
        cells[coord]?.color == color

    /** Returns true if a cell contains a piece of any player */
    fun isOccupied(coord: HexCoord): Boolean = cells[coord] != null

    /** Gets all pieces belonging to a specific player */
    fun piecesOf(color: PlayerColor): List<Pair<HexCoord, Piece>> =
        cells.entries
            .filter { it.value?.color == color }
            .map { it.key to it.value!! }

    /** Find the king position for a given player */
    fun kingPosition(color: PlayerColor): HexCoord? =
        cells.entries.find { it.value?.type == PieceType.KING && it.value?.color == color }?.key

    /** Get all occupied cells */
    fun allPieces(): List<Pair<HexCoord, Piece>> =
        cells.entries
            .filter { it.value != null }
            .map { it.key to it.value!! }

    /** Get the full cells map (for serialization / rendering) */
    fun getAllCells(): Map<HexCoord, Piece?> = cells.toMap()

    // ── Mutation methods (return new board) ──────────────────────

    /** Place a piece at a coordinate, returning a new board */
    fun placePiece(coord: HexCoord, piece: Piece): HexBoard {
        require(isValidCell(coord)) { "Cannot place piece at invalid coordinate: $coord" }
        val newCells = cells.toMutableMap()
        newCells[coord] = piece
        return HexBoard(newCells, eliminatedPlayers, eliminationPolicy)
    }

    /** Remove a piece from a coordinate, returning a new board */
    fun removePiece(coord: HexCoord): HexBoard {
        require(isValidCell(coord)) { "Cannot remove from invalid coordinate: $coord" }
        val newCells = cells.toMutableMap()
        newCells[coord] = null
        return HexBoard(newCells, eliminatedPlayers, eliminationPolicy)
    }

    /**
     * Execute a move: remove piece from 'from', place (possibly promoted) piece at 'to'.
     * Handles promotion if specified.
     */
    fun applyMove(move: Move): HexBoard {
        val newCells = cells.toMutableMap()
        newCells[move.from] = null

        val movedPiece = if (move.promotion != null) {
            move.piece.copy(type = move.promotion, hasMoved = true)
        } else {
            move.piece.copy(hasMoved = true)
        }
        newCells[move.to] = movedPiece

        return HexBoard(newCells, eliminatedPlayers, eliminationPolicy)
    }

    /** Mark a player as eliminated and handle their pieces according to policy */
    fun eliminatePlayer(color: PlayerColor): HexBoard {
        val newEliminated = eliminatedPlayers + color
        val newCells = cells.toMutableMap()

        when (eliminationPolicy) {
            EliminationPolicy.REMOVE_PIECES -> {
                newCells.entries
                    .filter { it.value?.color == color }
                    .forEach { newCells[it.key] = null }
            }
            EliminationPolicy.NEUTRAL_PIECES -> {
                // Pieces stay on the board but the player can't move them.
                // The piecesOf() query for this color still returns them,
                // but MoveValidator will skip eliminated players.
            }
        }

        return HexBoard(newCells, newEliminated, eliminationPolicy)
    }

    /** Returns the total material value for a player */
    fun materialValue(color: PlayerColor): Int =
        piecesOf(color).sumOf { it.second.type.materialValue }

    /** Count pieces of a given type for a player */
    fun countPieces(color: PlayerColor, type: PieceType): Int =
        piecesOf(color).count { it.second.type == type }

    override fun toString(): String {
        val sb = StringBuilder("HexBoard[\n")
        for (r in -RADIUS..RADIUS) {
            for (q in -RADIUS..RADIUS) {
                val s = -q - r
                if (s in -RADIUS..RADIUS) {
                    val piece = cells[HexCoord(q, r, s)]
                    if (piece != null) {
                        sb.append("  ($q,$r,$s): ${piece.color.displayName} ${piece.type}\n")
                    }
                }
            }
        }
        sb.append("]")
        return sb.toString()
    }
}
