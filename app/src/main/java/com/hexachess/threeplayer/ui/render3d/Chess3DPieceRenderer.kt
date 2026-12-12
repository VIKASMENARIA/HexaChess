package com.hexachess.threeplayer.ui.render3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.hexachess.threeplayer.classic.ClassicColor
import com.hexachess.threeplayer.classic.ClassicPieceType
import com.hexachess.threeplayer.game.PieceType
import com.hexachess.threeplayer.game.PlayerColor
import com.hexachess.threeplayer.ui.theme.*

/**
 * High-End 3D Sculpted Chess Piece Vector Renderer.
 * Supports:
 * - Normal Classic Black & White tournament chess pieces.
 * - 3-Player Royal Indian Chaturanga piece materials (Ivory, Peacock, Kesari).
 * - Ambient ground drop shadows (offset & blurred based on elevation z).
 * - Multi-tier beveled pedestals, specular sheen, and hand-sculpted finials.
 */
object Chess3DPieceRenderer {

    enum class PieceMaterial {
        CLASSIC_WHITE,    // Normal standard White piece (pure polished ivory/white)
        CLASSIC_BLACK,    // Normal standard Black piece (deep rich onyx/ebony black)
        IVORY_GOLD,       // 3P Player 1: Ivory with gold trim
        OBSIDIAN_PEACOCK, // 3P Player 2: Obsidian with peacock cyan rim
        KESARI_RUBY       // 3P Player 3: Imperial saffron-crimson
    }

    /**
     * Render a 3-Player Hex piece in 3D.
     */
    fun drawHexPiece3D(
        drawScope: DrawScope,
        pieceType: PieceType,
        playerColor: PlayerColor,
        center: Offset,
        size: Float,
        elevation: Float = 0f,
        isCheck: Boolean = false
    ) {
        val material = when (playerColor) {
            PlayerColor.WHITE -> PieceMaterial.IVORY_GOLD
            PlayerColor.BLACK -> PieceMaterial.OBSIDIAN_PEACOCK
            PlayerColor.RED -> PieceMaterial.KESARI_RUBY
        }
        val classicType = when (pieceType) {
            PieceType.PAWN -> ClassicPieceType.PAWN
            PieceType.KNIGHT -> ClassicPieceType.KNIGHT
            PieceType.BISHOP -> ClassicPieceType.BISHOP
            PieceType.ROOK -> ClassicPieceType.ROOK
            PieceType.QUEEN -> ClassicPieceType.QUEEN
            PieceType.KING -> ClassicPieceType.KING
        }
        drawPiece3D(drawScope, classicType, material, center, size, elevation, isCheck)
    }

    /**
     * Render a 2-Player Classical piece in Normal Standard Black & White.
     */
    fun drawClassicPiece3D(
        drawScope: DrawScope,
        pieceType: ClassicPieceType,
        color: ClassicColor,
        center: Offset,
        size: Float,
        elevation: Float = 0f,
        isCheck: Boolean = false
    ) {
        val material = when (color) {
            ClassicColor.WHITE -> PieceMaterial.CLASSIC_WHITE
            ClassicColor.BLACK -> PieceMaterial.CLASSIC_BLACK
        }
        drawPiece3D(drawScope, pieceType, material, center, size, elevation, isCheck)
    }

    /**
     * Master 3D Piece drawing function.
     */
    fun drawPiece3D(
        drawScope: DrawScope,
        pieceType: ClassicPieceType,
        material: PieceMaterial,
        center: Offset,
        size: Float,
        elevation: Float = 0f,
        isCheck: Boolean = false
    ) {
        with(drawScope) {
            val liftOffset = elevation * size * 0.22f
            val shadowOffset = (size * 0.12f) + (elevation * size * 0.18f)
            val shadowRadiusX = (size * 0.38f) * (1f + elevation * 0.35f)
            val shadowRadiusY = (size * 0.18f) * (1f + elevation * 0.35f)
            val shadowAlpha = 0.55f / (1f + elevation * 1.5f)

            // 1. Draw 3D Ground Drop Shadow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Transparent),
                    center = Offset(center.x + shadowOffset * 0.5f, center.y + shadowOffset),
                    radius = shadowRadiusX
                ),
                topLeft = Offset(center.x - shadowRadiusX + shadowOffset * 0.5f, center.y + shadowOffset - shadowRadiusY),
                size = Size(shadowRadiusX * 2f, shadowRadiusY * 2f)
            )

