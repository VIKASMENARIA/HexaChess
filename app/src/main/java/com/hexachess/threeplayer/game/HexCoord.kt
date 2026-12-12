package com.hexachess.threeplayer.game

import kotlinx.serialization.Serializable

/**
 * Cube coordinate on a hexagonal grid.
 * Invariant: q + r + s == 0
 *
 * The board uses a "pointy-top" hex orientation.
 * Six axial directions and six diagonal directions are defined below.
 */
@Serializable
data class HexCoord(val q: Int, val r: Int, val s: Int) {

    init {
        require(q + r + s == 0) { "Invalid cube coordinate: q=$q r=$r s=$s (sum=${q + r + s})" }
    }

    companion object {
        /** Factory that computes s automatically */
        fun of(q: Int, r: Int): HexCoord = HexCoord(q, r, -q - r)

        // ── Six axial (edge-sharing) directions ──────────────────
        val DIR_E  = HexCoord(+1, 0, -1)   // East
        val DIR_W  = HexCoord(-1, 0, +1)   // West
        val DIR_NE = HexCoord(+1, -1, 0)   // North-East
        val DIR_NW = HexCoord(0, -1, +1)   // North-West
        val DIR_SE = HexCoord(0, +1, -1)   // South-East
        val DIR_SW = HexCoord(-1, +1, 0)   // South-West

        /** All six axial directions (hex neighbours) */
        val AXIAL_DIRECTIONS = listOf(DIR_E, DIR_NE, DIR_NW, DIR_W, DIR_SW, DIR_SE)

        // ── Six diagonal directions (vertex-sharing, skip one cell) ──
        val DIAG_ENE = HexCoord(+2, -1, -1)
        val DIAG_NNW = HexCoord(+1, -2, +1)
        val DIAG_WNW = HexCoord(-1, -1, +2)
        val DIAG_WSW = HexCoord(-2, +1, +1)
        val DIAG_SSE = HexCoord(-1, +2, -1)
        val DIAG_ESE = HexCoord(+1, +1, -2)

        val DIAGONAL_DIRECTIONS = listOf(DIAG_ENE, DIAG_NNW, DIAG_WNW, DIAG_WSW, DIAG_SSE, DIAG_ESE)
    }

    /** Hex addition */
    operator fun plus(other: HexCoord): HexCoord = HexCoord(q + other.q, r + other.r, s + other.s)

    /** Scalar multiplication */
    operator fun times(scalar: Int): HexCoord = HexCoord(q * scalar, r * scalar, s * scalar)

    /** Hex subtraction */
    operator fun minus(other: HexCoord): HexCoord = HexCoord(q - other.q, r - other.r, s - other.s)

    /** Hex distance (number of steps along axial directions) */
    fun distanceTo(other: HexCoord): Int =
        maxOf(
            kotlin.math.abs(q - other.q),
            kotlin.math.abs(r - other.r),
            kotlin.math.abs(s - other.s)
        )

    /** All six axial neighbours */
    fun neighbours(): List<HexCoord> = AXIAL_DIRECTIONS.map { this + it }
}
