package com.example.animations.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.core.graphics.withRotation
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Grid configuration constants
private const val GRID_COLUMNS = 18
private const val GRID_ROWS = 24

/**
 * Data class representing a point on the discrete grid.
 *
 * @property x Grid column index.
 * @property y Grid row index.
 */
private data class SnakePoint(val x: Int, val y: Int)

/**
 * Enum representing possible movement directions for the snake.
 */
private enum class SnakeDirection {
    UP, DOWN, LEFT, RIGHT
}

/**
 * Data class representing an explosion particle effect when food is eaten.
 *
 * @property x Horizontal pixel coordinate.
 * @property y Vertical pixel coordinate.
 * @property vx Horizontal velocity component.
 * @property vy Vertical velocity component.
 * @property color Particle color.
 * @property alpha Particle opacity level (0.0 to 1.0).
 * @property size Particle radius size in pixels.
 */
private data class SnakeParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var alpha: Float,
    var size: Float,
)

/**
 * Data class representing a floating score text animation item.
 *
 * @property text The score string displayed (e.g. "+10", "+25").
 * @property x Horizontal pixel coordinate.
 * @property y Vertical pixel coordinate.
 * @property alpha Opacity level (0.0 to 1.0).
 * @property color Text display color.
 */
private data class SnakeFloatingText(
    val text: String,
    var x: Float,
    var y: Float,
    var alpha: Float,
    val color: Color,
)

/**
 * Custom Android [SurfaceView] managing a dedicated hardware rendering thread for the Snake Game.
 *
 * @param context The application context.
 * @param attrs AttributeSet for XML tools/inflation.
 * @param defStyleAttr Default style attribute.
 * @param onSwipeDirection Callback triggered when user performs a swipe gesture.
 */
