package com.freebuff.trafficflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
                        .height(110.dp),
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
                HistoryBars(
                    points = points,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ChartLabel(points.first().label)
                    ChartLabel(points[points.size / 2].label)
                    ChartLabel(points.last().label)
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

@Composable
private fun HistoryBars(
    points: List<HistoryPoint>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
        val max = points.maxOf { it.totalBytes }.coerceAtLeast(1L).toFloat()
        val count = points.size
        val slot = size.width / count
        val gap = (slot * 0.24f).coerceAtMost(slot * 0.4f)
        val barWidth = (slot - gap).coerceAtLeast(1f)

        for (line in 1..3) {
            val y = size.height * line / 4f
            drawLine(
                color = Color.White.copy(alpha = 0.05f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
        }

        points.forEachIndexed { index, point ->
            if (point.totalBytes <= 0L) return@forEachIndexed
            val totalFraction = (point.totalBytes / max).coerceIn(0f, 1f)
            val fullHeight = (size.height * 0.92f * totalFraction).coerceAtLeast(2f)
            val left = index * slot + gap / 2f
            val wifiHeight = fullHeight * (point.wifiBytes.toFloat() / point.totalBytes)
            val mobileHeight = fullHeight - wifiHeight
            val bottom = size.height
            val corner = CornerRadius(barWidth / 4f, barWidth / 4f)

            if (wifiHeight > 0.5f) {
                drawRoundRect(
                    color = Cyan.copy(alpha = 0.85f),
                    topLeft = Offset(left, bottom - wifiHeight),
                    size = Size(barWidth, wifiHeight),
                    cornerRadius = corner
                )
            }
            if (mobileHeight > 0.5f) {
                drawRoundRect(
                    color = Violet.copy(alpha = 0.9f),
                    topLeft = Offset(left, bottom - fullHeight),
                    size = Size(barWidth, mobileHeight),
                    cornerRadius = corner
                )
            }
        }
    }
}

@Composable
private fun ChartLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = TextMuted,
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