            val pc = Offset(center.x, center.y - liftOffset)
            val scale = 1f + (elevation * 0.1f)
            val s = size * scale

            // Check threat aura
            if (isCheck) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF1744).copy(alpha = 0.65f), Color.Transparent),
                        center = pc,
                        radius = s * 0.65f
                    ),
                    radius = s * 0.65f,
                    center = pc
                )
            }

            // Material Gradients
            val (baseGradient, highlightColor, trimColor, rimLight) = when (material) {
                // NORMAL CLASSIC WHITE PIECE
                PieceMaterial.CLASSIC_WHITE -> Tuple4(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8F9FA), Color(0xFFE2E8F0), Color(0xFFCBD5E1)),
                        start = Offset(pc.x - s * 0.4f, pc.y - s * 0.5f),
                        end = Offset(pc.x + s * 0.4f, pc.y + s * 0.5f)
                    ),
                    Color(0xFFFFFFFF),
                    Color(0xFF94A3B8),
                    Color(0xFFFFFFFF)
                )
                // NORMAL CLASSIC BLACK PIECE
                PieceMaterial.CLASSIC_BLACK -> Tuple4(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF3F3F46), Color(0xFF27272A), Color(0xFF18181B), Color(0xFF09090B)),
                        start = Offset(pc.x - s * 0.4f, pc.y - s * 0.5f),
                        end = Offset(pc.x + s * 0.4f, pc.y + s * 0.5f)
                    ),
                    Color(0xFFA1A1AA),
                    Color(0xFF52525B),
                    Color(0xFFE4E4E7)
                )
                PieceMaterial.IVORY_GOLD -> Tuple4(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFFBF6EC), Color(0xFFE2D2B8), Color(0xFF9E8B70)),
                        start = Offset(pc.x - s * 0.4f, pc.y - s * 0.5f),
                        end = Offset(pc.x + s * 0.4f, pc.y + s * 0.5f)
                    ),
                    Color(0xFFFFFFFF),
                    SwarnaGold,
                    Color(0xFFFFF9E6)
                )
                PieceMaterial.OBSIDIAN_PEACOCK -> Tuple4(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF030712)),
                        start = Offset(pc.x - s * 0.4f, pc.y - s * 0.5f),
                        end = Offset(pc.x + s * 0.4f, pc.y + s * 0.5f)
                    ),
                    MayuraAqua,
                    MayuraRoyal,
                    Color(0xFF38BDF8)
                )
                PieceMaterial.KESARI_RUBY -> Tuple4(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFFF9933), Color(0xFFFF5722), Color(0xFFE11D48), Color(0xFF881337)),
                        start = Offset(pc.x - s * 0.4f, pc.y - s * 0.5f),
                        end = Offset(pc.x + s * 0.4f, pc.y + s * 0.5f)
                    ),
                    Color(0xFFFFD54F),
                    SwarnaBright,
                    Color(0xFFFFB74D)
                )
            }

            // 2. Draw 3D Pedestal Base
            val baseWidth = s * 0.68f
            val baseHeight = s * 0.22f
            val baseY = pc.y + s * 0.26f

            // Bottom base tier
            drawOval(
                brush = baseGradient,
                topLeft = Offset(pc.x - baseWidth / 2f, baseY),
                size = Size(baseWidth, baseHeight)
            )
            // Base trim ring
            drawOval(
                color = trimColor,
                topLeft = Offset(pc.x - baseWidth * 0.46f, baseY + baseHeight * 0.15f),
                size = Size(baseWidth * 0.92f, baseHeight * 0.7f),
                style = Stroke(width = s * 0.035f)
            )
            // Pedestal upper step
            val stepWidth = baseWidth * 0.72f
            val stepHeight = baseHeight * 0.65f
            drawOval(
                brush = baseGradient,
                topLeft = Offset(pc.x - stepWidth / 2f, baseY - stepHeight * 0.4f),
                size = Size(stepWidth, stepHeight)
            )

            // Outer outline for crisp definition (especially on black & white pieces)
            if (material == PieceMaterial.CLASSIC_WHITE) {
                drawOval(
                    color = Color(0xFFCBD5E1),
                    topLeft = Offset(pc.x - baseWidth / 2f, baseY),
                    size = Size(baseWidth, baseHeight),
                    style = Stroke(width = 1.2f)
                )
            }

            // 3. Draw Piece Specific 3D Body & Head
            when (pieceType) {
                ClassicPieceType.PAWN -> drawPawn3D(pc, s, baseGradient, highlightColor, trimColor, rimLight)
                ClassicPieceType.KNIGHT -> drawKnight3D(pc, s, baseGradient, highlightColor, trimColor, rimLight)
                ClassicPieceType.BISHOP -> drawBishop3D(pc, s, baseGradient, highlightColor, trimColor, rimLight)
                ClassicPieceType.ROOK -> drawRook3D(pc, s, baseGradient, highlightColor, trimColor, rimLight)
                ClassicPieceType.QUEEN -> drawQueen3D(pc, s, baseGradient, highlightColor, trimColor, rimLight)
                ClassicPieceType.KING -> drawKing3D(pc, s, baseGradient, highlightColor, trimColor, rimLight)
            }
        }
    }

    private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    // ── PAWN ───────────────────────────────────────────────────────
    private fun DrawScope.drawPawn3D(
        pc: Offset, s: Float,
        bodyGrad: Brush, highlight: Color, trim: Color, rim: Color
    ) {
        val bodyPath = Path().apply {
            moveTo(pc.x - s * 0.18f, pc.y + s * 0.24f)
            cubicTo(pc.x - s * 0.14f, pc.y + s * 0.05f, pc.x - s * 0.12f, pc.y - s * 0.05f, pc.x - s * 0.10f, pc.y - s * 0.12f)
            lineTo(pc.x + s * 0.10f, pc.y - s * 0.12f)
            cubicTo(pc.x + s * 0.12f, pc.y - s * 0.05f, pc.x + s * 0.14f, pc.y + s * 0.05f, pc.x + s * 0.18f, pc.y + s * 0.24f)
            close()
        }
        drawPath(bodyPath, bodyGrad)

        // Waist collar ring
        drawOval(brush = bodyGrad, topLeft = Offset(pc.x - s * 0.14f, pc.y - s * 0.16f), size = Size(s * 0.28f, s * 0.08f))
        drawOval(color = trim, topLeft = Offset(pc.x - s * 0.13f, pc.y - s * 0.15f), size = Size(s * 0.26f, s * 0.06f), style = Stroke(width = s * 0.02f))

        // 3D Sphere Head
        val headRadius = s * 0.18f
        val headCenter = Offset(pc.x, pc.y - s * 0.28f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(highlight, rim.copy(alpha = 0.9f), Color(0xFF1E293B)),
                center = Offset(headCenter.x - headRadius * 0.35f, headCenter.y - headRadius * 0.35f),
                radius = headRadius * 1.1f
            ),
            radius = headRadius,
            center = headCenter
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = headRadius * 0.24f,
            center = Offset(headCenter.x - headRadius * 0.32f, headCenter.y - headRadius * 0.32f)
        )
    }

    // ── KNIGHT (Standard Chess Steed) ──────────────────────────────
    private fun DrawScope.drawKnight3D(
        pc: Offset, s: Float,
        bodyGrad: Brush, highlight: Color, trim: Color, rim: Color
    ) {
        val horsePath = Path().apply {
            moveTo(pc.x - s * 0.18f, pc.y + s * 0.24f)
            cubicTo(pc.x - s * 0.24f, pc.y + s * 0.05f, pc.x - s * 0.26f, pc.y - s * 0.18f, pc.x - s * 0.12f, pc.y - s * 0.36f)
            lineTo(pc.x - s * 0.08f, pc.y - s * 0.44f)
            lineTo(pc.x - s * 0.02f, pc.y - s * 0.36f)
            cubicTo(pc.x + s * 0.08f, pc.y - s * 0.32f, pc.x + s * 0.24f, pc.y - s * 0.22f, pc.x + s * 0.26f, pc.y - s * 0.12f)
            lineTo(pc.x + s * 0.16f, pc.y - s * 0.06f)
            cubicTo(pc.x + s * 0.12f, pc.y + s * 0.04f, pc.x + s * 0.18f, pc.y + s * 0.14f, pc.x + s * 0.18f, pc.y + s * 0.24f)
            close()
        }
        drawPath(horsePath, bodyGrad)

        // Mane crest ridges
        for (i in 0..3) {
            val my = pc.y - s * 0.28f + (i * s * 0.09f)
            val mx = pc.x - s * 0.20f + (i * s * 0.02f)
            drawLine(color = trim, start = Offset(mx, my), end = Offset(mx + s * 0.08f, my + s * 0.02f), strokeWidth = s * 0.025f, cap = StrokeCap.Round)
        }

        // Steed Eye
        drawCircle(color = trim, radius = s * 0.035f, center = Offset(pc.x + s * 0.06f, pc.y - s * 0.22f))
        drawCircle(color = Color.White, radius = s * 0.015f, center = Offset(pc.x + s * 0.05f, pc.y - s * 0.23f))

        // Muzzle line
        drawLine(color = rim.copy(alpha = 0.7f), start = Offset(pc.x + s * 0.25f, pc.y - s * 0.13f), end = Offset(pc.x + s * 0.18f, pc.y - s * 0.09f), strokeWidth = s * 0.02f, cap = StrokeCap.Round)
    }

    // ── BISHOP ─────────────────────────────────────────────────────
    private fun DrawScope.drawBishop3D(
        pc: Offset, s: Float,
        bodyGrad: Brush, highlight: Color, trim: Color, rim: Color
    ) {
        val bodyPath = Path().apply {
            moveTo(pc.x - s * 0.20f, pc.y + s * 0.24f)
            cubicTo(pc.x - s * 0.14f, pc.y + s * 0.06f, pc.x - s * 0.11f, pc.y - s * 0.06f, pc.x - s * 0.10f, pc.y - s * 0.14f)
            lineTo(pc.x + s * 0.10f, pc.y - s * 0.14f)
            cubicTo(pc.x + s * 0.11f, pc.y - s * 0.06f, pc.x + s * 0.14f, pc.y + s * 0.06f, pc.x + s * 0.20f, pc.y + s * 0.24f)
            close()
        }
        drawPath(bodyPath, bodyGrad)

        drawOval(color = trim, topLeft = Offset(pc.x - s * 0.14f, pc.y - s * 0.17f), size = Size(s * 0.28f, s * 0.07f), style = Stroke(width = s * 0.025f))

        val mitrePath = Path().apply {
            moveTo(pc.x, pc.y - s * 0.44f)
            cubicTo(pc.x - s * 0.20f, pc.y - s * 0.36f, pc.x - s * 0.20f, pc.y - s * 0.16f, pc.x, pc.y - s * 0.14f)
            cubicTo(pc.x + s * 0.20f, pc.y - s * 0.14f, pc.x + s * 0.20f, pc.y - s * 0.36f, pc.x, pc.y - s * 0.44f)
            close()
        }
        drawPath(mitrePath, bodyGrad)

        // Diagonal Mitre Slit Cut
        drawLine(
            color = Color(0xFF0F172A),
            start = Offset(pc.x - s * 0.06f, pc.y - s * 0.24f),
            end = Offset(pc.x + s * 0.08f, pc.y - s * 0.34f),
            strokeWidth = s * 0.035f,
            cap = StrokeCap.Round
        )

        // Apex orb
        drawCircle(color = trim, radius = s * 0.05f, center = Offset(pc.x, pc.y - s * 0.45f))
        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = s * 0.02f, center = Offset(pc.x - s * 0.015f, pc.y - s * 0.46f))
    }

    // ── ROOK (Castle Battlement) ───────────────────────────────────
    private fun DrawScope.drawRook3D(
        pc: Offset, s: Float,
        bodyGrad: Brush, highlight: Color, trim: Color, rim: Color
    ) {
        val towerPath = Path().apply {
            moveTo(pc.x - s * 0.18f, pc.y + s * 0.24f)
            lineTo(pc.x - s * 0.14f, pc.y - s * 0.14f)
            lineTo(pc.x + s * 0.14f, pc.y - s * 0.14f)
            lineTo(pc.x + s * 0.18f, pc.y + s * 0.24f)
            close()
        }
        drawPath(towerPath, bodyGrad)

        drawOval(color = trim, topLeft = Offset(pc.x - s * 0.15f, pc.y - s * 0.16f), size = Size(s * 0.30f, s * 0.07f), style = Stroke(width = s * 0.025f))

        // Battlement Capital Slab
        drawRect(brush = bodyGrad, topLeft = Offset(pc.x - s * 0.22f, pc.y - s * 0.28f), size = Size(s * 0.44f, s * 0.12f))

        val cw = s * 0.09f
        val ch = s * 0.10f
        drawRect(brush = bodyGrad, topLeft = Offset(pc.x - s * 0.22f, pc.y - s * 0.38f), size = Size(cw, ch))
        drawRect(brush = bodyGrad, topLeft = Offset(pc.x - cw / 2f, pc.y - s * 0.38f), size = Size(cw, ch))
        drawRect(brush = bodyGrad, topLeft = Offset(pc.x + s * 0.22f - cw, pc.y - s * 0.38f), size = Size(cw, ch))

        drawLine(color = trim, start = Offset(pc.x - s * 0.22f, pc.y - s * 0.38f), end = Offset(pc.x - s * 0.13f, pc.y - s * 0.38f), strokeWidth = s * 0.02f)
        drawLine(color = trim, start = Offset(pc.x - cw / 2f, pc.y - s * 0.38f), end = Offset(pc.x + cw / 2f, pc.y - s * 0.38f), strokeWidth = s * 0.02f)
        drawLine(color = trim, start = Offset(pc.x + s * 0.13f, pc.y - s * 0.38f), end = Offset(pc.x + s * 0.22f, pc.y - s * 0.38f), strokeWidth = s * 0.02f)
    }

    // ── QUEEN (Royal Coronet) ──────────────────────────────────────
    private fun DrawScope.drawQueen3D(
        pc: Offset, s: Float,
        bodyGrad: Brush, highlight: Color, trim: Color, rim: Color
    ) {
        val bodyPath = Path().apply {
            moveTo(pc.x - s * 0.22f, pc.y + s * 0.24f)
            cubicTo(pc.x - s * 0.15f, pc.y + s * 0.08f, pc.x - s * 0.10f, pc.y - s * 0.08f, pc.x - s * 0.12f, pc.y - s * 0.18f)
            lineTo(pc.x + s * 0.12f, pc.y - s * 0.18f)
            cubicTo(pc.x + s * 0.10f, pc.y - s * 0.08f, pc.x + s * 0.15f, pc.y + s * 0.08f, pc.x + s * 0.22f, pc.y + s * 0.24f)
            close()
        }
        drawPath(bodyPath, bodyGrad)

        drawOval(brush = bodyGrad, topLeft = Offset(pc.x - s * 0.16f, pc.y - s * 0.22f), size = Size(s * 0.32f, s * 0.08f))
        drawOval(color = trim, topLeft = Offset(pc.x - s * 0.15f, pc.y - s * 0.21f), size = Size(s * 0.30f, s * 0.06f), style = Stroke(width = s * 0.025f))

        val coronetPath = Path().apply {
            moveTo(pc.x - s * 0.16f, pc.y - s * 0.20f)
            lineTo(pc.x - s * 0.24f, pc.y - s * 0.38f)
            lineTo(pc.x - s * 0.12f, pc.y - s * 0.28f)
            lineTo(pc.x - s * 0.10f, pc.y - s * 0.42f)
            lineTo(pc.x, pc.y - s * 0.30f)
            lineTo(pc.x, pc.y - s * 0.44f)
            lineTo(pc.x, pc.y - s * 0.30f)
            lineTo(pc.x + s * 0.10f, pc.y - s * 0.42f)
            lineTo(pc.x + s * 0.12f, pc.y - s * 0.28f)
            lineTo(pc.x + s * 0.24f, pc.y - s * 0.38f)
            lineTo(pc.x + s * 0.16f, pc.y - s * 0.20f)
            close()
        }
        drawPath(coronetPath, bodyGrad)

        listOf(-0.24f to -0.38f, -0.10f to -0.42f, 0f to -0.44f, 0.10f to -0.42f, 0.24f to -0.38f).forEach { (dx, dy) ->
            drawCircle(color = trim, radius = s * 0.035f, center = Offset(pc.x + s * dx, pc.y + s * dy))
            drawCircle(color = Color.White.copy(alpha = 0.8f), radius = s * 0.015f, center = Offset(pc.x + s * dx - s * 0.01f, pc.y + s * dy - s * 0.01f))
        }
    }

    // ── KING (The Sovereign Monarch) ───────────────────────────────
    private fun DrawScope.drawKing3D(
        pc: Offset, s: Float,
        bodyGrad: Brush, highlight: Color, trim: Color, rim: Color
    ) {
        val bodyPath = Path().apply {
            moveTo(pc.x - s * 0.24f, pc.y + s * 0.24f)
            cubicTo(pc.x - s * 0.16f, pc.y + s * 0.08f, pc.x - s * 0.12f, pc.y - s * 0.08f, pc.x - s * 0.14f, pc.y - s * 0.20f)
            lineTo(pc.x + s * 0.14f, pc.y - s * 0.20f)
            cubicTo(pc.x + s * 0.12f, pc.y - s * 0.08f, pc.x + s * 0.16f, pc.y + s * 0.08f, pc.x + s * 0.24f, pc.y + s * 0.24f)
            close()
        }
        drawPath(bodyPath, bodyGrad)

        drawOval(brush = bodyGrad, topLeft = Offset(pc.x - s * 0.18f, pc.y - s * 0.24f), size = Size(s * 0.36f, s * 0.09f))
        drawOval(color = trim, topLeft = Offset(pc.x - s * 0.16f, pc.y - s * 0.23f), size = Size(s * 0.32f, s * 0.07f), style = Stroke(width = s * 0.03f))

        val capPath = Path().apply {
            moveTo(pc.x - s * 0.18f, pc.y - s * 0.22f)
            cubicTo(pc.x - s * 0.22f, pc.y - s * 0.36f, pc.x + s * 0.22f, pc.y - s * 0.36f, pc.x + s * 0.18f, pc.y - s * 0.22f)
            close()
        }
        drawPath(capPath, bodyGrad)

        val crossY = pc.y - s * 0.44f
        drawLine(color = trim, start = Offset(pc.x, crossY + s * 0.10f), end = Offset(pc.x, crossY - s * 0.06f), strokeWidth = s * 0.045f, cap = StrokeCap.Square)
        drawLine(color = trim, start = Offset(pc.x - s * 0.07f, crossY), end = Offset(pc.x + s * 0.07f, crossY), strokeWidth = s * 0.045f, cap = StrokeCap.Square)

        drawCircle(color = SindoorRuby, radius = s * 0.025f, center = Offset(pc.x, crossY))
    }
}
