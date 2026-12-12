package com.hexachess.threeplayer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hexachess.threeplayer.classic.*
import com.hexachess.threeplayer.ui.components.*
import com.hexachess.threeplayer.ui.theme.*

/**
 * 2-Player Classical 8x8 Grandmaster Duel Screen.
 * Enhanced with:
 * - Safe area insets (statusBarsPadding / navigationBarsPadding) preventing system bar overlap.
 * - Dynamic User-Resizable Chessboard with HUD scale controls (0.7x - 1.35x).
 * - Hardware-accelerated 60-120fps spring animations.
 * - Interactive DGT-style Chess Clocks with custom increments.
 * - Promotion modal picker, FEN/PGN import/export dialog.
 */
@Composable
fun ClassicGameScreen(
    state: ClassicGameState,
    isVsAi: Boolean,
    clockState: ChessClockState,
    boardTheme: BoardTheme,
    isBoardFlipped: Boolean,
    isMuted: Boolean,
    suggestedMove: ClassicMove?,
    onSquareTapped: (Square) -> Unit,
    onResolvePromotion: (ClassicPieceType) -> Unit,
    onCancelPromotion: () -> Unit,
    onToggleBoardFlip: () -> Unit,
    onSelectBoardTheme: (BoardTheme) -> Unit,
    onToggleMute: () -> Unit,
    onRequestHint: () -> Unit,
    onImportFen: (String) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onResign: () -> Unit,
    onBackToMenu: () -> Unit,
    isDarkTheme: Boolean = true,
    modifier: Modifier = Modifier
) {
    var is3DMode by remember { mutableStateOf(false) }
    var userBoardScale by remember { mutableFloatStateOf(1.0f) }
    var showFenPgnDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val bgBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            listOf(Color(0xFF060910), Color(0xFF0C1422), Color(0xFF060910))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9), Color(0xFFE2E8F0))
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Top Bar: Opponent Player Card ───────────────────────────
            val topColor = if (isBoardFlipped) ClassicColor.WHITE else ClassicColor.BLACK
            val bottomColor = if (isBoardFlipped) ClassicColor.BLACK else ClassicColor.WHITE

            ClassicPlayerHeaderCard(
                color = topColor,
                isCurrentTurn = state.currentTurn == topColor,
                isInCheck = state.isInCheck && state.currentTurn == topColor,
                capturedPieces = if (topColor == ClassicColor.WHITE) state.capturedByWhite else state.capturedByBlack,
                timeText = clockState.formatTime(topColor),
                isLowTime = (if (topColor == ClassicColor.WHITE) clockState.whiteTimeMs else clockState.blackTimeMs) < 20000L && !clockState.isUnlimited,
                isAi = isVsAi && topColor == ClassicColor.BLACK
            )

            // ── Turn Status Banner & Resizable Board HUD Controls ──────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ClassicStatusBanner(
                        status = state.status,
                        currentTurn = state.currentTurn,
                        isInCheck = state.isInCheck,
                        suggestedMove = suggestedMove
                    )
                }

                // Quick-toggle Board Scale HUD pill (Zoom In / Zoom Out / Reset)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF101928))
                        .border(1.dp, SwarnaGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "-",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SwarnaChampagne,
                        modifier = Modifier
                            .clickable { userBoardScale = (userBoardScale - 0.10f).coerceIn(0.70f, 1.35f) }
                            .padding(horizontal = 4.dp)
                    )
                    Text(
                        text = "${(userBoardScale * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SwarnaGold,
                        modifier = Modifier.clickable { userBoardScale = 1.0f }
                    )
                    Text(
                        text = "+",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SwarnaChampagne,
                        modifier = Modifier
                            .clickable { userBoardScale = (userBoardScale + 0.10f).coerceIn(0.70f, 1.35f) }
                            .padding(horizontal = 4.dp)
                    )
                }
            }

            // ── 8x8 Board Area + Evaluation Bar (Scales Edge-to-Edge) ───
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Live Evaluation Bar
                    EvaluationBar(
                        score = state.evaluationScore,
                        isFlipped = isBoardFlipped,
                        modifier = Modifier
                            .fillMaxHeight(0.92f)
                            .padding(end = 6.dp)
                    )

                    // 8x8 Resizable Board
                    ClassicBoardCanvas(
                        state = state,
                        onSquareTapped = onSquareTapped,
                        theme = boardTheme,
                        isFlipped = isBoardFlipped,
                        is3DMode = is3DMode,
                        userBoardScale = userBoardScale,
                        onScaleChanged = { userBoardScale = it },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            // ── Bottom Section: Active Player Card, Move History & Action Controls ──
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Active Player Card
                ClassicPlayerHeaderCard(
                    color = bottomColor,
                    isCurrentTurn = state.currentTurn == bottomColor,
                    isInCheck = state.isInCheck && state.currentTurn == bottomColor,
                    capturedPieces = if (bottomColor == ClassicColor.WHITE) state.capturedByWhite else state.capturedByBlack,
                    timeText = clockState.formatTime(bottomColor),
                    isLowTime = (if (bottomColor == ClassicColor.WHITE) clockState.whiteTimeMs else clockState.blackTimeMs) < 20000L && !clockState.isUnlimited,
                    isAi = isVsAi && bottomColor == ClassicColor.BLACK
                )

                // Move History Strip with FEN & Hint buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ClassicMoveHistoryStrip(
                            moveHistory = state.moveHistory,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // FEN/PGN Tool Button
                    IconButton(
                        onClick = { showFenPgnDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF162030))
                            .border(1.dp, SwarnaGold.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    ) {
                        Text("📋", fontSize = 14.sp)
                    }

                    // Hint Button
                    IconButton(
                        onClick = onRequestHint,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF162030))
                            .border(1.dp, SwarnaGold.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    ) {
                        Text("💡", fontSize = 14.sp)
                    }
                }

                // Action Control Toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF101826))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToMenu, modifier = Modifier.size(36.dp)) {
                        Text("🏠", fontSize = 16.sp)
                    }
                    IconButton(onClick = onToggleBoardFlip, modifier = Modifier.size(36.dp)) {
                        Text("🔄", fontSize = 16.sp)
                    }
                    IconButton(onClick = { is3DMode = !is3DMode }, modifier = Modifier.size(36.dp)) {
                        Text(if (is3DMode) "🧊" else "♟️", fontSize = 16.sp)
                    }
                    IconButton(onClick = { showThemeDialog = true }, modifier = Modifier.size(36.dp)) {
                        Text("🎨", fontSize = 16.sp)
                    }
                    IconButton(onClick = onToggleMute, modifier = Modifier.size(36.dp)) {
                        Text(if (isMuted) "🔇" else "🔊", fontSize = 16.sp)
                    }
                    IconButton(onClick = onUndo, modifier = Modifier.size(36.dp)) {
                        Text("↩️", fontSize = 16.sp)
                    }
                    IconButton(onClick = onReset, modifier = Modifier.size(36.dp)) {
                        Text("🧹", fontSize = 16.sp)
                    }
                    IconButton(onClick = onResign, modifier = Modifier.size(36.dp)) {
                        Text("🏳️", fontSize = 16.sp)
                    }
                }
            }
        }

        // Checkmate Victory Celebration Confetti
        if (state.status == ClassicGameStatus.WHITE_WINS || state.status == ClassicGameStatus.BLACK_WINS) {
            ConfettiCelebration(modifier = Modifier.fillMaxSize())
        }

        // Promotion Choice Dialog
        if (state.pendingPromotion != null) {
            PromotionModalDialog(
                color = state.currentTurn,
                onPieceSelected = onResolvePromotion,
                onDismiss = onCancelPromotion
            )
        }

        // FEN/PGN Dialog
        if (showFenPgnDialog) {
            FenPgnDialog(
                fen = state.toFen(),
                pgn = state.toPgn(),
                onImportFen = onImportFen,
                onDismiss = { showFenPgnDialog = false }
            )
        }

        // Theme Switcher Dialog
        if (showThemeDialog) {
            ClassicThemeDialog(
                selectedTheme = boardTheme,
                onSelectTheme = {
                    onSelectBoardTheme(it)
                    showThemeDialog = false
                },
                onDismiss = { showThemeDialog = false }
            )
        }
    }
}

