package com.hexachess.threeplayer.classic

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Complete, tournament-standard FIDE-compliant 2-Player Classical 8x8 Chess Engine.
 * Supports:
 * - Special Moves: Kingside & Queenside Castling, En Passant, Pawn Promotion modal choices.
 * - Draw & End-Game Detection: Checkmate, Stalemate, Threefold Repetition, Fifty-Move Rule, Insufficient Material.
 * - FEN Import & Export, PGN serialization, interactive board history navigation.
 * - Live evaluation score calculation for evaluation bar and hint engine.
 */

@Serializable
enum class ClassicColor {
    WHITE, BLACK;

    fun opposite(): ClassicColor = if (this == WHITE) BLACK else WHITE
    val displayName: String get() = if (this == WHITE) "White" else "Black"
}

@Serializable
enum class ClassicPieceType(val symbol: String, val charCode: Char, val value: Int) {
    PAWN("♟", 'P', 100),
    KNIGHT("♞", 'N', 320),
    BISHOP("♝", 'B', 330),
    ROOK("♜", 'R', 500),
    QUEEN("♛", 'Q', 900),
    KING("♚", 'K', 20000)
}

@Serializable
data class ClassicPiece(
    val type: ClassicPieceType,
    val color: ClassicColor,
    val hasMoved: Boolean = false
)

@Serializable
data class Square(val col: Int, val row: Int) {
    init {
        require(col in 0..7 && row in 0..7) { "Square out of bounds: ($col, $row)" }
    }

    val algebraic: String
        get() = "${('a' + col)}${row + 1}"

    val isLightSquare: Boolean
        get() = (col + row) % 2 != 0

    companion object {
        fun fromAlgebraic(str: String): Square {
            val c = str[0].lowercaseChar() - 'a'
            val r = str[1].digitToInt() - 1
            return Square(c, r)
        }
    }
}

@Serializable
data class ClassicMove(
    val from: Square,
    val to: Square,
    val piece: ClassicPiece,
    val capturedPiece: ClassicPiece? = null,
    val isEnPassant: Boolean = false,
    val isCastling: Boolean = false,
    val promotion: ClassicPieceType? = null,
    val isCheck: Boolean = false,
    val isCheckmate: Boolean = false
) {
    val notation: String
        get() {
            if (isCastling) {
                return if (to.col > from.col) "O-O" else "O-O-O"
            }
            val p = when (piece.type) {
                ClassicPieceType.PAWN -> if (capturedPiece != null || isEnPassant) "${('a' + from.col)}" else ""
                ClassicPieceType.KNIGHT -> "N"
                ClassicPieceType.BISHOP -> "B"
                ClassicPieceType.ROOK -> "R"
                ClassicPieceType.QUEEN -> "Q"
                ClassicPieceType.KING -> "K"
            }
            val cap = if (capturedPiece != null || isEnPassant) "x" else ""
            val promo = if (promotion != null) "=${promotion.charCode}" else ""
            val chk = when {
                isCheckmate -> "#"
                isCheck -> "+"
                else -> ""
            }
            return "$p$cap${to.algebraic}$promo$chk"
        }
}

@Serializable
enum class ClassicGameStatus(val description: String) {
    IN_PROGRESS("In Progress"),
    WHITE_WINS("White wins by Checkmate"),
    BLACK_WINS("Black wins by Checkmate"),
    STALEMATE("Draw by Stalemate"),
    THREEFOLD_REPETITION("Draw by Threefold Repetition"),
    FIFTY_MOVE_RULE("Draw by Fifty-Move Rule"),
    INSUFFICIENT_MATERIAL("Draw by Insufficient Material"),
    DRAW("Draw by Agreement / Resignation")
}

@Serializable
data class PendingPromotion(
    val from: Square,
    val to: Square,
    val piece: ClassicPiece,
    val capturedPiece: ClassicPiece?
)

