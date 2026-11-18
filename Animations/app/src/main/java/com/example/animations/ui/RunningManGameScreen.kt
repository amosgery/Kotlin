package com.example.animations.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class RockObstacle(
    var xRatio: Float,
    val widthPx: Float = 45f,
    val heightPx: Float = 40f
)

@Composable
fun RunningManGameScreen(modifier: Modifier = Modifier) {
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }

    // Runner physics
    var playerYOffset by remember { mutableFloatStateOf(0f) }
    var jumpVelocity by remember { mutableFloatStateOf(0f) }
    var isJumping by remember { mutableStateOf(false) }
    var runCycle by remember { mutableFloatStateOf(0f) }

    // Obstacles list
    val rocks = remember { mutableStateListOf<RockObstacle>() }

    fun triggerJump() {
        if (!isJumping && isPlaying) {
            isJumping = true
            jumpVelocity = 24f
        }
    }

    fun resetGame() {
        score = 0
        playerYOffset = 0f
        jumpVelocity = 0f
        isJumping = false
        runCycle = 0f
        rocks.clear()
        rocks.add(RockObstacle(xRatio = 1.2f, heightPx = 42f))
        rocks.add(RockObstacle(xRatio = 1.8f, heightPx = 36f))
        isGameOver = false
        isPlaying = true
    }

    // 60FPS Physics & Animation Loop
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying) {
                delay(16) // ~60 FPS

                // Advance running cycle
                runCycle += 0.25f

                // Handle Jump Physics
                if (isJumping) {
                    playerYOffset += jumpVelocity
                    jumpVelocity -= 1.3f // Gravity
                    if (playerYOffset <= 0f) {
                        playerYOffset = 0f
                        isJumping = false
                        jumpVelocity = 0f
                    }
                }

                // Move Rocks leftwards
                val currentSpeed = 0.014f + (score / 200) * 0.002f
                for (rock in rocks) {
                    rock.xRatio -= currentSpeed

                    // Reset when rock leaves left boundary
                    if (rock.xRatio < -0.1f) {
                        val maxOtherX = rocks.maxOfOrNull { it.xRatio } ?: 1.0f
                        rock.xRatio = maxOf(1.2f, maxOtherX + 0.5f + Random.nextFloat() * 0.3f)
                        score += 10
                    }

                    // Collision Detection with Runner (fixed X at 0.18f width)
                    val runnerXRatio = 0.18f
                    val xDistance = abs(rock.xRatio - runnerXRatio)
                    
                    // Collision range when rock reaches runner X position
                    if (xDistance < 0.05f && playerYOffset < rock.heightPx * 0.85f) {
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
            .background(Color(0xFF0F172A))
            .clickable {
                if (isPlaying) {
                    triggerJump()
                }
            }
    ) {
        // Main Game Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val groundY = height * 0.72f

            // 1. Draw Sky & Ground
            drawRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(0f, groundY),
                size = Size(width, height - groundY)
            )
            drawLine(
                color = Color(0xFF00E5FF),
                start = Offset(0f, groundY),
                end = Offset(width, groundY),
                strokeWidth = 4f
            )

            // 2. Draw Rocks
            if (isPlaying || isGameOver) {
                for (rock in rocks) {
                    val rx = rock.xRatio * width
                    drawRockObstacle(
                        x = rx,
                        groundY = groundY,
                        widthPx = rock.widthPx,
                        heightPx = rock.heightPx
                    )
                }
            }

            // 3. Draw Animated Running Man
            val runnerX = 0.18f * width
            val runnerY = groundY - playerYOffset

            drawRunningMan(
                cx = runnerX,
                cy = runnerY,
                runCycle = runCycle,
                isJumping = isJumping
            )
        }

        // Top Stats Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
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
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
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

        // Touch Prompt
        if (isPlaying) {
            Text(
                text = "Tap Anywhere to JUMP over rocks!",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            )
        }

        // Start / Game Over Modal
        if (!isPlaying) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isGameOver) "💥 CRASHED! 💥" else "🏃 RUNNER DASH 🏃",
                        color = if (isGameOver) Color(0xFFFF2A6D) else Color(0xFF00E5FF),
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isGameOver) "You tripped on a rock obstacle!"
                        else "Tap the screen to make the running man jump over incoming rocks!",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp
                    )

                    if (isGameOver) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Score Achieved: $score",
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
                            text = if (isGameOver) "Run Again" else "Start Running",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