@Composable
private fun ClassicPlayerHeaderCard(
    color: ClassicColor,
    isCurrentTurn: Boolean,
    isInCheck: Boolean,
    capturedPieces: List<ClassicPiece>,
    timeText: String,
    isLowTime: Boolean,
    isAi: Boolean
) {
    val bgColor = if (isCurrentTurn) Color(0xFF182436) else Color(0xFF0F1726)
    val borderColor = when {
        isInCheck -> Color(0xFFE11D48)
        isCurrentTurn -> SwarnaGold
        else -> Color(0xFF1E293B)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (color == ClassicColor.WHITE) "♔" else "♚", fontSize = 18.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isAi) "${color.name} (AI Bot)" else color.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (isLowTime) Color(0xFFE11D48) else SwarnaChampagne
            )
        }
    }
}

@Composable
private fun ClassicStatusBanner(
    status: ClassicGameStatus,
    currentTurn: ClassicColor,
    isInCheck: Boolean,
    suggestedMove: ClassicMove?
) {
    val text = when {
        status != ClassicGameStatus.IN_PROGRESS -> status.description
        isInCheck -> "CHECK! ${currentTurn.name} King is under threat!"
        suggestedMove != null -> "Suggested: ${suggestedMove.notation}"
        else -> "${currentTurn.name}'s Turn"
    }

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = if (isInCheck) Color(0xFFF43F5E) else SwarnaChampagne,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun ClassicMoveHistoryStrip(
    moveHistory: List<ClassicMove>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0F1726))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        if (moveHistory.isEmpty()) {
            Text("Game Started", fontSize = 12.sp, color = Color.Gray)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(moveHistory) { move ->
                    Text(move.notation, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SwarnaChampagne)
                }
            }
        }
    }
}

@Composable
private fun ClassicThemeDialog(
    selectedTheme: BoardTheme,
    onSelectTheme: (BoardTheme) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Board Theme", style = MaterialTheme.typography.titleMedium, color = SwarnaGold, fontWeight = FontWeight.Bold)
                BoardTheme.values().forEach { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (t == selectedTheme) Color(0xFF1E293B) else Color.Transparent)
                            .clickable { onSelectTheme(t) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t.name.replace("_", " "), color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
