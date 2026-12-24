package com.freebuff.trafficflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted

private fun pingLabel(ms: Long?): String = when {
    ms == null -> "Нет ответа"
    ms <= 60L -> "Отличный"
    ms <= 150L -> "Нормальный"
    else -> "Высокий"
}

/**
 * Live ping counter: measures the network every few seconds and shows a small sparkline.
 */
@Composable
fun PingCard(
    pingMs: Long?,
    pingHistory: List<Long>,
    modifier: Modifier = Modifier
) {
    val accent = pingColor(pingMs)
    val transition = rememberInfiniteTransition(label = "pingDot")
    val dotAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pingDotAlpha"
    )

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Пинг",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain
                )
                Text(
                    text = "Задержка сети прямо сейчас",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextMuted
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = pingMs?.let { "$it" } ?: "—",
                        style = NumberStyle.copy(fontSize = 30.sp),
                        color = TextMain
                    )
                    if (pingMs != null) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "мс",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = TextMuted,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = dotAlpha))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = pingLabel(pingMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = accent
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            PingSparkline(
                values = pingHistory,
                color = accent,
                modifier = Modifier
                    .width(110.dp)
                    .height(64.dp)
            )
        }
    }
}

@Composable
private fun PingSparkline(
    values: List<Long>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
        val maxValue = values.maxOrNull()?.coerceAtLeast(20L)?.toFloat() ?: 20f
        val stepX = if (values.size > 1) size.width / (values.size - 1) else 0f
        val path = Path()
        val fill = Path()
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value.toFloat() / maxValue).coerceIn(0f, 1f) * (size.height - 8f) - 4f
            if (index == 0) {
                path.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo((values.size - 1) * stepX, size.height)
        fill.close()
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
        )
        val lastX = (values.size - 1) * stepX
        val lastY = size.height - (values.last().toFloat() / maxValue).coerceIn(0f, 1f) * (size.height - 8f) - 4f
        drawCircle(
            color = color,
            radius = 4.5f,
            center = Offset(lastX, lastY)
        )
        drawCircle(
            color = color.copy(alpha = 0.25f),
            radius = 9f,
            center = Offset(lastX, lastY)
        )
    }
}
