package com.freebuff.trafficflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.BuildConfig
import com.freebuff.trafficflow.DashboardState
import com.freebuff.trafficflow.data.DownloadPhase
import com.freebuff.trafficflow.ui.formatBytes
import com.freebuff.trafficflow.ui.theme.Amber
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.Ink
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.Sky
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.theme.Violet

/** Full-screen app settings: updates, manual and automatic checks, and permissions. */
@Composable
fun SettingsOverlay(
    state: DashboardState,
    onClose: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onAutoUpdateToggle: (Boolean) -> Unit,
    onOpenUsage: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenInstall: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink, Color(0xFF0A1024), Ink)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glow = Offset(size.width * 0.85f, size.height * 0.1f)
            val radius = size.width * 0.9f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Cyan.copy(alpha = 0.14f), Color.Transparent),
                    center = glow,
                    radius = radius
                ),
                radius = radius,
                center = glow
            )
            val second = Offset(size.width * 0.1f, size.height * 0.85f)
            val secondRadius = size.width * 0.85f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Violet.copy(alpha = 0.14f), Color.Transparent),
                    center = second,
                    radius = secondRadius
                ),
                radius = secondRadius,
                center = second
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "←",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = TextMain
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Настройки",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextMain
                    )
                    Text(
                        text = "разрешения и обновления",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Cyan.copy(alpha = 0.12f))
                        .border(1.dp, Cyan.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = NumberStyle.copy(fontSize = 12.sp),
                        color = Cyan
                    )
                }
            }

            UpdateCard(
                state = state,
                onCheckUpdate = onCheckUpdate,
                onDownloadUpdate = onDownloadUpdate,
                onInstallUpdate = onInstallUpdate,
                onAutoUpdateToggle = onAutoUpdateToggle
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "Разрешения",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextMain
                    )
                    Text(
                        text = "Без них приложение работает не в полную силу",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextMuted
                    )
                    Spacer(Modifier.height(14.dp))
                    PermissionRow(
                        title = "Доступ к статистике",
                        subtitle = "История по дням и список приложений",
                        granted = state.hasAccess,
                        accent = Cyan,
                        action = if (state.hasAccess) "Настроить" else "Разрешить",
                        onAction = onOpenUsage
                    )
                    PermissionDivider()
                    PermissionRow(
                        title = "Уведомления",
                        subtitle = "Живые цифры в шторке",
                        granted = state.notificationPermission,
                        accent = Violet,
                        action = if (state.notificationPermission) "Настроить" else "Разрешить",
                        onAction = onOpenNotifications
                    )
                    PermissionDivider()
                    PermissionRow(
                        title = "Плавающее окно",
                        subtitle = "Скорость поверх других приложений",
                        granted = state.overlayPermission,
                        accent = Amber,
                        action = if (state.overlayPermission) "Настроить" else "Разрешить",
                        onAction = onOpenOverlay
                    )
                    PermissionDivider()
                    PermissionRow(
                        title = "Установка обновлений",
                        subtitle = "Чтобы приложение само ставило скачанный APK",
                        granted = state.installPermission,
                        accent = Sky,
                        action = if (state.installPermission) "Настроить" else "Разрешить",
                        onAction = onOpenInstall
                    )
                }
            }

            Text(
                text = "Traffic Flow ${BuildConfig.VERSION_NAME} · данные считаются на телефоне и никуда не уходят.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = TextMuted,
                modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
            )
        }
    }
}

