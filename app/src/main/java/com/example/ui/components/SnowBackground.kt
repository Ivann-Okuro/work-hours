package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.sin
import kotlin.random.Random

private data class Snowflake(val x: Float, val y: Float, val speed: Float, val radius: Float, val phase: Float)

@Composable
fun SnowBackground(modifier: Modifier = Modifier) {
    val flakes = remember {
        val random = Random(2026)
        List(52) { Snowflake(random.nextFloat(), random.nextFloat(), 14 + random.nextFloat() * 22, 1 + random.nextFloat() * 1.8f, random.nextFloat() * 6.28f) }
    }
    var seconds by remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = LocalInspectionMode.current
    val snowColor = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color.White else Color(0xFF739CB5)
    LaunchedEffect(lifecycle, preview) {
        if (!preview) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var previous = 0L
            while (true) withFrameNanos { frame ->
                if (previous != 0L) seconds = (seconds + (frame - previous) / 1_000_000_000f) % 3600f
                previous = frame
            }
        }
    }
    Canvas(modifier) {
        flakes.forEach { flake ->
            val x = flake.x * size.width + sin(seconds * 0.5f + flake.phase) * 14.dp.toPx()
            val y = (flake.y * size.height + seconds * flake.speed * density) % (size.height + 12.dp.toPx()) - 6.dp.toPx()
            drawCircle(snowColor.copy(alpha = 0.6f), flake.radius.dp.toPx(), Offset(x, y))
        }
    }
}