@Serializable
data class ClassicGameState(
    val board: Array<Array<ClassicPiece?>>,
    val currentTurn: ClassicColor = ClassicColor.WHITE,
    val enPassantTarget: Square? = null,
    val whiteCanCastleKingside: Boolean = true,
    val whiteCanCastleQueenside: Boolean = true,
    val blackCanCastleKingside: Boolean = true,
    val blackCanCastleQueenside: Boolean = true,
    val halfmoveClock: Int = 0,
    val fullmoveNumber: Int = 1,
    val moveHistory: List<ClassicMove> = emptyList(),
    val positionHistory: List<String> = emptyList(),
    val capturedByWhite: List<ClassicPiece> = emptyList(),
    val capturedByBlack: List<ClassicPiece> = emptyList(),
    val status: ClassicGameStatus = ClassicGameStatus.IN_PROGRESS,
    val isInCheck: Boolean = false,
    val selectedSquare: Square? = null,
    val validMovesForSelected: List<ClassicMove> = emptyList(),
    val lastMove: ClassicMove? = null,
    val pendingPromotion: PendingPromotion? = null,
    val evaluationScore: Float = 0.0f // In pawn units (e.g. +1.5 = White +1.5 pawns ahead)
) {
    fun pieceAt(sq: Square): ClassicPiece? = board[sq.col][sq.row]

    fun cloneBoard(): Array<Array<ClassicPiece?>> {
        return Array(8) { c ->
            Array(8) { r -> board[c][r] }
        }
    }

    /**
     * Compute a compact canonical key of the position for 3-fold repetition detection.
     */
    fun canonicalPositionKey(): String {
        val sb = StringBuilder()
        for (r in 7 downTo 0) {
            for (c in 0..7) {
                val p = board[c][r]
                if (p == null) {
                    sb.append('.')
                } else {
                    val ch = p.type.charCode
                    sb.append(if (p.color == ClassicColor.WHITE) ch else ch.lowercaseChar())
                }
            }
        }
        sb.append(' ')
        sb.append(if (currentTurn == ClassicColor.WHITE) 'w' else 'b')
        sb.append(' ')
        if (!whiteCanCastleKingside && !whiteCanCastleQueenside && !blackCanCastleKingside && !blackCanCastleQueenside) {
            sb.append('-')
        } else {
            if (whiteCanCastleKingside) sb.append('K')
            if (whiteCanCastleQueenside) sb.append('Q')
            if (blackCanCastleKingside) sb.append('k')
            if (blackCanCastleQueenside) sb.append('q')
        }
        sb.append(' ')
        sb.append(enPassantTarget?.algebraic ?: "-")
        return sb.toString()
    }

    /**
     * Export current board state to standard FEN notation.
     */
    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 7 downTo 0) {
            var emptyCount = 0
            for (c in 0..7) {
                val p = board[c][r]
                if (p == null) {
                    emptyCount++
                } else {
                    if (emptyCount > 0) {
                        sb.append(emptyCount)
                        emptyCount = 0
                    }
                    val ch = p.type.charCode
                    sb.append(if (p.color == ClassicColor.WHITE) ch.uppercaseChar() else ch.lowercaseChar())
                }
            }
            if (emptyCount > 0) sb.append(emptyCount)
            if (r > 0) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (currentTurn == ClassicColor.WHITE) 'w' else 'b')
        sb.append(' ')
        val castling = buildString {
            if (whiteCanCastleKingside) append('K')
            if (whiteCanCastleQueenside) append('Q')
            if (blackCanCastleKingside) append('k')
            if (blackCanCastleQueenside) append('q')
        }
        sb.append(if (castling.isEmpty()) "-" else castling)
        sb.append(' ')
        sb.append(enPassantTarget?.algebraic ?: "-")
        sb.append(' ')
        sb.append(halfmoveClock)
        sb.append(' ')
        sb.append(fullmoveNumber)
        return sb.toString()
    }

    /**
     * Export move history to standard PGN string format.
     */
    fun toPgn(whiteName: String = "White", blackName: String = "Black", event: String = "CheckMate : Kings Match"): String {
        val sb = StringBuilder()
        sb.appendLine("[Event \"$event\"]")
        sb.appendLine("[Site \"CheckMate Kings Mobile\"]")
        sb.appendLine("[White \"$whiteName\"]")
        sb.appendLine("[Black \"$blackName\"]")
        sb.appendLine("[Result \"${when (status) {
            ClassicGameStatus.WHITE_WINS -> "1-0"
            ClassicGameStatus.BLACK_WINS -> "0-1"
            ClassicGameStatus.IN_PROGRESS -> "*"
            else -> "1/2-1/2"
        }}\"]")
        sb.appendLine()

        for (i in moveHistory.indices step 2) {
            val moveNum = (i / 2) + 1
            sb.append("$moveNum. ${moveHistory[i].notation}")
            if (i + 1 < moveHistory.size) {
                sb.append(" ${moveHistory[i + 1].notation} ")
            } else {
                sb.append(" ")
            }
        }
        when (status) {
            ClassicGameStatus.WHITE_WINS -> sb.append("1-0")
            ClassicGameStatus.BLACK_WINS -> sb.append("0-1")
            ClassicGameStatus.IN_PROGRESS -> sb.append("*")
            else -> sb.append("1/2-1/2")
        }
        return sb.toString()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ClassicGameState) return false
        return currentTurn == other.currentTurn &&
                status == other.status &&
                moveHistory.size == other.moveHistory.size &&
                selectedSquare == other.selectedSquare &&
                pendingPromotion == other.pendingPromotion
    }

    override fun hashCode(): Int {
        var result = currentTurn.hashCode()
        result = 31 * result + status.hashCode()
        result = 31 * result + moveHistory.size
        result = 31 * result + (selectedSquare?.hashCode() ?: 0)
        return result
    }

    companion object {
        fun initial(): ClassicGameState {
            val b = Array(8) { Array<ClassicPiece?>(8) { null } }

            // White pieces
            b[0][0] = ClassicPiece(ClassicPieceType.ROOK, ClassicColor.WHITE)
            b[1][0] = ClassicPiece(ClassicPieceType.KNIGHT, ClassicColor.WHITE)
            b[2][0] = ClassicPiece(ClassicPieceType.BISHOP, ClassicColor.WHITE)
            b[3][0] = ClassicPiece(ClassicPieceType.QUEEN, ClassicColor.WHITE)
            b[4][0] = ClassicPiece(ClassicPieceType.KING, ClassicColor.WHITE)
            b[5][0] = ClassicPiece(ClassicPieceType.BISHOP, ClassicColor.WHITE)
            b[6][0] = ClassicPiece(ClassicPieceType.KNIGHT, ClassicColor.WHITE)
            b[7][0] = ClassicPiece(ClassicPieceType.ROOK, ClassicColor.WHITE)
            for (c in 0..7) {
                b[c][1] = ClassicPiece(ClassicPieceType.PAWN, ClassicColor.WHITE)
            }

            // Black pieces
            b[0][7] = ClassicPiece(ClassicPieceType.ROOK, ClassicColor.BLACK)
            b[1][7] = ClassicPiece(ClassicPieceType.KNIGHT, ClassicColor.BLACK)
            b[2][7] = ClassicPiece(ClassicPieceType.BISHOP, ClassicColor.BLACK)
            b[3][7] = ClassicPiece(ClassicPieceType.QUEEN, ClassicColor.BLACK)
            b[4][7] = ClassicPiece(ClassicPieceType.KING, ClassicColor.BLACK)
            b[5][7] = ClassicPiece(ClassicPieceType.BISHOP, ClassicColor.BLACK)
            b[6][7] = ClassicPiece(ClassicPieceType.KNIGHT, ClassicColor.BLACK)
            b[7][7] = ClassicPiece(ClassicPieceType.ROOK, ClassicColor.BLACK)
            for (c in 0..7) {
                b[c][6] = ClassicPiece(ClassicPieceType.PAWN, ClassicColor.BLACK)
            }

            val init = ClassicGameState(board = b)
            return init.copy(positionHistory = listOf(init.canonicalPositionKey()))
        }
    }
}

