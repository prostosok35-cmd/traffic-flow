package com.freebuff.trafficflow.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.data.SpeedTier
import com.freebuff.trafficflow.ui.formatSpeed
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.rememberTierColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin

private const val StartAngle = 140f
private const val SweepAngle = 260f

fun speedFraction(mbps: Float): Float {
    if (mbps <= 0.01f) return 0f
    val scaled = log10(1.0 + mbps.toDouble()) / log10(1.0 + 200.0)
    return scaled.toFloat().coerceIn(0f, 1f)
}

@Composable
fun SpeedGauge(
    mbps: Float,
    rxMbps: Float,
    txMbps: Float,
    tier: SpeedTier,
    modifier: Modifier = Modifier
) {
    val colors = rememberTierColors(tier)
    val animatedFraction by animateFloatAsState(
        targetValue = speedFraction(mbps),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "gauge"
    )
    val transition = rememberInfiniteTransition(label = "gaugePulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.075f
            val inset = stroke * 2.1f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = arcSize.minDimension / 2f

            // Soft halo behind the arc.
            drawArc(
                brush = Brush.sweepGradient(colors),
                startAngle = StartAngle,
                sweepAngle = SweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke * 2.8f, cap = StrokeCap.Round),
                alpha = 0.10f
            )
            drawArc(
                color = Color.White.copy(alpha = 0.06f),
                startAngle = StartAngle,
                sweepAngle = SweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Glow layer of the active arc.
            if (animatedFraction > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(colors),
                    startAngle = StartAngle,
                    sweepAngle = SweepAngle * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke * 2f, cap = StrokeCap.Round),
                    alpha = 0.22f
                )
                drawArc(
                    brush = Brush.sweepGradient(colors),
                    startAngle = StartAngle,
                    sweepAngle = SweepAngle * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            // Tick marks.
            val tickOuter = radius - stroke * 1.55f
            val tickInner = tickOuter - stroke * 0.42f
            for (index in 0..26) {
                val angle = (StartAngle + SweepAngle * index / 26f) * PI.toFloat() / 180f
                val lit = index / 26f <= animatedFraction
                val tickColor = if (lit) colors.last().copy(alpha = 0.9f)
                else Color.White.copy(alpha = 0.13f)
                drawLine(
                    color = tickColor,
                    start = Offset(center.x + cos(angle) * tickInner, center.y + sin(angle) * tickInner),
                    end = Offset(center.x + cos(angle) * tickOuter, center.y + sin(angle) * tickOuter),
                    strokeWidth = if (index % 3 == 0) 3.2f else 1.6f,
                    cap = StrokeCap.Round
                )
            }

            // Moving particles on the arc.
            if (animatedFraction > 0.02f) {
                val count = 9
                for (index in 0 until count) {
                    val position = ((pulse + index.toFloat() / count) % 1f) * animatedFraction
                    val angle = (StartAngle + SweepAngle * position) * PI.toFloat() / 180f
                    val point = Offset(
                        center.x + cos(angle) * radius,
                        center.y + sin(angle) * radius
                    )
                    drawCircle(
                        color = colors.last().copy(alpha = 0.75f),
                        radius = stroke * 0.34f,
                        center = point
                    )
                }
            }

            // Head of the arc with glow.
            val headAngle = (StartAngle + SweepAngle * animatedFraction) * PI.toFloat() / 180f
            val head = Offset(
                center.x + cos(headAngle) * radius,
                center.y + sin(headAngle) * radius
            )
            drawCircle(color = colors.last().copy(alpha = 0.16f), radius = stroke * 1.9f, center = head)
            drawCircle(color = colors.last().copy(alpha = 0.35f), radius = stroke * 1.1f, center = head)
            drawCircle(color = Color.White, radius = stroke * 0.42f, center = head)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Crossfade(
                targetState = tier.title.uppercase(),
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                label = "tierTitle"
            ) { title ->
                Text(
                    text = title,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = colors.last(),
                    textAlign = TextAlign.Center
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatSpeed(mbps),
                    style = NumberStyle.copy(fontSize = 56.sp),
                    color = TextMain
                )
                Text(
                    text = "Мбит/с",
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 6.dp, bottom = 12.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MiniStat(label = "↓ ВХОД", value = formatSpeed(rxMbps), color = colors.first())
                MiniStat(label = "↑ ИСХОД", value = formatSpeed(txMbps), color = colors.last())
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = NumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = TextMain
        )
        Text(
            text = label,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = color
        )
    }
}

@Composable
fun LiveDot(active: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "liveDot")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveDotAlpha"
    )
    Canvas(modifier = modifier.size(8.dp)) {
        val alpha = if (active) pulse else 0.35f
        val color = if (active) Color(0xFF5CFFA6) else TextMuted.copy(alpha = 0.6f)
        drawCircle(color = color.copy(alpha = alpha * 0.28f), radius = size.minDimension / 2f)
        drawCircle(color = color.copy(alpha = alpha), radius = size.minDimension / 4f)
    }
}
