package com.hexachess.threeplayer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hexachess.threeplayer.classic.ClassicColor
import com.hexachess.threeplayer.classic.ClassicPieceType
import com.hexachess.threeplayer.ui.render3d.Chess3DPieceRenderer
import com.hexachess.threeplayer.ui.theme.SwarnaBright
import com.hexachess.threeplayer.ui.theme.SwarnaGold

/**
 * Modern glassmorphic Pawn Promotion Selection Modal.
 */
@Composable
fun PromotionModalDialog(
    color: ClassicColor,
    onPieceSelected: (ClassicPieceType) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(SwarnaBright, SwarnaGold)),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PROMOTE PAWN",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SwarnaGold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Choose a piece to reinforce your army",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val promotionOptions = listOf(
                        ClassicPieceType.QUEEN to "Queen",
                        ClassicPieceType.ROOK to "Rook",
                        ClassicPieceType.BISHOP to "Bishop",
                        ClassicPieceType.KNIGHT to "Knight"
                    )

                    promotionOptions.forEach { (type, name) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPieceSelected(type) }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.radialGradient(
                                            listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                                        )
                                    )
                                    .border(1.2.dp, SwarnaGold.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    Chess3DPieceRenderer.drawClassicPiece3D(
                                        drawScope = this,
                                        pieceType = type,
                                        color = color,
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        size = size.width * 0.75f,
                                        elevation = 0.1f
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

