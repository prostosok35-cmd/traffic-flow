package com.freebuff.trafficflow.ui.components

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.ui.theme.Ink
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.Surface1
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

private const val GB = 1024L * 1024L * 1024L
private val Presets = listOf(10L, 30L, 50L, 100L)

private fun limitLabel(bytes: Long): String {
    if (bytes <= 0L) return "∞"
    val gb = bytes / (GB.toDouble())
    return if (abs(gb - round(gb)) < 0.05) "${round(gb).toLong()} ГБ"
    else String.format(Locale.US, "%.1f ГБ", gb)
}

@Composable
fun LimitDisplayCard(
    quotaBytes: Long,
    overlayEnabled: Boolean,
    notificationEnabled: Boolean,
    overlayMode: Int,
    showTemperature: Boolean = true,
    showPing: Boolean = true,
    colors: List<Color>,
    onQuotaChange: (Long) -> Unit,
    onOverlayToggle: (Boolean) -> Unit,
    onNotificationToggle: (Boolean) -> Unit,
    onOverlayModeChange: (Int) -> Unit,
    onTemperatureToggle: (Boolean) -> Unit = {},
    onPingToggle: (Boolean) -> Unit = {}
) {
    val accent = colors.last()
    var customOpen by remember { mutableStateOf(false) }
    val unlimited = quotaBytes <= 0L
    val isPreset = unlimited || Presets.any { it * GB == quotaBytes }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Лимит и показ",
                style = MaterialTheme.typography.titleMedium,
                color = TextMain
            )
            Text(
                text = "Порог за месяц и место, где видно цифры",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextMuted
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "МЕСЯЧНЫЙ ЛИМИТ",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Presets.forEach { preset ->
                    LimitChip(
                        modifier = Modifier.weight(1f),
                        label = "${preset} ГБ",
                        selected = quotaBytes == preset * GB,
                        accent = accent,
                        onClick = { onQuotaChange(preset * GB) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LimitChip(
                    modifier = Modifier.weight(1f),
                    label = "∞ Без лимита",
                    selected = unlimited,
                    accent = accent,
                    onClick = { onQuotaChange(0L) }
                )
                LimitChip(
                    modifier = Modifier.weight(1f),
                    label = if (isPreset) "Свой…" else "Свой · ${limitLabel(quotaBytes)}",
                    selected = !isPreset,
                    accent = accent,
                    onClick = { customOpen = true }
                )
            }
            if (unlimited) {
                Text(
                    text = "Кольцо покажет ∞. Баннер о превышении не появится.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextMuted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Spacer(Modifier.height(16.dp))

            ToggleRow(
                title = "Плавающее окно",
                subtitle = "Скорость поверх других приложений. Перетащите пальцем, тап откроет приложение.",
                checked = overlayEnabled,
                accent = accent,
                onToggle = onOverlayToggle
            )
            if (overlayEnabled) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeChip(Modifier.weight(1f), "Скорость", overlayMode == 1, accent) {
                        onOverlayModeChange(1)
                    }
                    ModeChip(Modifier.weight(1f), "Итого", overlayMode == 2, accent) {
                        onOverlayModeChange(2)
                    }
                    ModeChip(Modifier.weight(1f), "Оба", overlayMode == 0, accent) {
                        onOverlayModeChange(0)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            ToggleRow(
                title = "Уведомление",
                subtitle = "Живые цифры в шторке. Выключите — останется тихая строка, без которой система закрывает счётчик.",
                checked = notificationEnabled,
                accent = accent,
                onToggle = onNotificationToggle
            )

            Spacer(Modifier.height(14.dp))
            ToggleRow(
                title = "Температура",
                subtitle = "Градусы телефона в плавающем окне и в шторке. В уведомлении есть кнопка «Скрыть температуру» / «Показать температуру».",
                checked = showTemperature,
                accent = accent,
                onToggle = onTemperatureToggle
            )

            Spacer(Modifier.height(14.dp))
            ToggleRow(
                title = "Пинг",
                subtitle = "Задержка сети в миллисекундах в плавающем окне и в шторке. Проверяется раз в 30 секунд.",
                checked = showPing,
                accent = accent,
                onToggle = onPingToggle
            )
        }
    }

    if (customOpen) {
        CustomLimitDialog(
            initialBytes = quotaBytes,
            accent = accent,
            onDismiss = { customOpen = false },
            onConfirm = { bytes ->
                customOpen = false
                onQuotaChange(bytes)
            }
        )
    }
}

@Composable
private fun CustomLimitDialog(
    initialBytes: Long,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val gb = GB.toFloat()
    var value by remember {
        mutableFloatStateOf(if (initialBytes > 0L) initialBytes / gb else 50f)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = {
            Text(text = "Свой лимит", color = TextMain)
        },
        text = {
            Column {
                Text(
                    text = String.format(Locale.US, "%.1f ГБ", value),
                    style = NumberStyle.copy(fontSize = 28.sp),
                    color = accent
                )
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = value.coerceIn(0.5f, 500f),
                    onValueChange = { raw -> value = (raw * 2f).roundToInt() / 2f },
                    valueRange = 0.5f..500f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                    )
                )
                Text(
                    text = "От 0,5 до 500 ГБ в месяц. Нужно больше или вообще без порога — есть кнопка «Без лимита».",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm((value * gb).toLong()) }) {
                Text(text = "Готово", color = accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Отмена", color = TextMuted)
            }
        }
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onToggle: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TextMain
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = TextMuted
            )
        }
        Spacer(Modifier.padding(horizontal = 6.dp))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ink,
                checkedTrackColor = accent,
                checkedBorderColor = accent,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
private fun LimitChip(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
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
private fun ModeChip(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.07f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) TextMain else TextMuted
        )
    }
}