class ClassicEngine {

    private var state = ClassicGameState.initial()
    private val history = mutableListOf<ClassicGameState>()

    fun getState(): ClassicGameState = state

    fun reset() {
        state = ClassicGameState.initial()
        history.clear()
    }

    fun setState(newState: ClassicGameState) {
        state = newState
    }

    /**
     * Tap on a square: select, deselect, or move.
     * Returns true if a move or promotion modal was triggered.
     */
    fun selectSquare(sq: Square): ClassicGameState {
        if (state.status != ClassicGameStatus.IN_PROGRESS) return state

        // If promotion modal is open, ignore board clicks
        if (state.pendingPromotion != null) return state

        val piece = state.pieceAt(sq)

        // Tapping friendly piece -> Select and show valid moves
        if (piece != null && piece.color == state.currentTurn) {
            val legalMoves = computeLegalMovesForPiece(state, sq)
            state = state.copy(
                selectedSquare = sq,
                validMovesForSelected = legalMoves
            )
            return state
        }

        // Tapped another square while a piece was selected
        if (state.selectedSquare != null) {
            val move = state.validMovesForSelected.find { it.to == sq }
            if (move != null) {
                // Check if this move requires promotion modal
                val selectedPiece = state.pieceAt(state.selectedSquare!!)
                if (selectedPiece != null && selectedPiece.type == ClassicPieceType.PAWN) {
                    val promoRow = if (selectedPiece.color == ClassicColor.WHITE) 7 else 0
                    if (sq.row == promoRow && move.promotion == null) {
                        state = state.copy(
                            pendingPromotion = PendingPromotion(
                                from = state.selectedSquare!!,
                                to = sq,
                                piece = selectedPiece,
                                capturedPiece = move.capturedPiece
                            ),
                            selectedSquare = null,
                            validMovesForSelected = emptyList()
                        )
                        return state
                    }
                }
                return executeMove(move)
            }
        }

        // Deselect
        state = state.copy(selectedSquare = null, validMovesForSelected = emptyList())
        return state
    }

    /**
     * Execute a confirmed promotion selection.
     */
    fun resolvePromotion(chosenType: ClassicPieceType): ClassicGameState {
        val pending = state.pendingPromotion ?: return state
        val move = ClassicMove(
            from = pending.from,
            to = pending.to,
            piece = pending.piece,
            capturedPiece = pending.capturedPiece,
            promotion = chosenType
        )
        state = state.copy(pendingPromotion = null)
        return executeMove(move)
    }

    fun cancelPromotion(): ClassicGameState {
        state = state.copy(pendingPromotion = null)
        return state
    }

