package com.example.animations.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Data class representing a falling energy ball obstacle in the Rocket Game.
 *
 * @property x Normalized horizontal X position (0.0 to 1.0).
 * @property y Normalized vertical Y position (0.0 to 1.0).
 * @property radius Radius of the ball in pixels.
 * @property speedY Downward movement speed.
 * @property speedX Horizontal movement speed.
 * @property color Color integer of the ball.
 */
private class ViewGameBall(
    var x: Float,
    var y: Float,
    val radius: Float,
    var speedY: Float,
    var speedX: Float,
    val color: Int,
) {
    val gradientColors = intArrayOf(android.graphics.Color.WHITE, color)
}

/**
 * Custom Android [View] class implementing the Rocket Game engine and canvas rendering on the UI thread.
 *
 * @param context The application or activity context.
 * @param attrs Optional attribute set for XML inflation.
 * @param defStyleAttr Default style attribute.
 */
private class RocketGameView(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /** Indicates whether the game is currently actively running. */
    var isPlaying = false
        private set

    /** Indicates whether the game ended due to a collision. */
    var isGameOver = false
        private set

    private var score = 0
    private var rocketXRatio = 0.5f

    private val balls = mutableListOf<ViewGameBall>()

    // Flame scale animation
    private var flameScale = 1.0f
    private var flameIncreasing = true

    /** Callback triggered when the score changes. */
    var onScoreChanged: ((Int) -> Unit)? = null

    /** Callback triggered when the game ends. */
    var onGameOverState: ((Int) -> Unit)? = null

    private var lastTouchX = 0f

    // Paint instances
    private val starPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        alpha = 128
        isAntiAlias = true
    }

    private val ballPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val flamePaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val wingPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val bodyPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val windowFillPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val windowStrokePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    /** Runnable instance executing 60FPS physics updates and triggering redrawing via [invalidate]. */
    private val frameRunnable = object : Runnable {
        override fun run() {
            if (isPlaying && !isGameOver) {
                updateGameLogic()
                invalidate()
                postDelayed(this, 16) // ~60 FPS update
            }
        }
    }

    /**
     * Initializes game obstacles, resets score, and starts the game physics loop.
     */
    fun startGame() {
        score = 0
        rocketXRatio = 0.5f
        balls.clear()
        val ballColors = listOf(
            0xFFFF2A6D.toInt(),
            0xFF00E5FF.toInt(),
            0xFFFFD700.toInt(),
            0xFF10B981.toInt(),
        )
        for (i in 0..2) {
            balls.add(
                ViewGameBall(
                    x = Random.nextFloat(),
                    y = (-0.2f * i) - 0.1f,
                    radius = 35f + (Random.nextFloat() * 15f),
                    speedY = 0.008f + (Random.nextFloat() * 0.006f),
                    speedX = (Random.nextFloat() - 0.5f) * 0.004f,
                    color = ballColors[i % ballColors.size],
                )
            )
        }
        isGameOver = false
        isPlaying = true
        onScoreChanged?.invoke(score)
        removeCallbacks(frameRunnable)
        post(frameRunnable)
        invalidate()
    }

    /**
     * Updates ball physics, wall bounces, rocket collision detection, and engine flame scaling.
     */
    private fun updateGameLogic() {
        // Flame pulsing
        if (flameIncreasing) {
            flameScale += 0.05f
            if (flameScale >= 1.4f) flameIncreasing = false
        } else {
            flameScale -= 0.05f
            if (flameScale <= 0.8f) flameIncreasing = true
        }

        // Update Balls
        for (ball in balls) {
            ball.y += ball.speedY
            ball.x += ball.speedX

            if (ball.x !in 0.05f..0.95f) {
                ball.speedX = -ball.speedX
            }

            if (ball.y > 1.05f) {
                ball.y = -0.1f
                ball.x = Random.nextFloat() * 0.8f + 0.1f
                ball.speedY = 0.008f + (score / 10) * 0.001f + Random.nextFloat() * 0.004f
                score += 10
                onScoreChanged?.invoke(score)
            }

            // Collision check with rocket
            val rocketY = 0.82f
            val distanceX = ball.x - rocketXRatio
            val distanceY = ball.y - rocketY
            val distance = hypot(distanceX, distanceY)

            if (distance < 0.08f) {
                isPlaying = false
                isGameOver = true
                onGameOverState?.invoke(score)
                break
            }
        }
    }

    /**
     * Called when a click event is performed; required for custom accessibility handling.
     *
     * @return Always returns true.
     */
    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    /**
     * Handles touch drag gestures to update rocket horizontal steering position.
     *
     * @param event The motion event containing touch coordinates and actions.
     * @return True if event was handled, false otherwise.
     */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isPlaying) return super.onTouchEvent(event)
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX
                lastTouchX = event.x
                if (width > 0) {
                    val deltaRatio = dx / width.toFloat()
                    rocketXRatio = (rocketXRatio + deltaRatio).coerceIn(0.08f, 0.92f)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * Renders background star field, energy balls, and rocket graphics on [canvas].
     *
     * @param canvas The target [Canvas] to draw graphics on.
     */
    @Suppress("DrawAllocation")
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        if (w == 0f || h == 0f) return

        // 1. Draw Starry Space Background
        drawStars(canvas, w, h)

        // 2. Draw Falling Balls
        if (isPlaying || isGameOver) {
            for (ball in balls) {
                val cx = ball.x * w
                val cy = ball.y * h

                ballPaint.shader = RadialGradient(
                    cx, cy, ball.radius * 1.2f,
                    ball.gradientColors,
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, ball.radius, ballPaint)
            }
        }

        // 3. Draw Rocket at Bottom
        val rocketCx = rocketXRatio * w
        val rocketCy = 0.82f * h
        drawRocket(canvas, rocketCx, rocketCy, if (isPlaying) flameScale else 0f)
    }

    /**
     * Draws static star background dots across the canvas.
     *
     * @param canvas Target canvas to draw on.
     * @param w Canvas width in pixels.
     * @param h Canvas height in pixels.
     */
    private fun drawStars(canvas: Canvas, w: Float, h: Float) {
        val starCoords = listOf(
            floatArrayOf(w * 0.15f, h * 0.1f),
            floatArrayOf(w * 0.85f, h * 0.18f),
            floatArrayOf(w * 0.4f, h * 0.25f),
            floatArrayOf(w * 0.7f, h * 0.35f),
            floatArrayOf(w * 0.25f, h * 0.5f),
            floatArrayOf(w * 0.9f, h * 0.65f),
            floatArrayOf(w * 0.1f, h * 0.75f),
            floatArrayOf(w * 0.6f, h * 0.85f)
        )
        for (coord in starCoords) {
            canvas.drawCircle(coord[0], coord[1], 3f, starPaint)
        }
    }

    /**
     * Draws rocket body, wings, window, and engine flame at specified coordinates.
     *
     * @param canvas Target canvas to draw on.
     * @param cx Center X position of rocket.
     * @param cy Center Y position of rocket.
     * @param flameScale Pulsing scale factor for engine flame.
     */
    private fun drawRocket(canvas: Canvas, cx: Float, cy: Float, flameScale: Float) {
        val rocketWidth = 44f
        val rocketHeight = 70f

        // 1. Engine Flame
        if (flameScale > 0f) {
            val flamePath = Path().apply {
                moveTo(cx - 12f, cy + rocketHeight / 2f)
                lineTo(cx, cy + rocketHeight / 2f + (25f * flameScale))
                lineTo(cx + 12f, cy + rocketHeight / 2f)
                close()
            }
            flamePaint.shader = LinearGradient(
                cx, cy + rocketHeight / 2f,
                cx, cy + rocketHeight / 2f + (25f * flameScale),
                0xFFFFD700.toInt(), 0xFFFF2A6D.toInt(),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(flamePath, flamePaint)
        }

        // 2. Wings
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
        wingPaint.color = 0xFF7B2CBF.toInt()
        canvas.drawPath(leftWing, wingPaint)
        canvas.drawPath(rightWing, wingPaint)

        // 3. Rocket Body
        val bodyPath = Path().apply {
            moveTo(cx, cy - rocketHeight / 2f - 10f)
            quadTo(
                cx + rocketWidth / 2f, cy - 10f,
                cx + rocketWidth / 2f - 4f, cy + rocketHeight / 2f
            )
            lineTo(cx - rocketWidth / 2f + 4f, cy + rocketHeight / 2f)
            quadTo(
                cx - rocketWidth / 2f, cy - 10f,
                cx, cy - rocketHeight / 2f - 10f
            )
            close()
        }
        bodyPaint.shader = LinearGradient(
            cx, cy - rocketHeight / 2f - 10f,
            cx, cy + rocketHeight / 2f,
            0xFF00E5FF.toInt(), android.graphics.Color.WHITE,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(bodyPath, bodyPaint)

        // 4. Cockpit Window
        windowFillPaint.color = 0xFF090D16.toInt()
        canvas.drawCircle(cx, cy - 8f, 10f, windowFillPaint)

        windowStrokePaint.color = 0xFF00E5FF.toInt()
        canvas.drawCircle(cx, cy - 8f, 10f, windowStrokePaint)
    }

}

/**
 * Composable screen for the Rocket Dodger game embedding [RocketGameView] and handling UI overlays.
 *
 * @param modifier Optional [Modifier] for layout configuration.
 */
@Composable
fun RocketGameScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember {
        mutableIntStateOf(GamePrefs.getHighScore(context, GamePrefs.KEY_ROCKET_HIGH_SCORE))
    }
    var isPlaying by remember { mutableStateOf(value = false) }
    var isGameOver by remember { mutableStateOf(value = false) }

    var gameViewRef by remember { mutableStateOf<RocketGameView?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
    ) {
        // Custom RocketGameView
        AndroidView(
            factory = { contextView ->
                RocketGameView(contextView).also { view ->
                    view.onScoreChanged = { newScore ->
                        score = newScore
                    }
                    view.onGameOverState = { finalScore ->
                        isPlaying = false
                        isGameOver = true
                        if (finalScore > highScore) {
                            highScore = finalScore
                            GamePrefs.saveHighScore(context, GamePrefs.KEY_ROCKET_HIGH_SCORE, highScore)
                        }
                    }
                    gameViewRef = view
                }
            },
            modifier = Modifier.fillMaxSize()
        )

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
                        text = score.toString(),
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
                        text = highScore.toString(),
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
        AnimatedVisibility(
            visible = !isPlaying,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Card(
                modifier = Modifier.padding(32.dp),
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
                        onClick = {
                            isPlaying = true
                            isGameOver = false
                            gameViewRef?.startGame()
                        },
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