private class SnakeGameSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    private val onSwipeDirection: (SnakeDirection) -> Unit = {},
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {

    private var renderThread: Thread? = null
    @Volatile private var isRunning = false

    private var touchStartX = 0f
    private var touchStartY = 0f

    // Surface Render State
    @Volatile private var snakeList: List<SnakePoint> = emptyList()
    @Volatile private var foodPoint: SnakePoint = SnakePoint(9, 6)
    @Volatile private var isGolden: Boolean = false
    @Volatile private var headRotation: Float = 0f
    @Volatile private var foodScale: Float = 1f
    @Volatile private var gridAlpha: Float = 0.2f
    @Volatile private var particlesList: List<SnakeParticle> = emptyList()
    @Volatile private var floatingTextList: List<SnakeFloatingText> = emptyList()

    private val gridPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
    }

    private val foodGlowPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val foodPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val snakeHeadPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
        color = 0xFF0284C7.toInt()
    }

    private val eyeWhitePaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
        color = android.graphics.Color.WHITE
    }

    private val eyeDarkPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
        color = 0xFF0F172A.toInt()
    }

    private val bodyPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val particlePaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        textSize = 42f
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    init {
        holder.addCallback(this)
    }

    /**
     * Updates internal state variables consumed by the surface render loop.
     *
     * @param snake Current list of snake body segment coordinates.
     * @param food Current food coordinate.
     * @param isGoldenFood Whether current food is golden bonus food.
     * @param animatedRotation Animated head rotation angle.
     * @param pulseScale Animated food pulse scale.
     * @param gridGlowAlpha Animated grid line alpha opacity.
     * @param particles Active particle effects.
     * @param floatingTexts Active floating score texts.
     */
    fun updateRenderState(
        snake: List<SnakePoint>,
        food: SnakePoint,
        isGoldenFood: Boolean,
        animatedRotation: Float,
        pulseScale: Float,
        gridGlowAlpha: Float,
        particles: List<SnakeParticle>,
        floatingTexts: List<SnakeFloatingText>,
    ) {
        this.snakeList = snake
        this.foodPoint = food
        this.isGolden = isGoldenFood
        this.headRotation = animatedRotation
        this.foodScale = pulseScale
        this.gridAlpha = gridGlowAlpha
        this.particlesList = particles
        this.floatingTextList = floatingTexts
    }

    /** Called when the Surface is created; initializes and starts the ~60FPS rendering thread loop. */
    override fun surfaceCreated(holder: SurfaceHolder) {
        isRunning = true
        renderThread = Thread {
            while (isRunning) {
                val canvas: Canvas? = holder.lockCanvas()
                if (canvas != null) {
                    try {
                        renderFrame(canvas)
                    } finally {
                        holder.unlockCanvasAndPost(canvas)
                    }
                }
                try {
                    Thread.sleep(16) // ~60 FPS
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
        renderThread?.start()
    }

    /** Called when surface dimensions or format change. */
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    /** Called when the Surface is being destroyed; stops and waits for the rendering thread. */
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        isRunning = false
        var retry = true
        while (retry) {
            try {
                renderThread?.join()
                retry = false
            } catch (_: InterruptedException) {
                // retry joining thread
            }
        }
    }

    /** Accessibility helper for click events. */
    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    /** Handles touch swipe gestures for directional controls. */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchStartX = event.x
                touchStartY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                performClick()
                val dx = event.x - touchStartX
                val dy = event.y - touchStartY
                if ((abs(dx) > abs(dy)) && (abs(dx) > 30)) {
                    if (dx > 0) onSwipeDirection(SnakeDirection.RIGHT)
                    else onSwipeDirection(SnakeDirection.LEFT)
                } else if ((abs(dy) > abs(dx)) && (abs(dy) > 30)) {
                    if (dy > 0) onSwipeDirection(SnakeDirection.DOWN)
                    else onSwipeDirection(SnakeDirection.UP)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * Draws background, grid lines, food, snake, particles, and floating text on native [canvas].
     *
     * @param canvas Target native [Canvas] locked from [SurfaceHolder].
     */
    private fun renderFrame(canvas: Canvas) {
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()

        // 1. Background Fill
        canvas.drawColor(Color(0xFF020617).toArgb())

        val cellWidth = width / GRID_COLUMNS
        val cellHeight = height / GRID_ROWS

        // 2. Grid Lines
        gridPaint.color = android.graphics.Color.argb(
            (gridAlpha * 255).toInt().coerceIn(0, 255),
            30,
            41,
            59,
        )
        for (col in 0..GRID_COLUMNS) {
            val x = col * cellWidth
            canvas.drawLine(x, 0f, x, height, gridPaint)
        }
        for (row in 0..GRID_ROWS) {
            val y = row * cellHeight
            canvas.drawLine(0f, y, width, y, gridPaint)
        }

        // 3. Draw Food with Pulsing Glow
        val foodCenterX = (foodPoint.x + 0.5f) * cellWidth
        val foodCenterY = (foodPoint.y + 0.5f) * cellHeight
        val baseFoodRadius = (minOf(cellWidth, cellHeight) / 2.2f) * foodScale
        val foodColorInt = if (isGolden) Color(0xFFFFD700).toArgb() else Color(0xFFFF3D00).toArgb()
        val foodGlowInt = if (isGolden) Color(0x66FFD700).toArgb() else Color(0x66FF3D00).toArgb()

        foodGlowPaint.color = foodGlowInt
        canvas.drawCircle(foodCenterX, foodCenterY, baseFoodRadius * 1.5f, foodGlowPaint)

        foodPaint.color = foodColorInt
        canvas.drawCircle(foodCenterX, foodCenterY, baseFoodRadius, foodPaint)

        // 4. Draw Snake Body & Head
        val currentSnake = snakeList
        val snakeSize = currentSnake.size

        currentSnake.forEachIndexed { index, point ->
            val px = point.x * cellWidth
            val py = point.y * cellHeight

            if (index == 0) {
                // Head with Rotation
                val headCenterX = px + (cellWidth / 2f)
                val headCenterY = py + (cellHeight / 2f)

                canvas.withRotation(headRotation, headCenterX, headCenterY) {
                    val headRect = RectF(
                        px + 2f,
                        py + 2f,
                        px + (cellWidth - 2f),
                        py + (cellHeight - 2f),
                    )
                    drawRoundRect(headRect, cellWidth / 3f, cellHeight / 3f, snakeHeadPaint)

                    // Eyes
                    val eyeRadius = cellWidth * 0.12f
                    val eyeY = py + cellHeight * 0.28f

                    // Left Eye
                    drawCircle(px + cellWidth * 0.3f, eyeY, eyeRadius, eyeWhitePaint)
                    drawCircle(px + cellWidth * 0.3f, eyeY - 1f, eyeRadius * 0.5f, eyeDarkPaint)

                    // Right Eye
                    drawCircle(px + cellWidth * 0.7f, eyeY, eyeRadius, eyeWhitePaint)
                    drawCircle(px + cellWidth * 0.7f, eyeY - 1f, eyeRadius * 0.5f, eyeDarkPaint)
                }
            } else {
                // Body Segment
                val fraction = 1f - ((index.toFloat() / snakeSize) * 0.5f)
                val g = (217 * fraction).toInt().coerceIn(0, 255)
                val b = (255 * fraction).toInt().coerceIn(0, 255)
                bodyPaint.color = android.graphics.Color.rgb(0, g, b)

                val inset = (index.toFloat() / snakeSize * 2f).coerceAtMost(cellWidth / 4f)
                val bodyRect = RectF(
                    px + 2f + inset,
                    py + 2f + inset,
                    px + cellWidth - 2f - inset,
                    py + cellHeight - 2f - inset
                )
                canvas.drawRoundRect(bodyRect, cellWidth / 4f, cellHeight / 4f, bodyPaint)
            }
        }

        // 5. Draw Particle FX
        particlesList.forEach { p ->
            particlePaint.color = p.color.toArgb()
            particlePaint.alpha = (p.alpha.coerceIn(0f, 1f) * 255).toInt()
            canvas.drawCircle(p.x, p.y, p.size, particlePaint)
        }

        // 6. Draw Floating Score Text FX
        floatingTextList.forEach { t ->
            textPaint.color = t.color.toArgb()
            textPaint.alpha = (t.alpha.coerceIn(0f, 1f) * 255).toInt()
            canvas.drawText(t.text, t.x, t.y, textPaint)
        }
    }
}

/**
 * Composable screen for the Neon Snake Game embedding [SnakeGameSurfaceView] and hosting UI overlays and D-Pad.
 *
 * @param modifier Optional [Modifier] for layout configuration.
 */
@Composable
fun SnakeGameScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember {
        mutableIntStateOf(GamePrefs.getHighScore(context, GamePrefs.KEY_SNAKE_HIGH_SCORE))
    }
    var isPlaying by remember { mutableStateOf(value = false) }
    var isGameOver by remember { mutableStateOf(value = false) }

    // Snake State
    var snake by remember {
        mutableStateOf(
            listOf(
                SnakePoint(9, 12),
                SnakePoint(9, 13),
                SnakePoint(9, 14)
            )
        )
    }
    var currentDirection by remember { mutableStateOf(SnakeDirection.UP) }
    var nextDirection by remember { mutableStateOf(SnakeDirection.UP) }

    // Food State
    var food by remember { mutableStateOf(SnakePoint(9, 6)) }
    var isGoldenFood by remember { mutableStateOf(value = false) }

    // Dynamic Game Speed (faster as score grows)
    val gameSpeedMs = remember(score) {
        (180 - (score * 2)).coerceAtLeast(80).toLong()
    }

    // Particle & Text FX lists
    val particles = remember { mutableStateListOf<SnakeParticle>() }
    val floatingTexts = remember { mutableStateListOf<SnakeFloatingText>() }

    // ----------------------------------------------------
    // ANIMATIONS
    // ----------------------------------------------------

    // 1. Infinite Pulse Animation for Food Scale & Glow
    val infiniteTransition = rememberInfiniteTransition(label = "snake_fx")
    val foodPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "food_pulse"
    )
    val gridGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "grid_pulse"
    )

    // 2. Head Rotation Animation based on Direction
    val targetRotation = when (currentDirection) {
        SnakeDirection.UP -> 0f
        SnakeDirection.RIGHT -> 90f
        SnakeDirection.DOWN -> 180f
        SnakeDirection.LEFT -> 270f
    }
    val animatedHeadRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(durationMillis = 150),
        label = "head_rotation"
    )

    // 3. Animated Score Counter
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 300),
        label = "score_anim"
    )

    /** Resets snake body, score, movement direction, particle lists, and spawns new food. */
    fun resetGame() {
        snake = listOf(
            SnakePoint(9, 12),
            SnakePoint(9, 13),
            SnakePoint(9, 14)
        )
        currentDirection = SnakeDirection.UP
        nextDirection = SnakeDirection.UP
        score = 0
        isGameOver = false
        particles.clear()
        floatingTexts.clear()

        /** Helper generating random un-occupied grid point for food. */
        fun generateFood(): SnakePoint {
            var newFood: SnakePoint
            do {
                newFood = SnakePoint(
                    Random.nextInt(0, GRID_COLUMNS),
                    Random.nextInt(0, GRID_ROWS)
                )
            } while (snake.contains(newFood))
            return newFood
        }
        food = generateFood()
        isGoldenFood = Random.nextFloat() < 0.2f
    }

    /** Spawns explosive particle burst when food is collected. */
    fun triggerFoodParticles(foodPos: SnakePoint, cellWidth: Float, cellHeight: Float, color: Color) {
        val centerX = (foodPos.x + 0.5f) * cellWidth
        val centerY = (foodPos.y + 0.5f) * cellHeight
        repeat(18) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = Random.nextFloat() * 8f + 3f
            particles.add(
                SnakeParticle(
                    x = centerX,
                    y = centerY,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    color = color,
                    alpha = 1f,
                    size = Random.nextFloat() * 10f + 4f,
                )
            )
        }
    }

    /** Spawns floating score text animation item. */
    fun triggerFloatingText(foodPos: SnakePoint, cellWidth: Float, cellHeight: Float, text: String, color: Color) {
        val centerX = (foodPos.x + 0.5f) * cellWidth
        val centerY = (foodPos.y + 0.5f) * cellHeight
        floatingTexts.add(
            SnakeFloatingText(
                text = text,
                x = centerX,
                y = centerY,
                alpha = 1f,
                color = color,
            )
        )
    }

    // Particle FX update coroutine loop
    LaunchedEffect(isPlaying) {
        while (true) {
            delay(16.milliseconds) // ~60 FPS update for particles
            val pIter = particles.iterator()
            while (pIter.hasNext()) {
                val p = pIter.next()
                p.x += p.vx
                p.y += p.vy
                p.alpha -= 0.04f
                p.size *= 0.95f
                if (p.alpha <= 0f) {
                    pIter.remove()
                }
            }

            val tIter = floatingTexts.iterator()
            while (tIter.hasNext()) {
                val t = tIter.next()
                t.y -= 2f
                t.alpha -= 0.03f
                if (t.alpha <= 0f) {
                    tIter.remove()
                }
            }
        }
    }

    // Main Game Loop
    LaunchedEffect(isPlaying, isGameOver) {
        if (!isPlaying || isGameOver) return@LaunchedEffect

        while (isPlaying && !isGameOver) {
            delay(gameSpeedMs.milliseconds)

            currentDirection = nextDirection
            val head = snake.first()
            val newHead = when (currentDirection) {
                SnakeDirection.UP -> SnakePoint(head.x, head.y - 1)
                SnakeDirection.DOWN -> SnakePoint(head.x, head.y + 1)
                SnakeDirection.LEFT -> SnakePoint(head.x - 1, head.y)
                SnakeDirection.RIGHT -> SnakePoint(head.x + 1, head.y)
            }

            // Check Wall Collision
            if (newHead.x !in 0 until GRID_COLUMNS || newHead.y !in 0 until GRID_ROWS) {
                isGameOver = true
                isPlaying = false
                if (score > highScore) {
                    highScore = score
                    GamePrefs.saveHighScore(context, GamePrefs.KEY_SNAKE_HIGH_SCORE, highScore)
                }
                break
            }

            // Check Self Collision
            if (snake.contains(newHead)) {
                isGameOver = true
                isPlaying = false
                if (score > highScore) {
                    highScore = score
                    GamePrefs.saveHighScore(context, GamePrefs.KEY_SNAKE_HIGH_SCORE, highScore)
                }
                break
            }

            // Move Snake
            val newSnake = mutableListOf(newHead)
            newSnake.addAll(snake)

            // Check Food Eaten
            if (newHead == food) {
                val pointsAdded = if (isGoldenFood) 25 else 10
                score += pointsAdded
                val foodColor = if (isGoldenFood) Color(0xFFFFD700) else Color(0xFFFF3D00)

                val cellW = 40f
                val cellH = 40f
                triggerFoodParticles(food, cellW, cellH, foodColor)
                triggerFloatingText(food, cellW, cellH, "+$pointsAdded", foodColor)

                // Generate new food
                var newFood: SnakePoint
                do {
                    newFood = SnakePoint(
                        Random.nextInt(0, GRID_COLUMNS),
                        Random.nextInt(0, GRID_ROWS)
                    )
                } while (newSnake.contains(newFood))
                food = newFood
                isGoldenFood = Random.nextFloat() < 0.2f
            } else {
                newSnake.removeAt(newSnake.size - 1)
            }

            snake = newSnake
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header / Score Bar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SCORE",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = animatedScore.toString(),
                        color = Color(0xFF00E5FF),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = "SURFACE SNAKE",
                    color = Color(0xFF38BDF8),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "HIGH SCORE",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = highScore.toString(),
                        color = Color(0xFFFFD700),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Main SurfaceView Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                .background(Color(0xFF020617))
        ) {
            AndroidView(
                factory = { context ->
                    SnakeGameSurfaceView(context) { dir ->
                        if (isPlaying) {
                            when (dir) {
                                SnakeDirection.UP -> if (currentDirection != SnakeDirection.DOWN) nextDirection = SnakeDirection.UP
                                SnakeDirection.DOWN -> if (currentDirection != SnakeDirection.UP) nextDirection = SnakeDirection.DOWN
                                SnakeDirection.LEFT -> if (currentDirection != SnakeDirection.RIGHT) nextDirection = SnakeDirection.LEFT
                                SnakeDirection.RIGHT -> if (currentDirection != SnakeDirection.LEFT) nextDirection = SnakeDirection.RIGHT
                            }
                        }
                    }
                },
                update = { surfaceView ->
                    surfaceView.updateRenderState(
                        snake = snake,
                        food = food,
                        isGoldenFood = isGoldenFood,
                        animatedRotation = animatedHeadRotation,
                        pulseScale = foodPulseScale,
                        gridGlowAlpha = gridGlowAlpha,
                        particles = particles.toList(),
                        floatingTexts = floatingTexts.toList()
                    )
                },
                modifier = Modifier.fillMaxSize()
            )

            // Start Game Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = !isPlaying && !isGameOver,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xEE1E293B)),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🐍 SURFACE SNAKE",
                            color = Color(0xFF00E5FF),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Powered by SurfaceView hardware thread!",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                resetGame()
                                isPlaying = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Start",
                                tint = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "START GAME",
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            // Game Over Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = isGameOver,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xEE1E293B)),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "GAME OVER",
                            color = Color(0xFFFF3D00),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Final Score: $score",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                resetGame()
                                isPlaying = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3D00)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Play Again",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PLAY AGAIN",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // D-Pad Touch Controls
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // UP Button
            IconButton(
                onClick = {
                    if (isPlaying && currentDirection != SnakeDirection.DOWN) {
                        nextDirection = SnakeDirection.UP
                    }
                },
                modifier = Modifier
                    .size(52.dp)
                    .background(Color(0xFF1E293B), CircleShape)
                    .border(1.5.dp, Color(0xFF38BDF8), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Up",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(32.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT Button
                IconButton(
                    onClick = {
                        if (isPlaying && currentDirection != SnakeDirection.RIGHT) {
                            nextDirection = SnakeDirection.LEFT
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color(0xFF1E293B), CircleShape)
                        .border(1.5.dp, Color(0xFF38BDF8), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Left",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(48.dp))

                // RIGHT Button
                IconButton(
                    onClick = {
                        if (isPlaying && currentDirection != SnakeDirection.LEFT) {
                            nextDirection = SnakeDirection.RIGHT
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color(0xFF1E293B), CircleShape)
                        .border(1.5.dp, Color(0xFF38BDF8), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Right",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            // DOWN Button
            IconButton(
                onClick = {
                    if (isPlaying && currentDirection != SnakeDirection.UP) {
                        nextDirection = SnakeDirection.DOWN
                    }
                },
                modifier = Modifier
                    .size(52.dp)
                    .background(Color(0xFF1E293B), CircleShape)
                    .border(1.5.dp, Color(0xFF38BDF8), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Down",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}
