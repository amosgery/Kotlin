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
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interface for game components that can be rendered on a Compose [DrawScope].
 */
interface IDrawable {

    /**
     * Renders the entity on the provided Compose [drawScope].
     *
     * @param drawScope The Compose [DrawScope] target to draw on.
     */
    fun draw(drawScope: DrawScope)
}

/**
 * Represents the stickman runner player entity in the game, implementing [IDrawable].
 *
 * @property cx Center X coordinate of the player in pixels.
 * @property cy Center Y coordinate of the player in pixels.
 * @property runCycle Current running animation phase/cycle value.
 * @property isJumping Whether the player is currently in jumping state.
 */
class RunningMan(
    var cx: Float = 0f,
    var cy: Float = 0f,
    var runCycle: Float = 0f,
    var isJumping: Boolean = false,
) : IDrawable {

    /**
     * Renders the animated stickman figure on the provided [drawScope].
     *
     * @param drawScope The Compose [DrawScope] target to draw on.
     */
    override fun draw(drawScope: DrawScope) {
        val headRadius = 14f
        val bodyLength = 36f
        val legLength = 32f
        val armLength = 24f

        val strokeWidth = 5f
        val runnerColor = Color(0xFF00E5FF)

        val headCenter = Offset(cx, cy - bodyLength - (headRadius * 2f))
        val neck = Offset(cx, cy - bodyLength)
        val hip = Offset(cx, cy)

        with(drawScope) {
            // 1. Head
            drawCircle(
                color = runnerColor,
                radius = headRadius,
                center = headCenter,
            )

            // 2. Torso (Body)
            drawLine(
                color = runnerColor,
                start = neck,
                end = hip,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )

            val legAngle1: Float
            val legAngle2: Float
            val armAngle1: Float
            val armAngle2: Float

            if (isJumping) {
                legAngle1 = 0.6f
                legAngle2 = -0.5f
                armAngle1 = -0.8f
                armAngle2 = 0.7f
            } else {
                legAngle1 = sin(runCycle.toDouble()).toFloat() * 0.8f
                legAngle2 = -legAngle1
                armAngle1 = -legAngle1 * 0.7f
                armAngle2 = -armAngle1
            }

            // 3. Legs
            val knee1 = Offset(
                hip.x + (sin(legAngle1.toDouble()).toFloat() * (legLength * 0.6f)),
                hip.y + (cos(legAngle1.toDouble()).toFloat() * (legLength * 0.6f)),
            )
            val foot1 = Offset(
                knee1.x + (sin((legAngle1 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f)),
                knee1.y + (cos((legAngle1 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f)),
            )

            val knee2 = Offset(
                hip.x + (sin(legAngle2.toDouble()).toFloat() * (legLength * 0.6f)),
                hip.y + (cos(legAngle2.toDouble()).toFloat() * (legLength * 0.6f)),
            )
            val foot2 = Offset(
                knee2.x + (sin((legAngle2 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f)),
                knee2.y + (cos((legAngle2 * 0.5f).toDouble()).toFloat() * (legLength * 0.5f)),
            )

            drawLine(runnerColor, hip, knee1, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            drawLine(runnerColor, knee1, foot1, strokeWidth = strokeWidth, cap = StrokeCap.Round)

            drawLine(runnerColor, hip, knee2, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            drawLine(runnerColor, knee2, foot2, strokeWidth = strokeWidth, cap = StrokeCap.Round)

            // 4. Arms
            val shoulder = Offset(cx, cy - (bodyLength * 0.8f))

            val elbow1 = Offset(
                shoulder.x + (sin(armAngle1.toDouble()).toFloat() * armLength),
                shoulder.y + (cos(armAngle1.toDouble()).toFloat() * armLength),
            )
            val elbow2 = Offset(
                shoulder.x + (sin(armAngle2.toDouble()).toFloat() * armLength),
                shoulder.y + (cos(armAngle2.toDouble()).toFloat() * armLength),
            )

            drawLine(runnerColor, shoulder, elbow1, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            drawLine(runnerColor, shoulder, elbow2, strokeWidth = strokeWidth, cap = StrokeCap.Round)
        }
    }
}

/**
 * Represents a rock obstacle entity in the game, implementing [IDrawable].
 *
 * @property xRatio Normalized horizontal position ratio relative to screen width.
 * @property widthPx Total width of the rock in pixels.
 * @property heightPx Total height of the rock in pixels.
 */
private data class RockObstacle(
    var xRatio: Float,
    val widthPx: Float = 45f,
    val heightPx: Float = 40f,
) : IDrawable {

    /**
     * Draws the rock obstacle on [drawScope] at a specific [groundY] coordinate.
     *
     * @param drawScope The Compose [DrawScope] target to draw on.
     * @param groundY Ground line Y coordinate in pixels.
     */
    fun drawAt(drawScope: DrawScope, groundY: Float) {
        val x = xRatio * drawScope.size.width
        val path = Path().apply {
            moveTo(x - (widthPx / 2f), groundY)
            lineTo(x - (widthPx / 3f), groundY - (heightPx * 0.8f))
            lineTo(x, groundY - heightPx)
            lineTo(x + (widthPx / 3f), groundY - (heightPx * 0.7f))
            lineTo(x + (widthPx / 2f), groundY)
            close()
        }

        with(drawScope) {
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF9F1C), Color(0xFFB85C00)),
                ),
            )
            drawPath(
                path = path,
                color = Color(0xFFFFD700),
                style = Stroke(width = 2.5f),
            )
        }
    }

    /**
     * Renders the rock obstacle using the default ground line level.
     *
     * @param drawScope The Compose [DrawScope] target to draw on.
     */
    override fun draw(drawScope: DrawScope) {
        val groundY = drawScope.size.height * 0.72f
        drawAt(drawScope, groundY)
    }
}

/**
 * Composable screen for the Runner Dash endless runner game.
 *
 * @param modifier Optional [Modifier] for layout configuration.
 */
@Composable
fun RunningManGameScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember {
        mutableIntStateOf(GamePrefs.getHighScore(context, GamePrefs.KEY_RUNNER_HIGH_SCORE))
    }
    var isPlaying by remember { mutableStateOf(value = false) }
    var isGameOver by remember { mutableStateOf(value = false) }

    // Runner physics
    var playerYOffset by remember { mutableFloatStateOf(0f) }
    var jumpVelocity by remember { mutableFloatStateOf(0f) }
    var isJumping by remember { mutableStateOf(value = false) }
    var runCycle by remember { mutableFloatStateOf(0f) }

    // RunningMan Drawable Instance
    val runningMan = remember { RunningMan() }

    // Obstacles list
    val rocks = remember { mutableStateListOf<RockObstacle>() }

    /** Triggers player jump physics when user taps the screen during gameplay. */
    fun triggerJump() {
        if (!isJumping && isPlaying) {
            isJumping = true
            jumpVelocity = 24f
        }
    }

    /** Resets score, player position, animation states, and rock obstacles to start a new game. */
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
                delay(16.milliseconds) // ~60 FPS update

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
                val currentSpeed = 0.014f + ((score / 200) * 0.002f)
                for (rock in rocks) {
                    rock.xRatio -= currentSpeed

                    // Reset when rock leaves left boundary
                    if (rock.xRatio < -0.1f) {
                        val maxOtherX = rocks.maxOfOrNull { it.xRatio } ?: 1.0f
                        rock.xRatio = maxOf(1.2f, maxOtherX + 0.5f + (Random.nextFloat() * 0.3f))
                        score += 10
                    }

                    // Collision Detection with Runner (fixed X at 0.18f width)
                    val runnerXRatio = 0.18f
                    val xDistance = abs(rock.xRatio - runnerXRatio)

                    // Collision range when rock reaches runner X position
                    if ((xDistance < 0.05f) && (playerYOffset < (rock.heightPx * 0.85f))) {
                        isPlaying = false
                        isGameOver = true
                        if (score > highScore) {
                            highScore = score
                            GamePrefs.saveHighScore(context, GamePrefs.KEY_RUNNER_HIGH_SCORE, highScore)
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
            },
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
                size = Size(width, height - groundY),
            )
            drawLine(
                color = Color(0xFF00E5FF),
                start = Offset(0f, groundY),
                end = Offset(width, groundY),
                strokeWidth = 4f,
            )

            // 2. Draw Rocks via IDrawable
            if (isPlaying || isGameOver) {
                for (rock in rocks) {
                    rock.drawAt(this, groundY)
                }
            }

            // 3. Draw Animated Running Man via IDrawable
            runningMan.cx = 0.18f * width
            runningMan.cy = groundY - playerYOffset
            runningMan.runCycle = runCycle
            runningMan.isJumping = isJumping

            runningMan.draw(this)
        }

        // Top Stats Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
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
                        text = score.toString(),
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
                        text = highScore.toString(),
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
                    .padding(bottom = 24.dp),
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
