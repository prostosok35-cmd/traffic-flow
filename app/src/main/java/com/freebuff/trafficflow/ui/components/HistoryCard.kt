package com.freebuff.trafficflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.data.HistoryPoint
import com.freebuff.trafficflow.data.HistoryRange
import com.freebuff.trafficflow.ui.formatBytes
import com.freebuff.trafficflow.ui.formatSpeed
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.theme.Violet
import kotlin.math.abs

@Composable
fun HistoryCard(
    range: HistoryRange,
    points: List<HistoryPoint>,
    loading: Boolean,
    colors: List<Color>,
    onRangeChange: (HistoryRange) -> Unit
) {
    val accent = colors.last()
    val total = points.sumOf { it.totalBytes }
    val wifi = points.sumOf { it.wifiBytes }
    val mobile = points.sumOf { it.mobileBytes }
    val peak = points.maxOfOrNull { it.peakMbps } ?: 0f
    val periodTitle = when (range) {
        HistoryRange.DAY -> "Сегодня по часам"
        HistoryRange.WEEK -> "Последние 7 дней"
        HistoryRange.MONTH -> "Последние 30 дней"
        HistoryRange.YEAR -> "Последние 12 месяцев"
    }
    var selectedIndex by rememberSaveable(range) { mutableStateOf<Int?>(null) }
    LaunchedEffect(points) {
        val current = selectedIndex
        if (current != null && current >= points.size) selectedIndex = null
    }
    val selectedPoint = selectedIndex?.let { points.getOrNull(it) }
    val selector by animateFloatAsState(
        targetValue = selectedIndex?.toFloat() ?: -1f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "historySelector"
    )
    val selectorAlpha by animateFloatAsState(
        targetValue = if (selectedIndex != null) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "historySelectorAlpha"
    )

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "История трафика",
                style = MaterialTheme.typography.titleMedium,
                color = TextMain
            )
            Text(
                text = periodTitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextMuted
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryRange.values().forEach { item ->
                    RangeChip(
                        modifier = Modifier.weight(1f),
                        label = item.title,
                        selected = item == range,
                        accent = accent,
                        onClick = { onRangeChange(item) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatBytes(total),
                    style = NumberStyle.copy(fontSize = 26.sp),
                    color = TextMain
                )
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    text = if (loading) "считаем…" else "за период",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextMuted,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            if (points.isEmpty() || total == 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (loading) "Загружаем историю…"
                        else "За этот период данных пока нет",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextMuted
                    )
                }
            } else {
                val onPick: (Int) -> Unit = { index ->
                    selectedIndex = if (selectedIndex == index) null else index
                }
                HistoryBars(
                    points = points,
                    selector = selector,
                    selectorAlpha = selectorAlpha,
                    accent = accent,
                    colors = colors,
                    onPick = onPick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                )
                Spacer(Modifier.height(8.dp))
                val labelIndices = axisLabelIndices(points.size)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labelIndices.forEach { index ->
                        val label = points.getOrNull(index)?.label.orEmpty()
                        ChartLabel(text = label, highlight = index == selectedIndex)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (selectedPoint == null) {
                    Text(
                        text = "Нажмите или проведите по столбцам — покажем цифры за точку",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextMuted
                    )
                }
                AnimatedVisibility(visible = selectedPoint != null) {
                    selectedPoint?.let { point ->
                        PointDetails(
                            point = point,
                            colors = colors
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat(
                    modifier = Modifier.weight(1f),
                    label = "WI-FI",
                    value = formatBytes(wifi),
                    color = Cyan
                )
                MiniStat(
                    modifier = Modifier.weight(1f),
                    label = "МОБ.",
                    value = formatBytes(mobile),
                    color = Violet
                )
                MiniStat(
                    modifier = Modifier.weight(1f),
                    label = "ПИК СКОРОСТИ",
                    value = if (peak > 0f) "${formatSpeed(peak)} Мбит/с" else "—",
                    color = accent
                )
            }
        }
    }
}

private fun axisLabelIndices(count: Int): List<Int> = when {
    count <= 0 -> emptyList()
    count <= 7 -> (0 until count).toList()
    count <= 12 -> (0 until count).toList()
    count <= 24 -> listOf(0, 6, 12, 18, count - 1).distinct().filter { it < count }
    else -> listOf(0, 7, 14, 21, count - 1).distinct().filter { it < count }
}

@Composable
private fun PointDetails(
    point: HistoryPoint,
    colors: List<Color>
) {
    val accent = colors.last()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = point.title.ifBlank { point.label },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = TextMain,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatBytes(point.totalBytes),
                style = NumberStyle.copy(fontSize = 13.sp),
                color = TextMain
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            DetailCell(
                modifier = Modifier.weight(1f),
                label = "WI-FI",
                value = formatBytes(point.wifiBytes),
                color = Cyan
            )
            DetailCell(
                modifier = Modifier.weight(1f),
                label = "МОБ.",
                value = formatBytes(point.mobileBytes),
                color = Violet
            )
            DetailCell(
                modifier = Modifier.weight(1f),
                label = "ПИК",
                value = if (point.peakMbps > 0f) "${formatSpeed(point.peakMbps)} Мбит/с" else "—",
                color = accent
            )
        }
        val transport = point.transport
        val ping = point.pingMs
        if (!transport.isNullOrBlank() || ping != null) {
            Spacer(Modifier.height(8.dp))
            val parts = buildList {
                if (!transport.isNullOrBlank()) add("Сеть: $transport")
                if (ping != null) add("Пинг: $ping мс") else add("Пинг: нет ответа")
            }
            Text(
                text = parts.joinToString(" · ") + " · автоотчёт",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted
            )
        }
    }
}

