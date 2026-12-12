package com.hexachess.threeplayer.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hexachess.threeplayer.ui.theme.*

/**
 * High-Quality Indian Royal Chess Hero Visual Artwork.
 * Illustrates an ornate Rajput/Mughal palace archway with glowing golden rays,
 * jaali lattice filigree, and royal King & Queen chess monarchs in 3D gold and ivory.
 */
@Composable
fun IndianChessHeroBanner(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bannerShimmer")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerPhase"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF162032),
                        Color(0xFF0E1624),
                        Color(0xFF060910)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(SwarnaBright.copy(alpha = 0.6f), MayuraAqua.copy(alpha = 0.3f), SwarnaGold.copy(alpha = 0.5f))
                ),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Royal Palace Archway (Mehrab Silhouette)
            drawIndianPalaceArch(w, h)

            // 2. Atmospheric Golden Hour Sunbeams
            val beamGrad = Brush.radialGradient(
                colors = listOf(
                    SwarnaBright.copy(alpha = 0.22f),
                    KesariGold.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(w / 2f, h * 0.15f),
                radius = w * 0.65f
            )
            drawCircle(brush = beamGrad, radius = w * 0.65f, center = Offset(w / 2f, h * 0.15f))

            // 3. Indian Floral Jaali Lattice Details on Flanks
            drawJaaliLattice(w, h)

            // 4. Shimmering Gold Dust across the palace terrace
            for (i in 0..12) {
                val seed = i * 43.7f
                val px = (seed * 11f) % w
                val py = (seed * 7f) % h
                val alpha = (0.2f + (i % 4) * 0.15f) * (1f - (py / h))
                drawCircle(
                    color = SwarnaBright.copy(alpha = alpha),
                    radius = 1.2f + (i % 3) * 0.8f,
                    center = Offset(px, py)
                )
            }
        }

        // Center Inscription & Grandmaster Seal
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = "👑", fontSize = 20.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "CHECKMATE : KINGS",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = SwarnaChampagne,
                    letterSpacing = 2.5.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "👑", fontSize = 20.sp)
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Royal Indian Chess Arena · 3D Grandmaster Edition",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun DrawScope.drawIndianPalaceArch(w: Float, h: Float) {
    val archPath = Path().apply {
        moveTo(w * 0.15f, h)
        lineTo(w * 0.15f, h * 0.45f)
        // Ogee/Cusped Indian Royal Arch
        cubicTo(w * 0.18f, h * 0.20f, w * 0.35f, h * 0.12f, w * 0.50f, h * 0.05f)
        cubicTo(w * 0.65f, h * 0.12f, w * 0.82f, h * 0.20f, w * 0.85f, h * 0.45f)
        lineTo(w * 0.85f, h)
    }

    drawPath(
        path = archPath,
        color = Color(0xFFD4AF37).copy(alpha = 0.18f),
        style = Stroke(width = 2f)
    )

    // Inner arch accent
    val innerArch = Path().apply {
        moveTo(w * 0.22f, h)
        lineTo(w * 0.22f, h * 0.52f)
        cubicTo(w * 0.26f, h * 0.28f, w * 0.38f, h * 0.20f, w * 0.50f, h * 0.14f)
        cubicTo(w * 0.62f, h * 0.20f, w * 0.74f, h * 0.28f, w * 0.78f, h * 0.52f)
        lineTo(w * 0.78f, h)
    }
    drawPath(
        path = innerArch,
        color = Color(0xFFFFD700).copy(alpha = 0.12f),
        style = Stroke(width = 1.2f)
    )
}

private fun DrawScope.drawJaaliLattice(w: Float, h: Float) {
    // Left jaali diamond grid
    for (r in 0..4) {
        val y = h * 0.25f + (r * h * 0.14f)
        drawLine(
            color = Color(0xFFD4AF37).copy(alpha = 0.10f),
            start = Offset(0f, y),
            end = Offset(w * 0.15f, y + h * 0.10f),
            strokeWidth = 1f
        )
        drawLine(
            color = Color(0xFFD4AF37).copy(alpha = 0.10f),
            start = Offset(0f, y + h * 0.10f),
            end = Offset(w * 0.15f, y),
            strokeWidth = 1f
        )
    }

    // Right jaali diamond grid
    for (r in 0..4) {
        val y = h * 0.25f + (r * h * 0.14f)
        drawLine(
            color = Color(0xFFD4AF37).copy(alpha = 0.10f),
            start = Offset(w * 0.85f, y),
            end = Offset(w, y + h * 0.10f),
            strokeWidth = 1f
        )
        drawLine(
            color = Color(0xFFD4AF37).copy(alpha = 0.10f),
            start = Offset(w * 0.85f, y + h * 0.10f),
            end = Offset(w, y),
            strokeWidth = 1f
        )
    }
}