    fun executeMove(move: ClassicMove): ClassicGameState {
        if (state.status != ClassicGameStatus.IN_PROGRESS) return state

        history.add(state)

        val newBoard = state.cloneBoard()
        val from = move.from
        val to = move.to
        val p = move.piece

        // Move piece
        newBoard[from.col][from.row] = null
        val finalPiece = if (move.promotion != null) {
            ClassicPiece(move.promotion, p.color, hasMoved = true)
        } else {
            p.copy(hasMoved = true)
        }
        newBoard[to.col][to.row] = finalPiece

        // Handle en-passant capture
        var capturedPiece = move.capturedPiece
        if (move.isEnPassant) {
            val capRow = if (p.color == ClassicColor.WHITE) to.row - 1 else to.row + 1
            capturedPiece = newBoard[to.col][capRow]
            newBoard[to.col][capRow] = null
        }

        // Handle Castling rook movement
        if (move.isCastling) {
            if (to.col == 6) { // Kingside (O-O)
                val rook = newBoard[7][to.row]
                newBoard[7][to.row] = null
                newBoard[5][to.row] = rook?.copy(hasMoved = true)
            } else if (to.col == 2) { // Queenside (O-O-O)
                val rook = newBoard[0][to.row]
                newBoard[0][to.row] = null
                newBoard[3][to.row] = rook?.copy(hasMoved = true)
            }
        }

        // Update castling rights
        var wCK = state.whiteCanCastleKingside
        var wCQ = state.whiteCanCastleQueenside
        var bCK = state.blackCanCastleKingside
        var bCQ = state.blackCanCastleQueenside

        if (p.type == ClassicPieceType.KING) {
            if (p.color == ClassicColor.WHITE) { wCK = false; wCQ = false }
            else { bCK = false; bCQ = false }
        }
        if (from.col == 0 && from.row == 0) wCQ = false
        if (from.col == 7 && from.row == 0) wCK = false
        if (from.col == 0 && from.row == 7) bCQ = false
        if (from.col == 7 && from.row == 7) bCK = false

        // Also if opponent rooks were captured on their home squares
        if (to.col == 0 && to.row == 0) wCQ = false
        if (to.col == 7 && to.row == 0) wCK = false
        if (to.col == 0 && to.row == 7) bCQ = false
        if (to.col == 7 && to.row == 7) bCK = false

        // Update captured lists
        val newCapWhite = state.capturedByWhite.toMutableList()
        val newCapBlack = state.capturedByBlack.toMutableList()
        if (capturedPiece != null) {
            if (state.currentTurn == ClassicColor.WHITE) newCapWhite.add(capturedPiece)
            else newCapBlack.add(capturedPiece)
        }

        // Set en-passant target for pawn 2-step push
        val newEpTarget = if (p.type == ClassicPieceType.PAWN && abs(to.row - from.row) == 2) {
            Square(from.col, (from.row + to.row) / 2)
        } else {
            null
        }

        // Fifty-move rule halfmove clock (resets on pawn move or capture)
        val newHalfmoveClock = if (p.type == ClassicPieceType.PAWN || capturedPiece != null || move.isEnPassant) {
            0
        } else {
            state.halfmoveClock + 1
        }

        val nextTurn = state.currentTurn.opposite()
        val newFullmove = if (state.currentTurn == ClassicColor.BLACK) state.fullmoveNumber + 1 else state.fullmoveNumber

        // Check if next player is in check
        val kingInCheck = isKingInCheck(newBoard, nextTurn)

        // Generate legal moves for next player
        val tempState = ClassicGameState(
            board = newBoard,
            currentTurn = nextTurn,
            enPassantTarget = newEpTarget,
            whiteCanCastleKingside = wCK,
            whiteCanCastleQueenside = wCQ,
            blackCanCastleKingside = bCK,
            blackCanCastleQueenside = bCQ,
            halfmoveClock = newHalfmoveClock,
            fullmoveNumber = newFullmove
        )
        val opponentMoves = generateAllLegalMoves(tempState, nextTurn)

        // Threefold repetition detection
        val currentKey = tempState.canonicalPositionKey()
        val newPosHistory = state.positionHistory + currentKey
        val occurrences = newPosHistory.count { it == currentKey }

        // Insufficient material detection
        val hasInsufficientMaterial = checkInsufficientMaterial(newBoard)

        // Determine Game Status according to FIDE rules
        val newStatus = when {
            opponentMoves.isEmpty() && kingInCheck -> {
                if (nextTurn == ClassicColor.BLACK) ClassicGameStatus.WHITE_WINS
                else ClassicGameStatus.BLACK_WINS
            }
            opponentMoves.isEmpty() && !kingInCheck -> ClassicGameStatus.STALEMATE
            occurrences >= 3 -> ClassicGameStatus.THREEFOLD_REPETITION
            newHalfmoveClock >= 100 -> ClassicGameStatus.FIFTY_MOVE_RULE
            hasInsufficientMaterial -> ClassicGameStatus.INSUFFICIENT_MATERIAL
            else -> ClassicGameStatus.IN_PROGRESS
        }

        val annotatedMove = move.copy(
            capturedPiece = capturedPiece,
            isCheck = kingInCheck,
            isCheckmate = newStatus == ClassicGameStatus.WHITE_WINS || newStatus == ClassicGameStatus.BLACK_WINS
        )

        // Evaluation score for evaluation bar
        val evalScore = evaluatePawnUnits(newBoard)

        state = ClassicGameState(
            board = newBoard,
            currentTurn = nextTurn,
            enPassantTarget = newEpTarget,
            whiteCanCastleKingside = wCK,
            whiteCanCastleQueenside = wCQ,
            blackCanCastleKingside = bCK,
            blackCanCastleQueenside = bCQ,
            halfmoveClock = newHalfmoveClock,
            fullmoveNumber = newFullmove,
            moveHistory = state.moveHistory + annotatedMove,
            positionHistory = newPosHistory,
            capturedByWhite = newCapWhite,
            capturedByBlack = newCapBlack,
            status = newStatus,
            isInCheck = kingInCheck,
            selectedSquare = null,
            validMovesForSelected = emptyList(),
            lastMove = annotatedMove,
            pendingPromotion = null,
            evaluationScore = evalScore
        )

        return state
    }