@Composable
private fun DetailCell(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.padding(horizontal = 2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = TextMuted,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = NumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            color = TextMain,
            maxLines = 1
        )
    }
}

@Composable
private fun HistoryBars(
    points: List<HistoryPoint>,
    selector: Float,
    selectorAlpha: Float,
    accent: Color,
    colors: List<Color>,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val handler by rememberUpdatedState(onPick)
    Canvas(
        modifier = modifier
            .pointerInput(points.size) {
                detectTapGestures { offset ->
                    if (points.isEmpty() || size.width <= 0) return@detectTapGestures
                    val slot = size.width.toFloat() / points.size
                    val index = (offset.x / slot).toInt().coerceIn(0, points.size - 1)
                    handler(index)
                }
            }
            .pointerInput(points.size) {
                fun pick(x: Float) {
                    if (points.isEmpty() || size.width <= 0) return
                    val slot = size.width.toFloat() / points.size
                    val index = (x / slot).toInt().coerceIn(0, points.size - 1)
                    handler(index)
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset -> pick(offset.x) },
                    onHorizontalDrag = { change, _ -> pick(change.position.x) }
                )
            }
    ) {
        if (points.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
        val max = points.maxOf { it.totalBytes }.coerceAtLeast(1L).toFloat()
        val count = points.size
        val slot = size.width / count
        val gap = slot * 0.2f
        val baseWidth = (slot - gap).coerceAtLeast(2f)
        val baseline = size.height - 1f
        val maxHeight = size.height - 6f
        val hasSelection = selector >= -0.5f && selectorAlpha > 0.01f
        val focusIndex = selector.coerceIn(0f, (count - 1).toFloat())

        // Grid lines.
        for (line in 1..3) {
            val y = size.height * line / 4f
            drawLine(
                color = Color.White.copy(alpha = 0.05f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
        }
        // Baseline.
        drawLine(
            color = Color.White.copy(alpha = 0.1f),
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 1f
        )

        // Sliding highlight under the selected column.
        if (hasSelection) {
            val centerX = focusIndex * slot + slot / 2f
            drawRoundRect(
                color = accent.copy(alpha = 0.09f * selectorAlpha),
                topLeft = Offset(centerX - slot * 0.46f, 0f),
                size = Size(slot * 0.92f, size.height),
                cornerRadius = CornerRadius(slot * 0.28f, slot * 0.28f)
            )
            drawLine(
                color = accent.copy(alpha = 0.45f * selectorAlpha),
                start = Offset(centerX, 0f),
                end = Offset(centerX, baseline),
                strokeWidth = 1.5f
            )
        }

        points.forEachIndexed { index, point ->
            val focus = if (hasSelection) {
                (1f - abs(index - focusIndex)).coerceIn(0f, 1f) * selectorAlpha
            } else {
                0f
            }
            val barWidth = baseWidth * (1f + 0.12f * focus)
            val barLeft = index * slot + (slot - barWidth) / 2f
            val barRight = barLeft + barWidth
            val radius = (barWidth * 0.22f).coerceIn(1.5f, 7f)

            // Empty track so every slot reads as a column.
            drawRoundRect(
                color = Color.White.copy(alpha = 0.04f + 0.035f * focus),
                topLeft = Offset(barLeft, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(radius, radius)
            )

            if (point.totalBytes <= 0L) return@forEachIndexed
            val totalFraction = (point.totalBytes / max).coerceIn(0f, 1f)
            val fullHeight = (maxHeight * totalFraction).coerceAtLeast(3f)
            val top = baseline - fullHeight
            val wifiHeight = fullHeight * (point.wifiBytes.toFloat() / point.totalBytes)
            val mobileHeight = fullHeight - wifiHeight
            val lift = (0.82f + 0.18f * focus).coerceAtMost(1f)

            if (wifiHeight > 0.5f) {
                drawPath(
                    path = barPath(
                        left = barLeft,
                        top = baseline - wifiHeight,
                        right = barRight,
                        bottom = baseline,
                        radius = radius,
                        topRounded = mobileHeight <= 0.5f
                    ),
                    color = Cyan.copy(alpha = lift)
                )
            }
            if (mobileHeight > 0.5f) {
                drawPath(
                    path = barPath(
                        left = barLeft,
                        top = top,
                        right = barRight,
                        bottom = baseline - wifiHeight,
                        radius = radius,
                        topRounded = true
                    ),
                    color = Violet.copy(alpha = lift)
                )
            }
            if (focus > 0.02f) {
                drawCircle(
                    color = colors.last().copy(alpha = 0.9f * focus),
                    radius = 3f,
                    center = Offset(barLeft + barWidth / 2f, (top - 7f).coerceAtLeast(3f))
                )
            }
        }
    }
}

private fun barPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float,
    topRounded: Boolean
): Path {
    val path = Path()
    val topCorner = if (topRounded) CornerRadius(radius, radius) else CornerRadius.Zero
    val bottomCorner = if (topRounded) CornerRadius.Zero else CornerRadius(radius, radius)
    path.addRoundRect(
        RoundRect(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            topLeftCornerRadius = topCorner,
            topRightCornerRadius = topCorner,
            bottomRightCornerRadius = bottomCorner,
            bottomLeftCornerRadius = bottomCorner
        )
    )
    return path
}

@Composable
private fun ChartLabel(text: String, highlight: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = if (highlight) TextMain else TextMuted,
        maxLines = 1
    )
}

@Composable
private fun RangeChip(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (selected) TextMain else TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniStat(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = TextMuted,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = NumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = TextMain,
            maxLines = 1
        )
    }
}
