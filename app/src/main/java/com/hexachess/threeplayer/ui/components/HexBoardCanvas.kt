package com.hexachess.threeplayer.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.hexachess.threeplayer.audio.ChessAudioEngine
import com.hexachess.threeplayer.game.*
import com.hexachess.threeplayer.ui.render3d.Chess3DPieceRenderer
import com.hexachess.threeplayer.ui.theme.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 3-Player Hexagonal Chaturanga Board Canvas with:
 * - 120Hz hardware-accelerated 3D Perspective Tilt option.
 * - Stable pointer input handlers & haptic sound hooks.
 * - Deep Indian Obsidian, Slate, and Midnight tiles.
 * - 3D sculpted piece figurines with realistic ground drop shadows.
 * - Animated selection elevation & pulse.
 * - Ashoka emerald legal moves & Sindoor ruby capture rings.
 */
@Composable
fun HexBoardCanvas(
    gameState: GameState,
    onCellTapped: (HexCoord) -> Unit,
    is3DMode: Boolean = true,
    userBoardScale: Float = 1.0f,
    onScaleChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val currentOnCellTapped by rememberUpdatedState(onCellTapped)

    // Hardware-accelerated board scale spring animation
    val animatedScale by animateFloatAsState(
        targetValue = userBoardScale.coerceIn(0.70f, 1.35f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hexBoardScaleAnim"
    )

    // Pulse animation for selection and check
    val infiniteTransition = rememberInfiniteTransition(label = "hexPulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hexPulseGlow"
    )

    // Smooth 3D tilt animation
    val tiltAngle by animateFloatAsState(
        targetValue = if (is3DMode) 20f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "hexTilt"
    )

    // Sound & haptic triggers on moves
    LaunchedEffect(gameState.lastMove) {
        val last = gameState.lastMove
        if (last != null) {
            if (last.capturedPiece != null) {
                ChessAudioEngine.playCapture()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                ChessAudioEngine.playMove()
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    LaunchedEffect(gameState.playersInCheck) {
        if (gameState.playersInCheck.isNotEmpty()) {
            ChessAudioEngine.playCheck()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(4.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                rotationX = tiltAngle
                cameraDistance = 16f * density
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        val newScale = (userBoardScale * zoom).coerceIn(0.70f, 1.35f)
                        onScaleChanged(newScale)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val canvasWidth = size.width.toFloat()
                        val canvasHeight = size.height.toFloat()
                        val hexSize = calculateHexSize(canvasWidth, canvasHeight)
                        val center = Offset(canvasWidth / 2f, canvasHeight / 2f)

                        val tappedCoord = pixelToHex(offset, center, hexSize)
                        if (tappedCoord != null && HexBoard.ALL_COORDS.contains(tappedCoord)) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnCellTapped(tappedCoord)
                        }
                    }
                }
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val hexSize = calculateHexSize(canvasWidth, canvasHeight)
            val center = Offset(canvasWidth / 2f, canvasHeight / 2f)

            val board = gameState.board
            val selectedCell = gameState.selectedCell
            val validMoveTargets = gameState.validMoves.map { it.to }.toSet()
            val captureMoveTargets = gameState.validMoves.filter { it.capturedPiece != null }.map { it.to }.toSet()
            val lastMoveFrom = gameState.lastMove?.from
            val lastMoveTo = gameState.lastMove?.to
            val checkedKings = gameState.playersInCheck.mapNotNull { board.kingPosition(it) }.toSet()

            // 1. Ambient Board Radial Glow (Temple Gold & Mayura Blue)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MayuraRoyal.copy(alpha = 0.16f),
                        SwarnaGold.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = hexSize * 6.2f
                ),
                radius = hexSize * 6.2f,
                center = center
            )

            // 2. Draw all 91 Hex Cells
            for (coord in HexBoard.ALL_COORDS) {
                val pixelPos = hexToPixel(coord, center, hexSize)

                val isChecked = coord in checkedKings
                val isSelected = coord == selectedCell
                val isCapture = coord in captureMoveTargets
                val isValid = coord in validMoveTargets
                val isLastMove = coord == lastMoveFrom || coord == lastMoveTo

                val baseTileBrush = getHexCellBrush(coord, pixelPos, hexSize)

                drawHexagon(pixelPos, hexSize * 0.98f, baseTileBrush)

                val borderColor = when {
                    isSelected -> SwarnaBright.copy(alpha = pulseGlow)
                    isChecked -> SindoorGlow.copy(alpha = pulseGlow)
                    isValid -> AshokaEmerald.copy(alpha = 0.8f)
                    isLastMove -> KesariGold.copy(alpha = 0.6f)
                    else -> ObsidianBorder.copy(alpha = 0.65f)
                }
                val borderWidth = if (isSelected || isChecked) 2.5f else 1.2f
                drawHexagonOutline(pixelPos, hexSize * 0.98f, borderColor, borderWidth)

                if (isSelected) {
                    drawHexagon(
                        pixelPos,
                        hexSize * 0.95f,
                        Brush.radialGradient(
                            colors = listOf(SwarnaBright.copy(alpha = 0.45f * pulseGlow), SwarnaGold.copy(alpha = 0.15f)),
                            center = pixelPos,
                            radius = hexSize
                        )
                    )
                }
                if (isChecked) {
                    drawHexagon(
                        pixelPos,
                        hexSize * 0.95f,
                        Brush.radialGradient(
                            colors = listOf(SindoorGlow.copy(alpha = 0.55f * pulseGlow), Color.Transparent),
                            center = pixelPos,
                            radius = hexSize
                        )
                    )
                }

                if (isValid && !isCapture) {
                    drawCircle(
                        color = AshokaEmerald.copy(alpha = 0.9f),
                        radius = hexSize * 0.18f,
                        center = pixelPos
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.5f),
                        radius = hexSize * 0.07f,
                        center = pixelPos
                    )
                }

                if (isCapture) {
                    drawCircle(
                        color = SindoorRuby.copy(alpha = 0.9f),
                        radius = hexSize * 0.38f,
                        center = pixelPos,
                        style = Stroke(width = hexSize * 0.09f)
                    )
                }

                val piece = board.pieceAt(coord)
                if (piece != null) {
                    val elevation = if (isSelected) 0.85f else 0f
                    Chess3DPieceRenderer.drawHexPiece3D(
                        drawScope = this,
                        pieceType = piece.type,
                        playerColor = piece.color,
                        center = pixelPos,
                        size = hexSize * 1.05f,
                        elevation = elevation,
                        isCheck = isChecked
                    )
                }
            }
        }
    }
}

