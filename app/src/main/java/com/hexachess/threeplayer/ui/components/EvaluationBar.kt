package com.hexachess.threeplayer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Modern Grandmaster Evaluation Bar (similar to Chess.com / Lichess).
 * Displays real-time tactical evaluation from -10 to +10 pawn units.
 */
@Composable
fun EvaluationBar(
    score: Float, // + = White advantage, - = Black advantage
    isFlipped: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Map score (-10..+10) to white percentage (0.05..0.95)
    // Sigmoid-like mapping so extreme scores don't overflow
    val normalized = (score / 10f).coerceIn(-1f, 1f)
    val rawWhitePct = 0.5f + (normalized * 0.45f)
    val displayWhitePct = if (isFlipped) 1f - rawWhitePct else rawWhitePct

    val animatedPct by animateFloatAsState(
        targetValue = displayWhitePct,
        animationSpec = spring(stiffness = 200f),
        label = "evalBarAnim"
    )

    val labelText = if (abs(score) < 0.1f) "0.0" else if (score > 0) "+${String.format("%.1f", score)}" else String.format("%.1f", score)

    Box(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
            .background(Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top segment (Black advantage when not flipped, White when flipped)
            val topColor = if (isFlipped) Color(0xFFFFFFFF) else Color(0xFF1E293B)
            val bottomColor = if (isFlipped) Color(0xFF1E293B) else Color(0xFFFFFFFF)

            val topWeight = (1f - animatedPct).coerceIn(0.05f, 0.95f)
            val bottomWeight = animatedPct.coerceIn(0.05f, 0.95f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(topWeight)
                    .background(topColor),
                contentAlignment = Alignment.TopCenter
            ) {
                if (animatedPct < 0.35f) {
                    Text(
                        text = labelText,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFlipped) Color.Black else Color.White,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(bottomWeight)
                    .background(bottomColor),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (animatedPct >= 0.35f) {
                    Text(
                        text = labelText,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFlipped) Color.White else Color.Black,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}