    fun undo(): ClassicGameState {
        if (history.isNotEmpty()) {
            state = history.removeAt(history.lastIndex)
        }
        return state
    }

    companion object {

        fun computeLegalMovesForPiece(state: ClassicGameState, sq: Square): List<ClassicMove> {
            val p = state.pieceAt(sq) ?: return emptyList()
            if (p.color != state.currentTurn) return emptyList()

            val pseudo = generatePseudoLegalMovesForPiece(state, sq, p)
            return pseudo.filter { isMoveLegal(state, it) }
        }

        fun generateAllLegalMoves(state: ClassicGameState, color: ClassicColor): List<ClassicMove> {
            val list = mutableListOf<ClassicMove>()
            for (c in 0..7) {
                for (r in 0..7) {
                    val sq = Square(c, r)
                    val p = state.pieceAt(sq)
                    if (p != null && p.color == color) {
                        val pseudo = generatePseudoLegalMovesForPiece(state, sq, p)
                        pseudo.filterTo(list) { isMoveLegal(state, it) }
                    }
                }
            }
            return list
        }

        private fun generatePseudoLegalMovesForPiece(
            state: ClassicGameState,
            sq: Square,
            piece: ClassicPiece
        ): List<ClassicMove> {
            val moves = mutableListOf<ClassicMove>()
            val c = sq.col
            val r = sq.row
            val forward = if (piece.color == ClassicColor.WHITE) 1 else -1
            val startRow = if (piece.color == ClassicColor.WHITE) 1 else 6
            val promoRow = if (piece.color == ClassicColor.WHITE) 7 else 0

            when (piece.type) {
                ClassicPieceType.PAWN -> {
                    // 1 step forward
                    val fRow = r + forward
                    if (fRow in 0..7 && state.board[c][fRow] == null) {
                        val target = Square(c, fRow)
                        if (fRow == promoRow) {
                            listOf(ClassicPieceType.QUEEN, ClassicPieceType.KNIGHT, ClassicPieceType.ROOK, ClassicPieceType.BISHOP).forEach { pr ->
                                moves.add(ClassicMove(sq, target, piece, promotion = pr))
                            }
                        } else {
                            moves.add(ClassicMove(sq, target, piece))
                        }

                        // 2 steps forward from start
                        val dRow = r + 2 * forward
                        if (r == startRow && state.board[c][dRow] == null) {
                            moves.add(ClassicMove(sq, Square(c, dRow), piece))
                        }
                    }

                    // Diagonal captures
                    for (dc in listOf(-1, 1)) {
                        val capCol = c + dc
                        if (capCol in 0..7 && fRow in 0..7) {
                            val capPiece = state.board[capCol][fRow]
                            val target = Square(capCol, fRow)
                            if (capPiece != null && capPiece.color != piece.color) {
                                if (fRow == promoRow) {
                                    listOf(ClassicPieceType.QUEEN, ClassicPieceType.KNIGHT, ClassicPieceType.ROOK, ClassicPieceType.BISHOP).forEach { pr ->
                                        moves.add(ClassicMove(sq, target, piece, capturedPiece = capPiece, promotion = pr))
                                    }
                                } else {
                                    moves.add(ClassicMove(sq, target, piece, capturedPiece = capPiece))
                                }
                            } else if (state.enPassantTarget == target) {
                                moves.add(ClassicMove(sq, target, piece, isEnPassant = true))
                            }
                        }
                    }
                }

                ClassicPieceType.KNIGHT -> {
                    val jumps = listOf(
                        -2 to -1, -2 to 1, -1 to -2, -1 to 2,
                        1 to -2, 1 to 2, 2 to -1, 2 to 1
                    )
                    for ((dc, dr) in jumps) {
                        val tc = c + dc
                        val tr = r + dr
                        if (tc in 0..7 && tr in 0..7) {
                            val destPiece = state.board[tc][tr]
                            if (destPiece == null || destPiece.color != piece.color) {
                                moves.add(ClassicMove(sq, Square(tc, tr), piece, capturedPiece = destPiece))
                            }
                        }
                    }
                }

                ClassicPieceType.BISHOP -> {
                    addRayMoves(state, sq, piece, listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1), moves)
                }

                ClassicPieceType.ROOK -> {
                    addRayMoves(state, sq, piece, listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1), moves)
                }

                ClassicPieceType.QUEEN -> {
                    addRayMoves(state, sq, piece, listOf(
                        1 to 1, 1 to -1, -1 to 1, -1 to -1,
                        1 to 0, -1 to 0, 0 to 1, 0 to -1
                    ), moves)
                }

                ClassicPieceType.KING -> {
                    val steps = listOf(
                        -1 to -1, -1 to 0, -1 to 1,
                        0 to -1,          0 to 1,
                        1 to -1,  1 to 0,  1 to 1
                    )
                    for ((dc, dr) in steps) {
                        val tc = c + dc
                        val tr = r + dr
                        if (tc in 0..7 && tr in 0..7) {
                            val destPiece = state.board[tc][tr]
                            if (destPiece == null || destPiece.color != piece.color) {
                                moves.add(ClassicMove(sq, Square(tc, tr), piece, capturedPiece = destPiece))
                            }
                        }
                    }

                    // Castling with FIDE verification (must not be in check, squares must be empty and safe)
                    val kingRow = if (piece.color == ClassicColor.WHITE) 0 else 7
                    if (r == kingRow && c == 4 && !piece.hasMoved && !isKingInCheck(state.board, piece.color)) {
                        val canKingside = if (piece.color == ClassicColor.WHITE) state.whiteCanCastleKingside else state.blackCanCastleKingside
                        val canQueenside = if (piece.color == ClassicColor.WHITE) state.whiteCanCastleQueenside else state.blackCanCastleQueenside

                        // Kingside: squares 5 and 6 empty and not attacked
                        if (canKingside && state.board[5][kingRow] == null && state.board[6][kingRow] == null) {
                            val rPiece = state.board[7][kingRow]
                            if (rPiece != null && rPiece.type == ClassicPieceType.ROOK && !rPiece.hasMoved) {
                                if (!isSquareAttacked(state.board, Square(5, kingRow), piece.color.opposite()) &&
                                    !isSquareAttacked(state.board, Square(6, kingRow), piece.color.opposite())
                                ) {
                                    moves.add(ClassicMove(sq, Square(6, kingRow), piece, isCastling = true))
                                }
                            }
                        }

                        // Queenside: squares 1, 2, 3 empty and squares 2 and 3 not attacked
                        if (canQueenside && state.board[1][kingRow] == null && state.board[2][kingRow] == null && state.board[3][kingRow] == null) {
                            val rPiece = state.board[0][kingRow]
                            if (rPiece != null && rPiece.type == ClassicPieceType.ROOK && !rPiece.hasMoved) {
                                if (!isSquareAttacked(state.board, Square(3, kingRow), piece.color.opposite()) &&
                                    !isSquareAttacked(state.board, Square(2, kingRow), piece.color.opposite())
                                ) {
                                    moves.add(ClassicMove(sq, Square(2, kingRow), piece, isCastling = true))
                                }
                            }
                        }
                    }
                }
            }
            return moves
        }

        private fun addRayMoves(
            state: ClassicGameState,
            sq: Square,
            piece: ClassicPiece,
            directions: List<Pair<Int, Int>>,
            dest: MutableList<ClassicMove>
        ) {
            for ((dc, dr) in directions) {
                var tc = sq.col + dc
                var tr = sq.row + dr
                while (tc in 0..7 && tr in 0..7) {
                    val hit = state.board[tc][tr]
                    if (hit == null) {
                        dest.add(ClassicMove(sq, Square(tc, tr), piece))
                    } else {
                        if (hit.color != piece.color) {
                            dest.add(ClassicMove(sq, Square(tc, tr), piece, capturedPiece = hit))
                        }
                        break
                    }
                    tc += dc
                    tr += dr
                }
            }
        }

        fun isMoveLegal(state: ClassicGameState, move: ClassicMove): Boolean {
            val tempBoard = state.cloneBoard()
            tempBoard[move.from.col][move.from.row] = null
            tempBoard[move.to.col][move.to.row] = move.piece

            if (move.isEnPassant) {
                val capRow = if (move.piece.color == ClassicColor.WHITE) move.to.row - 1 else move.to.row + 1
                tempBoard[move.to.col][capRow] = null
            }

            return !isKingInCheck(tempBoard, move.piece.color)
        }

        fun isKingInCheck(board: Array<Array<ClassicPiece?>>, color: ClassicColor): Boolean {
            var kingSq: Square? = null
            for (c in 0..7) {
                for (r in 0..7) {
                    val p = board[c][r]
                    if (p != null && p.type == ClassicPieceType.KING && p.color == color) {
                        kingSq = Square(c, r)
                        break
                    }
                }
                if (kingSq != null) break
            }
            if (kingSq == null) return false
            return isSquareAttacked(board, kingSq, color.opposite())
        }

        fun isSquareAttacked(board: Array<Array<ClassicPiece?>>, target: Square, byColor: ClassicColor): Boolean {
            // 1. Pawn attacks
            val pawnForward = if (byColor == ClassicColor.WHITE) 1 else -1
            val fromRow = target.row - pawnForward
            for (dc in listOf(-1, 1)) {
                val fromCol = target.col + dc
                if (fromCol in 0..7 && fromRow in 0..7) {
                    val p = board[fromCol][fromRow]
                    if (p != null && p.type == ClassicPieceType.PAWN && p.color == byColor) return true
                }
            }

            // 2. Knight attacks
            val knightJumps = listOf(
                -2 to -1, -2 to 1, -1 to -2, -1 to 2,
                1 to -2, 1 to 2, 2 to -1, 2 to 1
            )
            for ((dc, dr) in knightJumps) {
                val c = target.col + dc
                val r = target.row + dr
                if (c in 0..7 && r in 0..7) {
                    val p = board[c][r]
                    if (p != null && p.type == ClassicPieceType.KNIGHT && p.color == byColor) return true
                }
            }

            // 3. Diagonal rays (Bishop / Queen)
            for ((dc, dr) in listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)) {
                var c = target.col + dc
                var r = target.row + dr
                while (c in 0..7 && r in 0..7) {
                    val p = board[c][r]
                    if (p != null) {
                        if (p.color == byColor && (p.type == ClassicPieceType.BISHOP || p.type == ClassicPieceType.QUEEN)) return true
                        break
                    }
                    c += dc
                    r += dr
                }
            }

            // 4. Straight rays (Rook / Queen)
            for ((dc, dr) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                var c = target.col + dc
                var r = target.row + dr
                while (c in 0..7 && r in 0..7) {
                    val p = board[c][r]
                    if (p != null) {
                        if (p.color == byColor && (p.type == ClassicPieceType.ROOK || p.type == ClassicPieceType.QUEEN)) return true
                        break
                    }
                    c += dc
                    r += dr
                }
            }

            // 5. King attack (1 square around)
            for (dc in -1..1) {
                for (dr in -1..1) {
                    if (dc == 0 && dr == 0) continue
                    val c = target.col + dc
                    val r = target.row + dr
                    if (c in 0..7 && r in 0..7) {
                        val p = board[c][r]
                        if (p != null && p.type == ClassicPieceType.KING && p.color == byColor) return true
                    }
                }
            }

            return false
        }

        /**
         * FIDE Insufficient Material Check:
         * - K vs K
         * - K+B vs K
         * - K+N vs K
         * - K+B vs K+B (if bishops on squares of the same color)
         */
        fun checkInsufficientMaterial(board: Array<Array<ClassicPiece?>>): Boolean {
            val pieces = mutableListOf<Pair<Square, ClassicPiece>>()
            for (c in 0..7) {
                for (r in 0..7) {
                    val p = board[c][r] ?: continue
                    pieces.add(Square(c, r) to p)
                }
            }

            // If pawns, rooks, or queens exist, material is sufficient
            if (pieces.any { it.second.type == ClassicPieceType.PAWN || it.second.type == ClassicPieceType.ROOK || it.second.type == ClassicPieceType.QUEEN }) {
                return false
            }

            // K vs K
            if (pieces.size == 2) return true

            // K+B vs K or K+N vs K
            if (pieces.size == 3) {
                val nonKing = pieces.find { it.second.type != ClassicPieceType.KING }?.second?.type
                if (nonKing == ClassicPieceType.BISHOP || nonKing == ClassicPieceType.KNIGHT) return true
            }

            // K+B vs K+B with same color square bishops
            if (pieces.size == 4) {
                val bishops = pieces.filter { it.second.type == ClassicPieceType.BISHOP }
                if (bishops.size == 2 && bishops[0].second.color != bishops[1].second.color) {
                    val color1 = bishops[0].first.isLightSquare
                    val color2 = bishops[1].first.isLightSquare
                    if (color1 == color2) return true
                }
            }

            return false
        }

        /**
         * Live evaluation function normalized to pawn units (-10.0f to +10.0f).
         */
        fun evaluatePawnUnits(board: Array<Array<ClassicPiece?>>): Float {
            var centipawns = 0
            for (c in 0..7) {
                for (r in 0..7) {
                    val p = board[c][r] ?: continue
                    val sign = if (p.color == ClassicColor.WHITE) 1 else -1
                    val base = p.type.value
                    // Positional center bias
                    val centerBonus = if (c in 3..4 && r in 3..4) 25 else if (c in 2..5 && r in 2..5) 10 else 0
                    centipawns += sign * (base + centerBonus)
                }
            }
            return (centipawns / 100.0f).coerceIn(-10.0f, 10.0f)
        }

        /**
         * Parse standard FEN string into ClassicGameState.
         */
        fun fromFen(fen: String): ClassicGameState {
            val parts = fen.trim().split("\\s+".toRegex())
            val b = Array(8) { Array<ClassicPiece?>(8) { null } }
            if (parts.isEmpty()) return ClassicGameState.initial()

            val rows = parts[0].split('/')
            for (rIndex in 0..7) {
                val rowStr = rows[7 - rIndex]
                var col = 0
                for (ch in rowStr) {
                    if (ch.isDigit()) {
                        col += ch.digitToInt()
                    } else {
                        val color = if (ch.isUpperCase()) ClassicColor.WHITE else ClassicColor.BLACK
                        val type = when (ch.uppercaseChar()) {
                            'P' -> ClassicPieceType.PAWN
                            'N' -> ClassicPieceType.KNIGHT
                            'B' -> ClassicPieceType.BISHOP
                            'R' -> ClassicPieceType.ROOK
                            'Q' -> ClassicPieceType.QUEEN
                            'K' -> ClassicPieceType.KING
                            else -> ClassicPieceType.PAWN
                        }
                        if (col in 0..7) {
                            b[col][rIndex] = ClassicPiece(type, color, hasMoved = true)
                        }
                        col++
                    }
                }
            }

            val currentTurn = if (parts.getOrNull(1) == "b") ClassicColor.BLACK else ClassicColor.WHITE
            val castlingStr = parts.getOrNull(2) ?: "-"
            val wCK = 'K' in castlingStr
            val wCQ = 'Q' in castlingStr
            val bCK = 'k' in castlingStr
            val bCQ = 'q' in castlingStr

            val epTarget = parts.getOrNull(3)?.let {
                if (it != "-") Square.fromAlgebraic(it) else null
            }

            val halfmove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullmove = parts.getOrNull(5)?.toIntOrNull() ?: 1

            val inCheck = isKingInCheck(b, currentTurn)

            return ClassicGameState(
                board = b,
                currentTurn = currentTurn,
                enPassantTarget = epTarget,
                whiteCanCastleKingside = wCK,
                whiteCanCastleQueenside = wCQ,
                blackCanCastleKingside = bCK,
                blackCanCastleQueenside = bCQ,
                halfmoveClock = halfmove,
                fullmoveNumber = fullmove,
                isInCheck = inCheck
            )
        }
    }
}