@Composable
private fun UpdateCard(
    state: DashboardState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onAutoUpdateToggle: (Boolean) -> Unit
) {
    val update = state.update
    val downloading = state.download.phase == DownloadPhase.DOWNLOADING
    val downloaded = state.download.phase == DownloadPhase.DONE &&
        (update == null || state.download.version == update.version)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Обновления",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextMain
                    )
                    Text(
                        text = "Встроенная загрузка прямо в приложении",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Cyan, Sky, Violet))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↑",
                        style = NumberStyle.copy(fontSize = 20.sp),
                        color = Ink
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Установлено",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextMuted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Traffic Flow ${BuildConfig.VERSION_NAME}",
                    style = NumberStyle.copy(fontSize = 14.sp),
                    color = TextMain
                )
            }

            Spacer(Modifier.height(12.dp))

            if (state.updateChecking) {
                CheckingRow()
            } else if (state.updateMessage != null) {
                Text(
                    text = state.updateMessage,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = if (state.updateMessage.contains("Не удалось")) Amber else TextMuted,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            if (update != null) {
                val shape = RoundedCornerShape(20.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF172242), Color(0xFF0C1226))))
                        .border(1.dp, Cyan.copy(alpha = 0.32f), shape)
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "НОВАЯ ВЕРСИЯ",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.3.sp),
                                color = Cyan
                            )
                            Text(
                                text = "Traffic Flow ${update.version}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextMain
                            )
                        }
                        if (update.sizeBytes > 0L) {
                            Text(
                                text = formatBytes(update.sizeBytes),
                                style = NumberStyle.copy(fontSize = 12.sp),
                                color = TextMuted
                            )
                        }
                    }
                    val notes = update.notes.lineSequence()
                        .map { it.trim().trimStart('*', '-', '#', ' ') }
                        .filter { it.isNotBlank() && !it.startsWith("Full Changelog", ignoreCase = true) }
                        .take(3)
                        .toList()
                    if (notes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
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
                    Spacer(Modifier.height(10.dp))
                    when {
                        downloaded -> GradientButton(
                            text = "Установить ${update.version}",
                            colors = listOf(Color(0xFF5CFFA6), Cyan),
                            onClick = onInstallUpdate
                        )
                        downloading -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Cyan.copy(alpha = 0.12f))
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Скачивание ${(state.download.progress * 100f).toInt()}% — откройте панель",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                color = Cyan
                            )
                        }
                        else -> GradientButton(
                            text = "Скачать обновление",
                            colors = listOf(Cyan, Sky, Violet),
                            onClick = onDownloadUpdate
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Cyan.copy(alpha = 0.12f))
                    .border(1.dp, Cyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable(enabled = !state.updateChecking) { onCheckUpdate() }
                    .padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.updateChecking) {
                    RotatingGlyph()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (state.updateChecking) "Проверяем…" else "Проверить обновления",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Cyan
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Проверять автоматически",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = TextMain
                    )
                    Text(
                        text = "При запуске и на возврате в приложение, не чаще раза в 6 часов",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextMuted
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = state.autoUpdateCheck,
                    onCheckedChange = onAutoUpdateToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Ink,
                        checkedTrackColor = Cyan,
                        checkedBorderColor = Cyan,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                        uncheckedBorderColor = Color.White.copy(alpha = 0.14f)
                    )
                )
            }
        }
    }
}

@Composable
private fun CheckingRow() {
    Row(
        modifier = Modifier.padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RotatingGlyph()
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Ищем новую версию на GitHub…",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = TextMuted
        )
    }
}

@Composable
private fun RotatingGlyph() {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )
    Box(
        modifier = Modifier
            .size(16.dp)
            .rotate(angle)
            .clip(CircleShape)
            .background(
                Brush.sweepGradient(
                    listOf(Color.Transparent, Cyan, Sky, Violet)
                )
            )
    )
}

@Composable
private fun GradientButton(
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
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = Ink
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    accent: Color,
    action: String,
    onAction: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (granted) accent.copy(alpha = 0.18f) else Amber.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (granted) "✓" else "!",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = if (granted) accent else Amber
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (granted) "Есть" else "Нет",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (granted) Color(0xFF5CFFA6) else Amber
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (granted) Color.White.copy(alpha = 0.05f) else accent.copy(alpha = 0.18f))
                    .border(
                        1.dp,
                        if (granted) Color.White.copy(alpha = 0.12f) else accent.copy(alpha = 0.55f),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onAction() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = action,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (granted) TextMuted else TextMain,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PermissionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.07f))
    )
}