// ── Hex Geometry Calculations ───────────────────────────────────

private fun calculateHexSize(canvasWidth: Float, canvasHeight: Float): Float {
    val boardDiameter = HexBoard.RADIUS * 2 + 1
    val hexWidth = canvasWidth / (boardDiameter * 1.82f)
    val hexHeight = canvasHeight / (boardDiameter * 1.62f)
    return min(hexWidth, hexHeight)
}

private fun hexToPixel(coord: HexCoord, center: Offset, hexSize: Float): Offset {
    val x = hexSize * (sqrt(3f) * coord.q + sqrt(3f) / 2f * coord.r)
    val y = hexSize * (3f / 2f * coord.r)
    return Offset(center.x + x, center.y + y)
}

private fun pixelToHex(pixel: Offset, center: Offset, hexSize: Float): HexCoord? {
    val relX = pixel.x - center.x
    val relY = pixel.y - center.y

    val q = (sqrt(3f) / 3f * relX - 1f / 3f * relY) / hexSize
    val r = (2f / 3f * relY) / hexSize

    return cubeRound(q, r)
}

private fun cubeRound(q: Float, r: Float): HexCoord? {
    val s = -q - r

    var rq = Math.round(q)
    var rr = Math.round(r)
    var rs = Math.round(s)

    val dq = abs(rq - q)
    val dr = abs(rr - r)
    val ds = abs(rs - s)

    if (dq > dr && dq > ds) {
        rq = -rr - rs
    } else if (dr > ds) {
        rr = -rq - rs
    } else {
        rs = -rq - rr
    }

    return try {
        HexCoord(rq, rr, rs)
    } catch (_: IllegalArgumentException) {
        null
    }
}

private fun getHexCorners(center: Offset, size: Float): List<Offset> {
    return (0..5).map { i ->
        val angleDeg = 60f * i - 30f
        val angleRad = Math.toRadians(angleDeg.toDouble())
        Offset(
            center.x + size * cos(angleRad).toFloat(),
            center.y + size * sin(angleRad).toFloat()
        )
    }
}

private fun DrawScope.drawHexagon(center: Offset, size: Float, brush: Brush) {
    val corners = getHexCorners(center, size)
    val path = Path().apply {
        moveTo(corners[0].x, corners[0].y)
        for (i in 1..5) lineTo(corners[i].x, corners[i].y)
        close()
    }
    drawPath(path, brush, style = Fill)
}

private fun DrawScope.drawHexagonOutline(center: Offset, size: Float, color: Color, strokeWidth: Float = 1.2f) {
    val corners = getHexCorners(center, size)
    val path = Path().apply {
        moveTo(corners[0].x, corners[0].y)
        for (i in 1..5) lineTo(corners[i].x, corners[i].y)
        close()
    }
    drawPath(path, color, style = Stroke(width = strokeWidth))
}

private fun getHexCellBrush(coord: HexCoord, center: Offset, size: Float): Brush {
    val colorIndex = ((coord.q - coord.r) % 3 + 3) % 3
    val colors = when (colorIndex) {
        0 -> listOf(Color(0xFF222F43), Color(0xFF162131))
        1 -> listOf(Color(0xFF172233), Color(0xFF0F1722))
        else -> listOf(Color(0xFF0F1724), Color(0xFF080C14))
    }
    return Brush.radialGradient(
        colors = colors,
        center = Offset(center.x - size * 0.2f, center.y - size * 0.2f),
        radius = size * 1.2f
    )
}