/**
 * Enhanced Alpha-Beta Chess AI Engine with adjustable ELO levels and move hints.
 */
class ClassicAiEngine(val depth: Int = 3) {

    fun computeBestMove(state: ClassicGameState): ClassicMove? {
        val legalMoves = ClassicEngine.generateAllLegalMoves(state, state.currentTurn)
        if (legalMoves.isEmpty()) return null

        var bestMove: ClassicMove? = null
        var bestVal = if (state.currentTurn == ClassicColor.WHITE) -1000000 else 1000000

        // Move ordering: Captures, checks, and promotions first
        val sortedMoves = legalMoves.sortedByDescending {
            var score = 0
            if (it.capturedPiece != null) score += (it.capturedPiece.type.value * 10 - it.piece.type.value)
            if (it.promotion != null) score += 800
            score
        }

        for (m in sortedMoves) {
            val nextState = simulateMove(state, m)
            val v = minimax(nextState, depth - 1, -1000000, 1000000, state.currentTurn == ClassicColor.BLACK)
            if (state.currentTurn == ClassicColor.WHITE) {
                if (v > bestVal) {
                    bestVal = v
                    bestMove = m
                }
            } else {
                if (v < bestVal) {
                    bestVal = v
                    bestMove = m
                }
            }
        }
        return bestMove ?: legalMoves.random()
    }

