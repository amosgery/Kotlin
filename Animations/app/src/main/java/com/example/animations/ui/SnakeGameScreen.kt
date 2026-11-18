package com.example.animations.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Grid configuration
private const val GRID_COLUMNS = 18
private const val GRID_ROWS = 24

private data class SnakePoint(val x: Int, val y: Int)

private enum class SnakeDirection {
    UP, DOWN, LEFT, RIGHT
}

private data class SnakeParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var alpha: Float,
    var size: Float
)

private data class SnakeFloatingText(
    val text: String,
    var x: Float,
    var y: Float,
    var alpha: Float,
    val color: Color
)

@Composable
fun SnakeGameScreen(modifier: Modifier = Modifier) {
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }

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
    var isGoldenFood by remember { mutableStateOf(false) }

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

    // Reset Game Function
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

        // Generate initial food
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

    // Spawn Particles on eating food
    fun triggerFoodParticles(foodPos: SnakePoint, cellWidth: Float, cellHeight: Float, color: Color) {
        val centerX = (foodPos.x + 0.5f) * cellWidth
        val centerY = (foodPos.y + 0.5f) * cellHeight
        for (i in 0 until 18) {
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
                    size = Random.nextFloat() * 10f + 4f
                )
            )
        }
    }

    // Spawn Floating Score Text FX
    fun triggerFloatingText(foodPos: SnakePoint, cellWidth: Float, cellHeight: Float, text: String, color: Color) {
        val centerX = (foodPos.x + 0.5f) * cellWidth
        val centerY = (foodPos.y + 0.5f) * cellHeight
        floatingTexts.add(
            SnakeFloatingText(
                text = text,
                x = centerX,
                y = centerY,
                alpha = 1f,
                color = color
            )
        )
    }

    // Particle FX update coroutine loop
    LaunchedEffect(isPlaying) {
        while (true) {
            delay(16) // ~60 FPS update for particles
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
            delay(gameSpeedMs)

            currentDirection = nextDirection
            val head = snake.first()
            val newHead = when (currentDirection) {
                SnakeDirection.UP -> SnakePoint(head.x, head.y - 1)
                SnakeDirection.DOWN -> SnakePoint(head.x, head.y + 1)
                SnakeDirection.LEFT -> SnakePoint(head.x - 1, head.y)
                SnakeDirection.RIGHT -> SnakePoint(head.x + 1, head.y)
            }

            // Check Wall Collision
            if (newHead.x < 0 || newHead.x >= GRID_COLUMNS || newHead.y < 0 || newHead.y >= GRID_ROWS) {
                isGameOver = true
                isPlaying = false
                if (score > highScore) highScore = score
                break
            }

            // Check Self Collision
            if (snake.contains(newHead)) {
                isGameOver = true
                isPlaying = false
                if (score > highScore) highScore = score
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

                // We will calculate cell size dynamically during render or estimate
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
                        text = "$animatedScore",
                        color = Color(0xFF00E5FF),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = "NEON SNAKE",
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
                        text = "$highScore",
                        color = Color(0xFFFFD700),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Main Game Canvas & Overlay Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                .background(Color(0xFF020617))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isPlaying) {
                        if (!isPlaying) return@pointerInput
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val (dx, dy) = dragAmount
                            if (abs(dx) > abs(dy)) {
                                if (dx > 10 && currentDirection != SnakeDirection.LEFT) {
                                    nextDirection = SnakeDirection.RIGHT
                                } else if (dx < -10 && currentDirection != SnakeDirection.RIGHT) {
                                    nextDirection = SnakeDirection.LEFT
                                }
                            } else {
                                if (dy > 10 && currentDirection != SnakeDirection.UP) {
                                    nextDirection = SnakeDirection.DOWN
                                } else if (dy < -10 && currentDirection != SnakeDirection.DOWN) {
                                    nextDirection = SnakeDirection.UP
                                }
                            }
                        }
                    }
            ) {
                val cellWidth = size.width / GRID_COLUMNS
                val cellHeight = size.height / GRID_ROWS

                // 1. Draw Grid Lines with pulsing alpha
                val gridColor = Color(0xFF1E293B).copy(alpha = gridGlowAlpha)
                for (col in 0..GRID_COLUMNS) {
                    val x = col * cellWidth
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                }
                for (row in 0..GRID_ROWS) {
                    val y = row * cellHeight
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }

                // 2. Draw Food with Pulsing Glow & Scale
                val foodCenterX = (food.x + 0.5f) * cellWidth
                val foodCenterY = (food.y + 0.5f) * cellHeight
                val baseFoodRadius = (cellWidth.coerceAtMost(cellHeight) / 2.2f) * foodPulseScale
                val foodColor = if (isGoldenFood) Color(0xFFFFD700) else Color(0xFFFF3D00)
                val foodGlowColor = if (isGoldenFood) Color(0x66FFD700) else Color(0x66FF3D00)

                // Food Outer Glow Ring
                drawCircle(
                    color = foodGlowColor,
                    radius = baseFoodRadius * 1.5f,
                    center = Offset(foodCenterX, foodCenterY)
                )

                // Food Main Body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, foodColor),
                        center = Offset(foodCenterX - baseFoodRadius * 0.3f, foodCenterY - baseFoodRadius * 0.3f),
                        radius = baseFoodRadius
                    ),
                    radius = baseFoodRadius,
                    center = Offset(foodCenterX, foodCenterY)
                )

                // 3. Draw Snake Body & Head
                val bodyGradientColors = listOf(Color(0xFF00E5FF), Color(0xFF3B82F6), Color(0xFF1D4ED8))
                val snakeSize = snake.size

                snake.forEachIndexed { index, point ->
                    val px = point.x * cellWidth
                    val py = point.y * cellHeight

                    if (index == 0) {
                        // Draw Head with Rotation
                        val headCenterX = px + cellWidth / 2f
                        val headCenterY = py + cellHeight / 2f

                        rotate(degrees = animatedHeadRotation, pivot = Offset(headCenterX, headCenterY)) {
                            // Head Base Capsule / Rounded Box
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF22D3EE), Color(0xFF0284C7))
                                ),
                                topLeft = Offset(px + 2f, py + 2f),
                                size = Size(cellWidth - 4f, cellHeight - 4f),
                                cornerRadius = CornerRadius(cellWidth / 3f, cellHeight / 3f)
                            )

                            // Snake Head Glowing Eyes
                            val eyeRadius = cellWidth * 0.12f
                            val eyeY = py + cellHeight * 0.28f

                            // Left Eye
                            drawCircle(
                                color = Color.White,
                                radius = eyeRadius,
                                center = Offset(px + cellWidth * 0.3f, eyeY)
                            )
                            drawCircle(
                                color = Color(0xFF0F172A),
                                radius = eyeRadius * 0.5f,
                                center = Offset(px + cellWidth * 0.3f, eyeY - 1f)
                            )

                            // Right Eye
                            drawCircle(
                                color = Color.White,
                                radius = eyeRadius,
                                center = Offset(px + cellWidth * 0.7f, eyeY)
                            )
                            drawCircle(
                                color = Color(0xFF0F172A),
                                radius = eyeRadius * 0.5f,
                                center = Offset(px + cellWidth * 0.7f, eyeY - 1f)
                            )
                        }
                    } else {
                        // Body Segment (fades slightly towards tail)
                        val fraction = 1f - (index.toFloat() / snakeSize * 0.5f)
                        val segmentColor = Color(
                            red = 0.0f,
                            green = 0.85f * fraction,
                            blue = 1.0f,
                            alpha = 1.0f
                        )

                        val inset = (index.toFloat() / snakeSize * 2f).coerceAtMost(cellWidth / 4f)
                        drawRoundRect(
                            color = segmentColor,
                            topLeft = Offset(px + 2f + inset, py + 2f + inset),
                            size = Size(cellWidth - 4f - inset * 2, cellHeight - 4f - inset * 2),
                            cornerRadius = CornerRadius(cellWidth / 4f, cellHeight / 4f)
                        )
                    }
                }

                // 4. Draw Particle Effects
                particles.forEach { p ->
                    drawCircle(
                        color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                        radius = p.size,
                        center = Offset(p.x, p.y)
                    )
                }
            }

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
                            text = "🐍 NEON SNAKE",
                            color = Color(0xFF00E5FF),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Swipe canvas or use D-Pad to move!",
                            color = Color(0xFF94A3B8),
                            fontSize = 14.sp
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
                        imageVector = Icons.Default.KeyboardArrowLeft,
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
                        imageVector = Icons.Default.KeyboardArrowRight,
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
