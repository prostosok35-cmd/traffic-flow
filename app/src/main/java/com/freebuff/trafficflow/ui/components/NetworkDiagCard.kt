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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.data.NetworkDiag
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted

@Composable
fun NetworkDiagCard(
    diag: NetworkDiag?,
    latencyMs: Long?,
    pinging: Boolean,
    colors: List<Color>,
    onCheck: () -> Unit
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
        }
    }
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
