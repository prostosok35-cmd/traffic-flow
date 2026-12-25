package com.freebuff.trafficflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.data.DownloadPhase
import com.freebuff.trafficflow.data.DownloadState
import com.freebuff.trafficflow.ui.formatBytes
import com.freebuff.trafficflow.ui.theme.Amber
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.Hot
import com.freebuff.trafficflow.ui.theme.Ink
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.Sky
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.theme.Violet
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen panel with a live animated gauge for the in-app update download.
 * No plain progress bar: rotating rings, glowing core and a real speed readout.
 */
@Composable
fun DownloadOverlay(
    download: DownloadState,
    onInstall: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    if (download.phase == DownloadPhase.IDLE) return

    val transition = rememberInfiniteTransition(label = "download")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (download.phase == DownloadPhase.DOWNLOADING) 2200 else 5200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "downloadPhase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "downloadPulse"
    )
    val progress by animateFloatAsState(
        targetValue = download.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "downloadProgress"
    )

    val done = download.phase == DownloadPhase.DONE
    val error = download.phase == DownloadPhase.ERROR
    val accent = when {
        done -> Color(0xFF5CFFA6)
        error -> Hot
        else -> Cyan
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.88f))
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(30.dp)
        val borderBrush = Brush.linearGradient(
            colors = if (done) listOf(Color(0xFF5CFFA6), Cyan, Sky)
            else if (error) listOf(Hot, Amber, Hot)
            else listOf(Cyan, Sky, Violet, Amber, Cyan),
            start = Offset(phase * 900f, 0f),
            end = Offset(phase * 900f + 520f, 480f)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF141D3A), Color(0xFF0A0F20))))
                .border(1.5.dp, borderBrush, shape)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when {
                    done -> "ОБНОВЛЕНИЕ ЗАГРУЖЕНО"
                    error -> "ЗАГРУЗКА ПРЕРВАЛАСЬ"
                    else -> "СКАЧИВАНИЕ ОБНОВЛЕНИЯ"
                },
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp, fontSize = 10.sp),
                color = accent
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Traffic Flow ${download.version}",
                style = MaterialTheme.typography.headlineSmall,
                color = TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .size(208.dp)
                    .scale(if (download.phase == DownloadPhase.DOWNLOADING) pulse else 1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.40f
                    val stroke = size.minDimension * 0.045f

                    // Soft glow behind the gauge.
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.5f
                        ),
                        radius = size.minDimension * 0.5f,
                        center = center
                    )

                    // Track.
                    drawCircle(
                        color = Color.White.copy(alpha = 0.07f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Rotating comet trail around the gauge.
                    val rotation = phase * 360f
                    val trailColors = if (done) listOf(Color(0xFF5CFFA6), Cyan)
                    else if (error) listOf(Hot, Amber)
                    else listOf(Cyan, Violet, Amber)
                    for (index in 0 until 3) {
                        val start = rotation + index * 120f
                        drawArc(
                            brush = Brush.sweepGradient(trailColors, center = center),
                            startAngle = start,
                            sweepAngle = 58f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius * 1.16f, center.y - radius * 1.16f),
                            size = Size(radius * 2.32f, radius * 2.32f),
                            style = Stroke(width = stroke * 0.55f, cap = StrokeCap.Round),
                            alpha = if (done || error) 0.35f else 0.5f
                        )
                    }

                    // Progress arc with a glowing under-layer.
                    val sweep = 360f * (if (done) 1f else progress)
                    if (sweep > 0.6f) {
                        val topLeft = Offset(center.x - radius, center.y - radius)
                        val arcSize = Size(radius * 2f, radius * 2f)
                        val arcBrush = Brush.sweepGradient(
                            colors = if (error) listOf(Hot, Amber, Hot)
                            else listOf(Cyan, Sky, Violet, Amber, Cyan),
                            center = center
                        )
                        drawArc(
                            brush = arcBrush,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = arcSize,
                            style = Stroke(width = stroke * 1.9f, cap = StrokeCap.Round),
                            alpha = 0.22f
                        )
                        drawArc(
                            brush = arcBrush,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        // Bright bead at the head of the arc.
                        if (!done) {
                            val angle = Math.toRadians((-90f + sweep).toDouble())
                            val head = Offset(
                                center.x + (radius * cos(angle)).toFloat(),
                                center.y + (radius * sin(angle)).toFloat()
                            )
                            drawCircle(color = Color.White, radius = stroke * 0.42f, center = head)
                            drawCircle(color = accent.copy(alpha = 0.35f), radius = stroke * 1.1f, center = head)
                        }
                    }

                    // Pulsing core.
                    val coreRadius = radius * 0.62f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.20f), accent.copy(alpha = 0.04f)),
                            center = center,
                            radius = coreRadius
                        ),
                        radius = coreRadius,
                        center = center
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.28f + 0.18f * phase),
                        radius = coreRadius * 0.92f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        done -> Text(
                            text = "✓",
                            style = NumberStyle.copy(fontSize = 54.sp),
                            color = Color(0xFF5CFFA6)
                        )
                        error -> Text(
                            text = "!",
                            style = NumberStyle.copy(fontSize = 54.sp),
                            color = Hot
                        )
                        else -> {
                            Text(
                                text = "${(progress * 100f).toInt()}%",
                                style = NumberStyle.copy(fontSize = 44.sp),
                                color = TextMain
                            )
                            Text(
                                text = "ГОТОВО",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.4.sp),
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Live chips: speed, received size, total size.
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                MeterChip(
                    label = "СКОРОСТЬ",
                    value = if (download.phase == DownloadPhase.DOWNLOADING && download.speedBytesPerSec > 0L) {
                        "${formatBytes(download.speedBytesPerSec)}/с"
                    } else if (done) {
                        "готово"
                    } else {
                        "—"
                    },
                    accent = accent
                )
                MeterChip(
                    label = "ПОЛУЧЕНО",
                    value = formatBytes(download.downloadedBytes),
                    accent = Sky
                )
                MeterChip(
                    label = "РАЗМЕР",
                    value = if (download.totalBytes > 0L) formatBytes(download.totalBytes) else "—",
                    accent = Violet
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = when {
                    done -> "Файл сохранён в приложении. Нажмите «Установить» — система обновит Traffic Flow поверх старой версии."
                    error -> download.message ?: "Не удалось скачать файл."
                    download.totalBytes > 0L -> {
                        val left = (download.totalBytes - download.downloadedBytes).coerceAtLeast(0L)
                        "Осталось ${formatBytes(left)}. Не закрывайте экран — загрузка идёт прямо внутри приложения."
                    }
                    else -> "Загрузка идёт прямо внутри приложения. Ждём первые байты…"
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            when {
                done -> {
                    GradientAction(
                        text = "Установить",
                        colors = listOf(Color(0xFF5CFFA6), Cyan),
                        onClick = onInstall
                    )
                    Spacer(Modifier.height(10.dp))
                    GhostAction(text = "Позже", onClick = onDismiss)
                }
                error -> {
                    GradientAction(
                        text = "Повторить",
                        colors = listOf(Cyan, Violet),
                        onClick = onRetry
                    )
                    Spacer(Modifier.height(10.dp))
                    GhostAction(text = "Закрыть", onClick = onDismiss)
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PulsingDots(accent = accent)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Загружаем без браузера",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeterChip(label: String, value: String, accent: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.1.sp),
            color = TextMuted
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = NumberStyle.copy(fontSize = 13.sp),
            color = TextMain,
            maxLines = 1
        )
    }
}

@Composable
private fun GradientAction(
    text: String,
    colors: List<Color>,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
            color = Ink
        )
    }
}

@Composable
private fun GhostAction(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 26.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = TextMuted
        )
    }
}

@Composable
private fun PulsingDots(accent: Color) {
    val transition = rememberInfiniteTransition(label = "dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dotsPhase"
    )
    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
        for (index in 0 until 3) {
            val wave = ((phase + index * 0.22f) % 1f)
            val alpha = 0.25f + 0.75f * (1f - kotlin.math.abs(wave * 2f - 1f))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = alpha))
            )
        }
    }
}
