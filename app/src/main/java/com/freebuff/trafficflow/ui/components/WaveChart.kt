package com.freebuff.trafficflow.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun WaveChart(
    history: List<Float>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val values = if (history.isEmpty()) listOf(0f) else history
        val max = maxOf(values.maxOrNull() ?: 0f, 0.5f)
        val count = values.size
        val stepX = if (count > 1) size.width / (count - 1) else size.width

        fun pointAt(index: Int): Offset {
            val normalized = (values[index] / max).coerceIn(0f, 1f)
            return Offset(
                x = stepX * index,
                y = size.height - size.height * 0.08f - normalized * size.height * 0.82f
            )
        }

        for (line in 1..3) {
            val y = size.height * line / 4f
            drawLine(
                color = Color.White.copy(alpha = 0.05f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
        }

        val line = Path()
        line.moveTo(pointAt(0).x, pointAt(0).y)
        for (index in 1 until count) {
            val previous = pointAt(index - 1)
            val current = pointAt(index)
            val middleX = (previous.x + current.x) / 2f
            line.cubicTo(middleX, previous.y, middleX, current.y, current.x, current.y)
        }

        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(colors.last().copy(alpha = 0.38f), colors.first().copy(alpha = 0.02f))
            )
        )
        drawPath(
            path = line,
            brush = Brush.horizontalGradient(colors),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )

        val head = pointAt(count - 1)
        drawCircle(color = colors.last().copy(alpha = 0.22f), radius = 14f, center = head)
        drawCircle(color = colors.last().copy(alpha = 0.5f), radius = 7f, center = head)
        drawCircle(color = Color.White, radius = 3.5f, center = head)

        // Travelling shimmer along the line.
        val shimmerX = size.width * phase
        drawLine(
            color = colors.last().copy(alpha = 0.18f),
            start = Offset(shimmerX, 0f),
            end = Offset(shimmerX, size.height),
            strokeWidth = 2f
        )
    }
}
