package com.example.flappyclone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FlappyTapGame()
                }
            }
        }
    }
}

private data class Pipe(
    val x: Float,
    val gapTop: Float,
    val gapHeight: Float,
    val scored: Boolean = false
)

@Composable
fun FlappyTapGame() {
    var screenWidth by remember { mutableFloatStateOf(0f) }
    var screenHeight by remember { mutableFloatStateOf(0f) }

    var birdY by remember { mutableFloatStateOf(400f) }
    var birdVelocity by remember { mutableFloatStateOf(0f) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    var gameState by remember { mutableStateOf("READY") } // READY, PLAYING, GAME_OVER

    val pipes = remember { mutableStateListOf<Pipe>() }

    val birdRadius = 36f
    val pipeWidth = 150f
    val pipeGap = 420f
    val gravity = 2400f
    val jumpVelocity = -850f
    val pipeSpeed = 480f

    fun resetGame() {
        birdY = if (screenHeight > 0f) screenHeight / 2f else 500f
        birdVelocity = 0f
        score = 0
        pipes.clear()
        gameState = "READY"
    }

    fun flap() {
        when (gameState) {
            "READY" -> {
                gameState = "PLAYING"
                birdVelocity = jumpVelocity
            }
            "PLAYING" -> {
                birdVelocity = jumpVelocity
            }
        }
    }

    LaunchedEffect(gameState, screenWidth, screenHeight) {
        if (gameState != "PLAYING" || screenWidth <= 0f || screenHeight <= 0f) return@LaunchedEffect

        var lastFrameTime = withFrameNanos { it }
        val birdX = screenWidth * 0.28f

        if (pipes.isEmpty()) {
            val initialGapTop = Random.nextFloat() * (screenHeight - pipeGap - 300f) + 150f
            pipes.add(Pipe(x = screenWidth + 200f, gapTop = initialGapTop, gapHeight = pipeGap))
        }

        while (gameState == "PLAYING") {
            val currentTime = withFrameNanos { it }
            val dt = ((currentTime - lastFrameTime) / 1_000_000_000f).coerceAtMost(0.05f)
            lastFrameTime = currentTime

            birdVelocity += gravity * dt
            birdY += birdVelocity * dt

            if (birdY - birdRadius < 0f || birdY + birdRadius > screenHeight) {
                gameState = "GAME_OVER"
                if (score > bestScore) bestScore = score
                break
            }

            if (pipes.isEmpty() || pipes.last().x < screenWidth - 620f) {
                val minTop = 140f
                val maxTop = (screenHeight - pipeGap - 140f).coerceAtLeast(minTop + 50f)
                val gapTop = Random.nextFloat() * (maxTop - minTop) + minTop
                pipes.add(Pipe(x = screenWidth + 100f, gapTop = gapTop, gapHeight = pipeGap))
            }

            for (i in pipes.indices.reversed()) {
                val pipe = pipes[i]
                val nextX = pipe.x - pipeSpeed * dt
                var scored = pipe.scored

                if (!scored && nextX + pipeWidth < birdX) {
                    scored = true
                    score += 1
                    if (score > bestScore) bestScore = score
                }

                val withinPipeX = birdX + birdRadius > nextX && birdX - birdRadius < nextX + pipeWidth
                val hitsTopPipe = birdY - birdRadius < pipe.gapTop
                val hitsBottomPipe = birdY + birdRadius > pipe.gapTop + pipe.gapHeight

                if (withinPipeX && (hitsTopPipe || hitsBottomPipe)) {
                    gameState = "GAME_OVER"
                    break
                }

                if (nextX + pipeWidth < 0f) {
                    pipes.removeAt(i)
                } else {
                    pipes[i] = pipe.copy(x = nextX, scored = scored)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                screenWidth = size.width.toFloat()
                screenHeight = size.height.toFloat()
                if (gameState == "READY") {
                    birdY = screenHeight / 2f
                }
            }
            .pointerInput(gameState) {
                detectTapGestures {
                    if (gameState != "GAME_OVER") {
                        flap()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Sky background
            drawRect(color = Color(0xFF70C5CE), size = size)

            // Pipes
            for (pipe in pipes) {
                drawRect(
                    color = Color(0xFF2E8B57),
                    topLeft = Offset(pipe.x, 0f),
                    size = Size(pipeWidth, pipe.gapTop)
                )
                drawRect(
                    color = Color(0xFF2E8B57),
                    topLeft = Offset(pipe.x, pipe.gapTop + pipe.gapHeight),
                    size = Size(pipeWidth, size.height - (pipe.gapTop + pipe.gapHeight))
                )
            }

            // Ground strip
            drawRect(
                color = Color(0xFFDED895),
                topLeft = Offset(0f, size.height - 40f),
                size = Size(size.width, 40f)
            )

            // Bird
            val birdX = size.width * 0.28f
            drawCircle(
                color = Color(0xFFFFD700),
                radius = birdRadius,
                center = Offset(birdX, birdY)
            )
            // Bird eye
            drawCircle(
                color = Color.Black,
                radius = 6f,
                center = Offset(birdX + 14f, birdY - 10f)
            )
        }

        // Score HUD
        Text(
            text = "$score",
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
        )

        if (gameState == "READY") {
            Text(
                text = "Tap to Flap",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (gameState == "GAME_OVER") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = "Game Over",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Score: $score  |  Best: $bestScore",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { resetGame() }) {
                    Text(text = "Play Again", fontSize = 18.sp)
                }
            }
        }
    }
}