// Draw Rock Obstacle on ground
private fun DrawScope.drawRockObstacle(x: Float, groundY: Float, widthPx: Float, heightPx: Float) {
    val path = Path().apply {
        moveTo(x - widthPx / 2f, groundY)
        lineTo(x - widthPx / 3f, groundY - heightPx * 0.8f)
        lineTo(x, groundY - heightPx)
        lineTo(x + widthPx / 3f, groundY - heightPx * 0.7f)
        lineTo(x + widthPx / 2f, groundY)
        close()
    }

    // Rock body gradient fill
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFF9F1C), Color(0xFFB85C00))
        )
    )

    // Rock outline highlight
    drawPath(
        path = path,
        color = Color(0xFFFFD700),
        style = Stroke(width = 2.5f)
    )
}

// Draw Animated Running Man
private fun DrawScope.drawRunningMan(cx: Float, cy: Float, runCycle: Float, isJumping: Boolean) {
    val headRadius = 14f
    val bodyLength = 36f
    val legLength = 32f
    val armLength = 24f

    val strokeWidth = 5f
    val runnerColor = Color(0xFF00E5FF)

    val headCenter = Offset(cx, cy - bodyLength - headRadius * 2f)
    val neck = Offset(cx, cy - bodyLength)
    val hip = Offset(cx, cy)

    // 1. Head
    drawCircle(
        color = runnerColor,
        radius = headRadius,
        center = headCenter
    )

    // 2. Torso (Body)
    drawLine(
        color = runnerColor,
        start = neck,
        end = hip,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )

    // Calculate Leg and Arm Joint angles based on running phase or jumping state
    val legAngle1: Float
    val legAngle2: Float
    val armAngle1: Float
    val armAngle2: Float

    if (isJumping) {
        // Jumping pose (tucked legs, arms spread)
        legAngle1 = 0.6f
        legAngle2 = -0.5f
        armAngle1 = -0.8f
        armAngle2 = 0.7f
    } else {
        // Running cycle (sinusoidal leg & arm sway)
        legAngle1 = sin(runCycle.toDouble()).toFloat() * 0.8f
        legAngle2 = -legAngle1
        armAngle1 = -legAngle1 * 0.7f
        armAngle2 = -armAngle1
    }

    // 3. Legs
    val knee1 = Offset(
        hip.x + sin(legAngle1.toDouble()).toFloat() * (legLength * 0.6f),
        hip.y + cos(legAngle1.toDouble()).toFloat() * (legLength * 0.6f)
    )
    val foot1 = Offset(
        knee1.x + sin((legAngle1 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f),
        knee1.y + cos((legAngle1 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f)
    )

    val knee2 = Offset(
        hip.x + sin(legAngle2.toDouble()).toFloat() * (legLength * 0.6f),
        hip.y + cos(legAngle2.toDouble()).toFloat() * (legLength * 0.6f)
    )
    val foot2 = Offset(
        knee2.x + sin((legAngle2 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f),
        knee2.y + cos((legAngle2 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f)
    )

    drawLine(runnerColor, hip, knee1, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(runnerColor, knee1, foot1, strokeWidth = strokeWidth, cap = StrokeCap.Round)

    drawLine(runnerColor, hip, knee2, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(runnerColor, knee2, foot2, strokeWidth = strokeWidth, cap = StrokeCap.Round)

    // 4. Arms
    val shoulder = Offset(cx, cy - bodyLength * 0.8f)

    val elbow1 = Offset(
        shoulder.x + sin(armAngle1.toDouble()).toFloat() * armLength,
        shoulder.y + cos(armAngle1.toDouble()).toFloat() * armLength
    )
    val elbow2 = Offset(
        shoulder.x + sin(armAngle2.toDouble()).toFloat() * armLength,
        shoulder.y + cos(armAngle2.toDouble()).toFloat() * armLength
    )

    drawLine(runnerColor, shoulder, elbow1, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(runnerColor, shoulder, elbow2, strokeWidth = strokeWidth, cap = StrokeCap.Round)
}