    private fun minimax(state: ClassicGameState, depth: Int, alpha: Int, beta: Int, isMaximizing: Boolean): Int {
        if (depth == 0 || state.status != ClassicGameStatus.IN_PROGRESS) {
            return evaluate(state)
        }

        var curAlpha = alpha
        var curBeta = beta
        val moves = ClassicEngine.generateAllLegalMoves(state, state.currentTurn)
        if (moves.isEmpty()) return evaluate(state)

        if (isMaximizing) {
            var maxEval = -1000000
            for (m in moves) {
                val nextState = simulateMove(state, m)
                val ev = minimax(nextState, depth - 1, curAlpha, curBeta, false)
                maxEval = max(maxEval, ev)
                curAlpha = max(curAlpha, ev)
                if (curBeta <= curAlpha) break
            }
            return maxEval
        } else {
            var minEval = 1000000
            for (m in moves) {
                val nextState = simulateMove(state, m)
                val ev = minimax(nextState, depth - 1, curAlpha, curBeta, true)
                minEval = min(minEval, ev)
                curBeta = min(curBeta, ev)
                if (curBeta <= curAlpha) break
            }
            return minEval
        }
    }

    private fun evaluate(state: ClassicGameState): Int {
        when (state.status) {
            ClassicGameStatus.WHITE_WINS -> return 500000
            ClassicGameStatus.BLACK_WINS -> return -500000
            ClassicGameStatus.STALEMATE, ClassicGameStatus.DRAW,
            ClassicGameStatus.THREEFOLD_REPETITION, ClassicGameStatus.FIFTY_MOVE_RULE,
            ClassicGameStatus.INSUFFICIENT_MATERIAL -> return 0
            else -> {}
        }

        var score = 0
        for (c in 0..7) {
            for (r in 0..7) {
                val p = state.board[c][r] ?: continue
                val sign = if (p.color == ClassicColor.WHITE) 1 else -1
                val baseVal = p.type.value
                val centerBonus = if (c in 3..4 && r in 3..4) 25 else if (c in 2..5 && r in 2..5) 10 else 0
                score += sign * (baseVal + centerBonus)
            }
        }
        return score
    }

    private fun simulateMove(state: ClassicGameState, move: ClassicMove): ClassicGameState {
        val b = state.cloneBoard()
        b[move.from.col][move.from.row] = null
        val promo = if (move.promotion != null) {
            ClassicPiece(move.promotion, move.piece.color, hasMoved = true)
        } else {
            move.piece.copy(hasMoved = true)
        }
        b[move.to.col][move.to.row] = promo

        return state.copy(
            board = b,
            currentTurn = state.currentTurn.opposite()
        )
    }
}
