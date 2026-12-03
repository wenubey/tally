package com.wenubey.tally.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Piece(
    val startX: Float, // fraction of width
    val delay: Float, // seconds before it appears
    val speed: Float, // fraction of height per second
    val sway: Float, // horizontal wobble, fraction of width
    val swayRate: Float,
    val spin: Float, // degrees per second
    val color: Color,
    val width: Float, // dp
    val height: Float, // dp
)

/**
 * A short burst of falling confetti, drawn on a single Canvas. Plays once for [durationSeconds];
 * renders nothing when the system has animations turned off.
 */
@Composable
fun ConfettiBurst(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    pieceCount: Int = 140,
    durationSeconds: Float = 3.5f,
) {
    if (LocalReducedMotion.current) return
    val pieces = remember(colors) {
        val random = Random(42)
        List(pieceCount) {
            Piece(
                startX = random.nextFloat(),
                delay = random.nextFloat() * 0.9f,
                speed = 0.35f + random.nextFloat() * 0.45f,
                sway = 0.01f + random.nextFloat() * 0.04f,
                swayRate = 2f + random.nextFloat() * 4f,
                spin = 90f + random.nextFloat() * 360f,
                color = colors[random.nextInt(colors.size)],
                width = 5f + random.nextFloat() * 4f,
                height = 8f + random.nextFloat() * 6f,
            )
        }
    }
    var elapsedNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        val end = (durationSeconds * 1_000_000_000L).toLong()
        while (elapsedNanos < end) {
            withFrameNanos { now -> elapsedNanos = now - start }
        }
    }
    Canvas(modifier) {
        val t = elapsedNanos / 1_000_000_000f
        if (t >= durationSeconds) return@Canvas
        // Fade everything out over the last half second.
        val fade = ((durationSeconds - t) / 0.5f).coerceIn(0f, 1f)
        pieces.forEach { p ->
            val life = t - p.delay
            if (life < 0f) return@forEach
            val w = p.width.dp.toPx()
            val h = p.height.dp.toPx()
            val y = -h + life * p.speed * size.height
            if (y - h > size.height) return@forEach
            val x = (p.startX + sin(life * p.swayRate) * p.sway) * size.width
            val tumble = cos(life * p.swayRate).let { if (it < 0) -it else it }.coerceAtLeast(0.2f)
            rotate(degrees = life * p.spin, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = p.color.alpha * fade),
                    topLeft = Offset(x - w / 2, y - h * tumble / 2),
                    size = Size(w, h * tumble),
                )
            }
        }
    }
}
