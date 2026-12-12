package com.hexachess.threeplayer.game

import kotlinx.serialization.Serializable

/**
 * The three players in a HexaChess 3P game.
 */
@Serializable
enum class PlayerColor {
    WHITE,
    BLACK,
    RED;

    /** Returns the next player in turn rotation order: White -> Black -> Red -> White */
    fun next(): PlayerColor = when (this) {
        WHITE -> BLACK
        BLACK -> RED
        RED -> WHITE
    }

    /** Returns the previous player in turn rotation order */
    fun previous(): PlayerColor = when (this) {
        WHITE -> RED
        BLACK -> WHITE
        RED -> BLACK
    }

    /** Display name for the UI */
    val displayName: String
        get() = when (this) {
            WHITE -> "White"
            BLACK -> "Black"
            RED -> "Red"
        }
}

/**
 * Standard chess piece types, adapted for hexagonal play.
 */
@Serializable
enum class PieceType {
    PAWN,
    KNIGHT,
    BISHOP,
    ROOK,
    QUEEN,
    KING;

    /** Material value used for AI evaluation */
    val materialValue: Int
        get() = when (this) {
            PAWN -> 100
            KNIGHT -> 320
            BISHOP -> 330
            ROOK -> 500
            QUEEN -> 900
            KING -> 20000
        }

    /** Unicode symbol for display (White-colored glyphs; coloring handled by UI) */
    val symbol: String
        get() = when (this) {
            KING -> "♚"
            QUEEN -> "♛"
            ROOK -> "♜"
            BISHOP -> "♝"
            KNIGHT -> "♞"
            PAWN -> "♟"
        }
}

/**
 * A chess piece on the hex board.
 */
@Serializable
data class Piece(
    val type: PieceType,
    val color: PlayerColor,
    val hasMoved: Boolean = false
)

/**
 * Represents a single move in the game. Serializable for network transmission.
 */
@Serializable
data class Move(
    val from: HexCoord,
    val to: HexCoord,
    val piece: Piece,
    val capturedPiece: Piece? = null,
    val promotion: PieceType? = null,
    val isCheck: Boolean = false,
    val isCheckmate: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    /** Algebraic-style notation for move history display */
    fun toNotation(): String {
        val pieceChar = when (piece.type) {
            PieceType.PAWN -> ""
            PieceType.KNIGHT -> "N"
            PieceType.BISHOP -> "B"
            PieceType.ROOK -> "R"
            PieceType.QUEEN -> "Q"
            PieceType.KING -> "K"
        }
        val capture = if (capturedPiece != null) "x" else ""
        val target = "(${to.q},${to.r})"
        val promo = if (promotion != null) "=${promotion.symbol}" else ""
        val check = when {
            isCheckmate -> "#"
            isCheck -> "+"
            else -> ""
        }
        return "$pieceChar$capture$target$promo$check"
    }
}

/**
 * Overall state of the game at any point.
 */
@Serializable
enum class GameStatus {
    IN_PROGRESS,
    WHITE_WINS,
    BLACK_WINS,
    RED_WINS,
    STALEMATE,
    DRAW
}

/**
 * Configuration for what happens when a player is eliminated.
 */
@Serializable
enum class EliminationPolicy {
    /** Eliminated player's pieces are removed from the board */
    REMOVE_PIECES,
    /** Eliminated player's pieces become neutral obstacles (cannot move, but block) */
    NEUTRAL_PIECES
}
