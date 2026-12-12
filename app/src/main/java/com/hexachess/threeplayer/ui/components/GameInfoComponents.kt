package com.hexachess.threeplayer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.hexachess.threeplayer.game.*
import com.hexachess.threeplayer.ui.theme.*

/**
 * Luxury Grandmaster Player Status Card with Indian Chaturanga Royal Accents.
 */
@Composable
fun PlayerStatusCard(
    playerColor: PlayerColor,
    isCurrentTurn: Boolean,
    isInCheck: Boolean,
    isEliminated: Boolean,
    capturedPieces: List<Piece>,
    materialValue: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "playerTurnPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val (playerDisplayColor, playerTitle, emblem) = when (playerColor) {
        PlayerColor.WHITE -> Triple(IvoryWhite, "White (Ivory)", "♔")
        PlayerColor.BLACK -> Triple(MayuraAqua, "Black (Peacock)", "♚")
        PlayerColor.RED -> Triple(KesariGold, "Red (Kesari)", "👑")
    }

    val backgroundColor by animateColorAsState(
        targetValue = when {
            isEliminated -> Color(0xFF0F141F).copy(alpha = 0.5f)
            isCurrentTurn -> Color(0xFF162235)
            else -> Color(0xFF0E1522)
        },
        animationSpec = tween(300),
        label = "cardBgAnim"
    )

    val borderColor = when {
        isInCheck -> SindoorGlow.copy(alpha = pulseAlpha)
        isCurrentTurn -> playerDisplayColor.copy(alpha = pulseAlpha)
        else -> ObsidianBorder
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isCurrentTurn || isInCheck) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player Royal Emblem Badge
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        brush = if (isEliminated) {
                            Brush.radialGradient(listOf(Color.DarkGray, Color.Black))
                        } else {
                            Brush.radialGradient(
                                listOf(
                                    playerDisplayColor.copy(alpha = 0.85f),
                                    playerDisplayColor.copy(alpha = 0.25f)
                                )
                            )
                        }
                    )
                    .border(1.dp, playerDisplayColor.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEliminated) "✕" else emblem,
                    fontSize = 17.sp,
                    color = if (playerColor == PlayerColor.WHITE) Color.Black else Color.White
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Player Name and Turn State
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = playerTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isEliminated) Color.Gray else playerDisplayColor,
                        fontWeight = if (isCurrentTurn) FontWeight.Bold else FontWeight.Medium
                    )

                    if (isInCheck) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(SindoorRuby)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "CHECK",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    if (isEliminated) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF334155))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "OUT",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.LightGray
                            )
                        }
                    }
                }

                // Captured pieces row
                if (capturedPieces.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(capturedPieces) { piece ->
                            Text(
                                text = piece.type.symbol,
                                fontSize = 11.sp,
                                color = when (piece.color) {
                                    PlayerColor.WHITE -> IvoryWhite
                                    PlayerColor.BLACK -> MayuraAqua
                                    PlayerColor.RED -> KesariGold
                                }
                            )
                        }
                    }
                }
            }

            // Material Value Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1B2838))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Val: $materialValue",
                    style = MaterialTheme.typography.labelSmall,
                    color = SwarnaGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Move history panel showing all moves in notation form with Indian styling.
 */
@Composable
fun MoveHistoryPanel(
    moveHistory: List<Move>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(moveHistory.size) {
        if (moveHistory.isNotEmpty()) {
            listState.animateScrollToItem(moveHistory.lastIndex)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 95.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1420)),
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Move Log",
                    style = MaterialTheme.typography.labelSmall,
                    color = SwarnaGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${moveHistory.size} total",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            if (moveHistory.isEmpty()) {
                Text(
                    text = "Arena awaits first move",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(moveHistory.size) { index ->
                        val move = moveHistory[index]
                        val turnNum = index / 3 + 1
                        val pColor = when (index % 3) {
                            0 -> IvoryWhite
                            1 -> MayuraAqua
                            else -> KesariGold
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (index % 3 == 0) {
                                Text(
                                    text = "$turnNum.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.width(26.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.width(26.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(pColor)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = move.toNotation(),
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryWarm,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Turn indicator showing whose turn it is with radiant Indian gradient styling.
 */
@Composable
fun TurnIndicator(
    currentTurn: PlayerColor,
    turnNumber: Int,
    gameStatus: GameStatus,
    modifier: Modifier = Modifier
) {
    val (playerColor, playerName) = when (currentTurn) {
        PlayerColor.WHITE -> IvoryWhite to "White"
        PlayerColor.BLACK -> MayuraAqua to "Black"
        PlayerColor.RED -> KesariGold to "Red"
    }

    val (statusText, statusColor) = when (gameStatus) {
        GameStatus.IN_PROGRESS -> "Round $turnNumber · $playerName to Move" to playerColor
        GameStatus.WHITE_WINS -> "👑 Victory to White!" to IvoryWhite
        GameStatus.BLACK_WINS -> "🏆 Victory to Black!" to MayuraAqua
        GameStatus.RED_WINS -> "👑 Victory to Red!" to KesariGold
        GameStatus.STALEMATE -> "Stalemate · Peace Declared" to SwarnaGold
        GameStatus.DRAW -> "Match Drawn" to SwarnaGold
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        statusColor.copy(alpha = 0.20f),
                        Color.Transparent
                    )
                )
            )
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            color = statusColor,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            letterSpacing = 0.5.sp
        )
    }
}

/**
 * Game control buttons (3D Perspective Toggle, Undo, Reset, Resign).
 */
@Composable
fun GameControls(
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onResign: () -> Unit,
    onBack: () -> Unit,
    canUndo: Boolean,
    isGameOver: Boolean,
    is3D: Boolean = true,
    onToggle3D: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Back
        FilledTonalButton(
            onClick = onBack,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF162030)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.height(34.dp)
        ) {
            Text("← Menu", fontSize = 11.sp, color = IvoryWhite)
        }

        // 3D Perspective Toggle
        FilledTonalButton(
            onClick = onToggle3D,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (is3D) SwarnaGold.copy(alpha = 0.25f) else Color(0xFF162030)
            ),
            border = if (is3D) androidx.compose.foundation.BorderStroke(1.dp, SwarnaGold) else null,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.height(34.dp)
        ) {
            Text(if (is3D) "3D On" else "2D Flat", fontSize = 11.sp, color = if (is3D) SwarnaGold else IvoryMuted)
        }

        // Undo
        FilledTonalButton(
            onClick = onUndo,
            enabled = canUndo && !isGameOver,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF162030)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.height(34.dp)
        ) {
            Text("↩ Undo", fontSize = 11.sp, color = if (canUndo && !isGameOver) IvoryWhite else Color.Gray)
        }

        // New Game
        FilledTonalButton(
            onClick = onReset,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF162030)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.height(34.dp)
        ) {
            Text("⟳ New", fontSize = 11.sp, color = SwarnaChampagne)
        }

        // Resign
        if (!isGameOver) {
            FilledTonalButton(
                onClick = onResign,
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF33161C)),
                border = androidx.compose.foundation.BorderStroke(1.dp, SindoorRuby.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text("🏳", fontSize = 12.sp, color = SindoorGlow)
            }
        }
    }
}
