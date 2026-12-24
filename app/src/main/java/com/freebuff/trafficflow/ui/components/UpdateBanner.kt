package com.freebuff.trafficflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.data.UpdateInfo
import com.freebuff.trafficflow.ui.theme.Amber
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.Hot
import com.freebuff.trafficflow.ui.theme.Ink
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.Sky
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.theme.Violet

/**
 * Drops down from the top of the screen when a newer GitHub release exists.
 */
@Composable
fun UpdateBanner(
    update: UpdateInfo?,
    modifier: Modifier = Modifier,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = update != null,
        enter = slideInVertically(
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            initialOffsetY = { fullHeight -> -fullHeight }
        ) + fadeIn(tween(durationMillis = 360)) + scaleIn(
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            initialScale = 0.92f
        ),
        exit = slideOutVertically(
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
            targetOffsetY = { fullHeight -> -fullHeight }
        ) + fadeOut(tween(durationMillis = 240)) + scaleOut(
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
            targetScale = 0.94f
        ),
        modifier = modifier
    ) {
        val info = update ?: return@AnimatedVisibility
        val transition = rememberInfiniteTransition(label = "updateGlow")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "updatePhase"
        )
        val pulse by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "updatePulse"
        )

        val glowColors = listOf(Cyan, Sky, Violet, Amber, Cyan)
        val borderBrush = Brush.linearGradient(
            colors = glowColors,
            start = Offset(phase * 900f, 0f),
            end = Offset(phase * 900f + 500f, 420f)
        )
        val shape = RoundedCornerShape(24.dp)
        val notes = info.notes.lineSequence()
            .map { it.trim().trimStart('*', '-', '#', ' ') }
            .filter { it.isNotBlank() && !it.startsWith("Full Changelog", ignoreCase = true) }
            .take(3)
            .toList()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF162040), Color(0xFF0B1226)))
                )
                .border(width = 1.5.dp, brush = borderBrush, shape = shape)
                .padding(16.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .scale(pulse)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Cyan, Violet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "↑",
                            style = NumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                            color = Ink
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ДОСТУПНО ОБНОВЛЕНИЕ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 1.4.sp
                            ),
                            color = Cyan
                        )
                        Text(
                            text = "Traffic Flow ${info.version}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "✕",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextMuted
                        )
                    }
                }

                if (notes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column {
                        notes.forEach { line ->
                            Row(
                                modifier = Modifier.padding(bottom = 4.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Amber)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Cyan, Sky, Violet)))
                            .clickable { onUpdate() }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Обновить",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Ink
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                            .clickable { onDismiss() }
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Позже",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

/** Colour of the ping value: green for a fast answer, amber for a slow one, red for a bad one. */
fun pingColor(ms: Long?): Color = when {
    ms == null -> Hot
    ms <= 60L -> Color(0xFF5CFFA6)
    ms <= 150L -> Amber
    else -> Hot
}
