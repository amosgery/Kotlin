package com.example.animations.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

private data class GameBall(
    var x: Float,
    var y: Float,
    val radius: Float,
    var speedY: Float,
    var speedX: Float,
    val color: Color
)

@Composable
fun RocketGameScreen(modifier: Modifier = Modifier) {
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }

    // Rocket position ratio (0.1 to 0.9 across screen width)
    var rocketXRatio by remember { mutableFloatStateOf(0.5f) }

    // Balls list
    val balls = remember { mutableStateListOf<GameBall>() }

    // Animated flame scale
    val infiniteTransition = rememberInfiniteTransition(label = "FlameTransition")
    val flameScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameScale"
    )

    fun resetGame() {
        score = 0
        rocketXRatio = 0.5f
        balls.clear()
        val ballColors = listOf(
            Color(0xFFFF2A6D), // Neon Pink
            Color(0xFF00E5FF), // Cyan
            Color(0xFFFFD700), // Gold
            Color(0xFF10B981)  // Emerald
        )
        // Add 3 initial balls at top
        for (i in 0..2) {
            balls.add(
                GameBall(
                    x = Random.nextFloat(),
                    y = -0.2f * i - 0.1f,
                    radius = 35f + Random.nextFloat() * 15f,
                    speedY = 0.008f + Random.nextFloat() * 0.006f,
                    speedX = (Random.nextFloat() - 0.5f) * 0.004f,
                    color = ballColors[i % ballColors.size]
                )
            )
        }
        isGameOver = false
        isPlaying = true
    }

    // Main 60FPS Game Loop
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying) {
                delay(16) // ~60 FPS

                // Update ball positions
                for (ball in balls) {
                    ball.y += ball.speedY
                    ball.x += ball.speedX

                    // Bounce off left/right side walls
                    if (ball.x < 0.05f || ball.x > 0.95f) {
                        ball.speedX = -ball.speedX
                    }

                    // Reset when ball falls past bottom screen
                    if (ball.y > 1.05f) {
                        ball.y = -0.1f
                        ball.x = Random.nextFloat() * 0.8f + 0.1f
                        ball.speedY = 0.008f + (score / 10) * 0.001f + Random.nextFloat() * 0.004f
                        score += 10
                    }

                    // Collision Detection with Rocket at bottom (y around 0.85f)
                    val rocketY = 0.82f
                    val distanceX = (ball.x - rocketXRatio)
                    val distanceY = (ball.y - rocketY)
                    val distance = hypot(distanceX, distanceY)

                    if (distance < 0.08f) { // Collision hit radius
                        isPlaying = false
                        isGameOver = true
                        if (score > highScore) {
                            highScore = score
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
            .pointerInput(isPlaying) {
                if (isPlaying) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val newRatio = rocketXRatio + (dragAmount.x / size.width)
                        rocketXRatio = newRatio.coerceIn(0.08f, 0.92f)
                    }
                }
            }
    ) {
        // Starry Background & Game Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Background twinkling stars
            drawStars(width, height)

            // Draw Balls
            if (isPlaying || isGameOver) {
                for (ball in balls) {
                    val cx = ball.x * width
                    val cy = ball.y * height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, ball.color),
                            center = Offset(cx, cy),
                            radius = ball.radius * 1.2f
                        ),
                        radius = ball.radius,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Draw Rocket at bottom (rocketXRatio, 0.82f height)
            val rocketCx = rocketXRatio * width
            val rocketCy = 0.82f * height
            drawRocket(
                cx = rocketCx,
                cy = rocketCy,
                flameScale = if (isPlaying) flameScale else 0f
            )
        }

        // Top Header: Score & Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SCORE: ",
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "$score",
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HIGH: ",
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "$highScore",
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }
            }
        }

        // Touch Control Prompt at Bottom
        if (isPlaying) {
            Text(
                text = "◄ Drag anywhere to steer Rocket ►",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
            )
        }

        // Start / Game Over Overlay Modal
        if (!isPlaying) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isGameOver) "🚀 GAME OVER 🚀" else "🚀 ROCKET DODGER 🚀",
                        color = if (isGameOver) Color(0xFFFF2A6D) else Color(0xFF00E5FF),
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isGameOver) "You crashed into a falling energy ball!"
                        else "Dodge the falling balls by dragging the rocket left and right!",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    if (isGameOver) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Final Score: $score",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { resetGame() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00E5FF),
                            contentColor = Color(0xFF090D16)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isGameOver) Icons.Default.Refresh else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isGameOver) "Try Again" else "Start Game",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

// Draw static space stars background
private fun DrawScope.drawStars(width: Float, height: Float) {
    val starCoords = listOf(
        Offset(width * 0.15f, height * 0.1f),
        Offset(width * 0.85f, height * 0.18f),
        Offset(width * 0.4f, height * 0.25f),
        Offset(width * 0.7f, height * 0.35f),
        Offset(width * 0.25f, height * 0.5f),
        Offset(width * 0.9f, height * 0.65f),
        Offset(width * 0.1f, height * 0.75f),
        Offset(width * 0.6f, height * 0.85f)
    )
    for (coord in starCoords) {
        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = 3f,
            center = coord
        )
    }
}

// Draw Rocket with wings, window, and animated engine flame
private fun DrawScope.drawRocket(cx: Float, cy: Float, flameScale: Float) {
    val rocketWidth = 44f
    val rocketHeight = 70f

    // 1. Engine Flame (Yellow & Neon Red)
    if (flameScale > 0f) {
        val flamePath = Path().apply {
            moveTo(cx - 12f, cy + rocketHeight / 2f)
            lineTo(cx, cy + rocketHeight / 2f + (25f * flameScale))
            lineTo(cx + 12f, cy + rocketHeight / 2f)
            close()
        }
        drawPath(
            path = flamePath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFD700), Color(0xFFFF2A6D))
            )
        )
    }

    // 2. Rocket Side Wings (Purple)
    val leftWing = Path().apply {
        moveTo(cx - 10f, cy + 10f)
        lineTo(cx - rocketWidth / 2f - 12f, cy + rocketHeight / 2f)
        lineTo(cx - 10f, cy + rocketHeight / 2f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(cx + 10f, cy + 10f)
        lineTo(cx + rocketWidth / 2f + 12f, cy + rocketHeight / 2f)
        lineTo(cx + 10f, cy + rocketHeight / 2f)
        close()
    }
    drawPath(leftWing, color = Color(0xFF7B2CBF))
    drawPath(rightWing, color = Color(0xFF7B2CBF))

    // 3. Rocket Body (Sleek White & Cyan nose)
    val bodyPath = Path().apply {
        moveTo(cx, cy - rocketHeight / 2f - 10f) // Nose tip
        quadraticTo(
            cx + rocketWidth / 2f, cy - 10f,
            cx + rocketWidth / 2f - 4f, cy + rocketHeight / 2f
        )
        lineTo(cx - rocketWidth / 2f + 4f, cy + rocketHeight / 2f)
        quadraticTo(
            cx - rocketWidth / 2f, cy - 10f,
            cx, cy - rocketHeight / 2f - 10f
        )
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF00E5FF), Color.White)
        )
    )

    // 4. Cockpit Circular Window (Dark Blue with Ring)
    drawCircle(
        color = Color(0xFF090D16),
        radius = 10f,
        center = Offset(cx, cy - 8f)
    )
    drawCircle(
        color = Color(0xFF00E5FF),
        radius = 10f,
        center = Offset(cx, cy - 8f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
    )
}
