package com.freebuff.trafficflow.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.data.DailyReport
import com.freebuff.trafficflow.data.NetworkDiag
import com.freebuff.trafficflow.ui.formatBytes
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.theme.Violet

@Composable
fun NetworkDiagCard(
    diag: NetworkDiag?,
    latencyMs: Long?,
    pinging: Boolean,
    colors: List<Color>,
    onCheck: () -> Unit,
    reports: List<DailyReport> = emptyList()
) {
    val accent = colors.last()

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Диагностика сети",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextMain
                    )
                    Text(
                        text = "Что сейчас с подключением",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextMuted
                    )
                }
                Spacer(Modifier.padding(horizontal = 4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable { onCheck() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (pinging) "Проверяем…" else "Проверить",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextMain
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (diag == null) {
                Text(
                    text = "Смотрим настройки сети…",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = TextMuted
                )
            } else if (diag.transport == "Нет сети") {
                DiagRow(label = "Соединение", value = "Нет сети")
            } else {
                val connection = buildString {
                    append(diag.transport)
                    val name = diag.networkName
                    if (!name.isNullOrBlank()) append(" · ").append(name)
                }
                DiagRow(label = "Соединение", value = connection)
                if (!diag.operatorName.isNullOrBlank()) {
                    DiagRow(label = "Оператор", value = diag.operatorName)
                }
                if (diag.linkSpeedMbps > 0 || diag.band != null) {
                    val speed = if (diag.linkSpeedMbps > 0) "${diag.linkSpeedMbps} Мбит/с" else ""
                    val bandText = diag.band ?: ""
                    val value = listOf(speed, bandText).filter { it.isNotBlank() }.joinToString(" · ")
                    DiagRow(label = "Канал", value = value)
                }
                if (diag.wifiSignal >= 0) {
                    val text = when (diag.wifiSignal) {
                        4 -> "отличный"
                        3 -> "хороший"
                        2 -> "средний"
                        1 -> "слабый"
                        else -> "плохой"
                    }
                    DiagRow(label = "Сигнал Wi-Fi", value = "$text · ${diag.rssiDbm} дБм")
                }
                val address = diag.ipv4.firstOrNull() ?: diag.ipv6.firstOrNull() ?: "—"
                DiagRow(label = "IP-адрес", value = address)
                if (diag.dns.isNotEmpty()) {
                    DiagRow(label = "DNS", value = diag.dns.joinToString(", "))
                }
                val latencyText = when {
                    pinging -> "проверяем…"
                    latencyMs != null -> "$latencyMs мс"
                    else -> "нет ответа"
                }
                DiagRow(label = "Задержка (пинг)", value = latencyText)
                val flags = buildList {
                    if (diag.isMetered) add("лимитный трафик")
                    if (diag.isVpn) add("VPN включён")
                }
                if (flags.isNotEmpty()) {
                    DiagRow(label = "Режим", value = flags.joinToString(" · "))
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.07f))
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "АВТООТЧЁТ В КОНЦЕ ДНЯ",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = TextMuted
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Проверка запускается сама поздно вечером и попадает в статистику расхода.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = TextMuted
            )
            Spacer(Modifier.height(8.dp))
            if (reports.isEmpty()) {
                Text(
                    text = "Первый отчёт появится после 23:30 или на следующее утро.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextMuted
                )
            } else {
                reports.takeLast(3).reversed().forEachIndexed { index, report ->
                    ReportRow(report = report, accent = accent)
                    if (index != reports.takeLast(3).lastIndex) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportRow(report: DailyReport, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = report.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatBytes(report.totalBytes),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = TextMain
            )
        }
        Spacer(Modifier.height(4.dp))
        Row {
            ReportValue(
                modifier = Modifier.weight(1f),
                label = "WI-FI",
                value = formatBytes(report.wifiBytes),
                color = Cyan
            )
            ReportValue(
                modifier = Modifier.weight(1f),
                label = "МОБ.",
                value = formatBytes(report.mobileBytes),
                color = Violet
            )
            ReportValue(
                modifier = Modifier.weight(1f),
                label = "ПИНГ",
                value = report.latencyMs?.let { "$it мс" } ?: "нет",
                color = accent
            )
        }
        Spacer(Modifier.height(4.dp))
        val line = listOfNotNull(
            report.transport.takeIf { it.isNotBlank() },
            report.operatorName?.takeIf { it.isNotBlank() },
            report.networkName?.takeIf { it.isNotBlank() },
            if (report.peakMbps > 0f) "пик ${formatPeak(report.peakMbps)} Мбит/с" else null,
            report.temperatureC?.let { "t° ${String.format(java.util.Locale.US, "%.1f", it)} °C" }
        ).joinToString(" · ")
        if (line.isNotBlank()) {
            Text(
                text = line,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ReportValue(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = color,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
            color = TextMain,
            maxLines = 1
        )
    }
}

private fun formatPeak(mbps: Float): String = when {
    mbps < 1f -> String.format(java.util.Locale.US, "%.2f", mbps)
    mbps < 10f -> String.format(java.util.Locale.US, "%.1f", mbps)
    else -> String.format(java.util.Locale.US, "%.0f", mbps)
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = TextMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = TextMain,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.3f)
        )
    }
}
