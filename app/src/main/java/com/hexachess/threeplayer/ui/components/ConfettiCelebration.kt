package com.hexachess.threeplayer.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
    val initialX: Float, // Normalized 0..1
    val initialY: Float,
    val speedX: Float,
    val speedY: Float,
    val size: Float,
    val rotationSpeed: Float,
    val color: Color
)

/**
 * High-performance 60fps victory confetti celebration particle burst.
 */
@Composable
fun ConfettiCelebration(
    modifier: Modifier = Modifier,
    particleCount: Int = 80
) {
    val transition = rememberInfiniteTransition(label = "confettiLoop")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiProgress"
    )

    val particles = remember {
        val colors = listOf(
            Color(0xFFFFD700), // Swarna Gold
            Color(0xFFFF9933), // Kesari Saffron
            Color(0xFF38BDF8), // Mayura Peacock
            Color(0xFF10B981), // Emerald
            Color(0xFFE11D48), // Ruby
            Color(0xFFFFFFFF)  // Silver Ivory
        )
        val rnd = Random(42)
        List(particleCount) {
            val angle = rnd.nextDouble(0.0, 2.0 * Math.PI)
            val speed = rnd.nextFloat() * 0.6f + 0.3f
            Particle(
                initialX = 0.5f,
                initialY = 0.45f,
                speedX = (cos(angle) * speed).toFloat(),
                speedY = (sin(angle) * speed).toFloat() - 0.4f, // initial upward thrust
                size = rnd.nextFloat() * 10f + 6f,
                rotationSpeed = (rnd.nextFloat() - 0.5f) * 720f,
                color = colors[rnd.nextInt(colors.size)]
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val gravity = 0.85f

        for (p in particles) {
            val t = progress
            val x = (p.initialX * w) + (p.speedX * w * 0.75f * t)
            val y = (p.initialY * h) + (p.speedY * h * 0.6f * t) + (0.5f * gravity * h * t * t)
            val alpha = (1f - (t * 0.9f)).coerceIn(0f, 1f)
            val rotation = t * p.rotationSpeed

            rotate(degrees = rotation, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x - p.size / 2f, y - p.size / 2f),
                    size = Size(p.size, p.size * 0.6f)
                )
            }
        }
    }
}

