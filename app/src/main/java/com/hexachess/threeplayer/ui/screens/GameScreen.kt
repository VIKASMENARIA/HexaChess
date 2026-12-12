package com.hexachess.threeplayer.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hexachess.threeplayer.game.*
import com.hexachess.threeplayer.ui.GameMode
import com.hexachess.threeplayer.ui.components.*
import com.hexachess.threeplayer.ui.theme.*

/**
 * 3-Player Hexagonal Chaturanga Screen.
 * Enhanced with safe area insets and user board resizing (0.7x - 1.35x).
 */
@Composable
fun GameScreen(
    gameState: GameState,
    gameMode: GameMode,
    onCellTapped: (HexCoord) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onResign: () -> Unit,
    onBackToMenu: () -> Unit,
    isDarkTheme: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isGameOver = gameState.gameStatus != GameStatus.IN_PROGRESS
    var is3DMode by remember { mutableStateOf(true) }
    var userBoardScale by remember { mutableFloatStateOf(1.0f) }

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
            // ── Top Bar: Opponents Status Cards (Black & Red) ───────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Black Player Card
                Box(modifier = Modifier.weight(1f)) {
                    PlayerStatusCard(
                        playerColor = PlayerColor.BLACK,
                        isCurrentTurn = gameState.currentTurn == PlayerColor.BLACK,
                        isInCheck = PlayerColor.BLACK in gameState.playersInCheck,
                        isEliminated = PlayerColor.BLACK in gameState.eliminatedPlayers,
                        capturedPieces = gameState.capturedPieces[PlayerColor.BLACK] ?: emptyList(),
                        materialValue = gameState.board.materialValue(PlayerColor.BLACK)
                    )
                }

                // Red Player Card
                Box(modifier = Modifier.weight(1f)) {
                    PlayerStatusCard(
                        playerColor = PlayerColor.RED,
                        isCurrentTurn = gameState.currentTurn == PlayerColor.RED,
                        isInCheck = PlayerColor.RED in gameState.playersInCheck,
                        isEliminated = PlayerColor.RED in gameState.eliminatedPlayers,
                        capturedPieces = gameState.capturedPieces[PlayerColor.RED] ?: emptyList(),
                        materialValue = gameState.board.materialValue(PlayerColor.RED)
                    )
                }
            }

            // ── Turn Banner & Board Resizing Scale HUD Controls ─────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    TurnIndicator(
                        currentTurn = gameState.currentTurn,
                        turnNumber = gameState.turnNumber,
                        gameStatus = gameState.gameStatus
                    )
                }

                // Quick-toggle Board Scale HUD pill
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

            // ── Hexagonal 3D Board Area ────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                HexBoardCanvas(
                    gameState = gameState,
                    onCellTapped = onCellTapped,
                    is3DMode = is3DMode,
                    userBoardScale = userBoardScale,
                    onScaleChanged = { userBoardScale = it },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // ── Bottom Section: White Player Card, History & Controls ──
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // White Player Card
                PlayerStatusCard(
                    playerColor = PlayerColor.WHITE,
                    isCurrentTurn = gameState.currentTurn == PlayerColor.WHITE,
                    isInCheck = PlayerColor.WHITE in gameState.playersInCheck,
                    isEliminated = PlayerColor.WHITE in gameState.eliminatedPlayers,
                    capturedPieces = gameState.capturedPieces[PlayerColor.WHITE] ?: emptyList(),
                    materialValue = gameState.board.materialValue(PlayerColor.WHITE)
                )

                // Compact Move History
                MoveHistoryPanel(
                    moveHistory = gameState.moveHistory,
                    modifier = Modifier.fillMaxWidth()
                )

                // Action Controls Bar with 3D Toggle
                GameControls(
                    onUndo = onUndo,
                    onReset = onReset,
                    onResign = onResign,
                    onBack = onBackToMenu,
                    canUndo = gameState.moveHistory.isNotEmpty(),
                    isGameOver = isGameOver,
                    is3D = is3DMode,
                    onToggle3D = { is3DMode = !is3DMode }
                )
            }
        }

        // ── Game Over Modal Dialog ─────────────────────────────────────
        if (isGameOver) {
            Dialog(onDismissRequest = { /* Require explicit action */ }) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF10192A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, SwarnaGold, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when (gameState.gameStatus) {
                                GameStatus.WHITE_WINS -> "👑 VICTORY TO WHITE!"
                                GameStatus.BLACK_WINS -> "🏆 MAYURA BLACK WINS!"
                                GameStatus.RED_WINS -> "👑 KESARI RED WINS!"
                                GameStatus.STALEMATE -> "🤝 NOBLE STALEMATE"
                                GameStatus.DRAW -> "🤝 MATCH DRAWN"
                                else -> "GAME CONCLUDED"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = when (gameState.gameStatus) {
                                GameStatus.WHITE_WINS -> IvoryWhite
                                GameStatus.BLACK_WINS -> MayuraAqua
                                GameStatus.RED_WINS -> KesariGold
                                else -> SwarnaGold
                            },
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = when (gameState.gameStatus) {
                                GameStatus.WHITE_WINS -> "The Ivory Monarch has conquered both opposing empires!"
                                GameStatus.BLACK_WINS -> "The Mayura Peacock King dominates the arena!"
                                GameStatus.RED_WINS -> "The Kesari Saffron Sovereign reigns victorious!"
                                GameStatus.STALEMATE -> "No legal maneuvers remain. An honorable stalemate."
                                else -> "Game ended in a mutual draw."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Match Statistics Card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF090E18))
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Rounds", fontSize = 11.sp, color = SwarnaChampagne)
                                Text("${gameState.turnNumber}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = IvoryWhite)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total Moves", fontSize = 11.sp, color = SwarnaChampagne)
                                Text("${gameState.moveHistory.size}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = IvoryWhite)
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onBackToMenu,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B283A))
                            ) {
                                Text("Menu", color = IvoryWhite)
                            }

                            Button(
                                onClick = onReset,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = KesariGold)
                            ) {
                                Text("Rematch", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
