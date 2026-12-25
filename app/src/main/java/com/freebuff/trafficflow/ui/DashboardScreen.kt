package com.freebuff.trafficflow.ui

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import com.freebuff.trafficflow.DashboardState
import com.freebuff.trafficflow.data.AppUsage
import com.freebuff.trafficflow.data.HistoryRange
import com.freebuff.trafficflow.data.SpeedTier
import com.freebuff.trafficflow.ui.components.DownloadOverlay
import com.freebuff.trafficflow.ui.components.GlassCard
import com.freebuff.trafficflow.ui.components.HistoryCard
import com.freebuff.trafficflow.ui.components.LimitDisplayCard
import com.freebuff.trafficflow.ui.components.NetworkDiagCard
import com.freebuff.trafficflow.ui.components.LiveDot
import com.freebuff.trafficflow.ui.components.OnboardingOverlay
import com.freebuff.trafficflow.ui.components.PingCard
import com.freebuff.trafficflow.ui.components.SettingsOverlay
import com.freebuff.trafficflow.ui.components.SpeedGauge
import com.freebuff.trafficflow.ui.components.UpdateBanner
import com.freebuff.trafficflow.ui.components.WaveChart
import com.freebuff.trafficflow.ui.theme.Amber
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.Hot
import com.freebuff.trafficflow.ui.theme.Ink
import com.freebuff.trafficflow.ui.theme.NumberStyle
import com.freebuff.trafficflow.ui.theme.Sky
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.theme.Violet
import java.util.Locale

@Composable
fun DashboardScreen(
    state: DashboardState,
    onGrantAccess: () -> Unit,
    onQuotaChange: (Long) -> Unit,
    onOverlayToggle: (Boolean) -> Unit,
    onNotificationToggle: (Boolean) -> Unit,
    onOverlayModeChange: (Int) -> Unit,
    onDismissOnboarding: () -> Unit,
    onRefresh: () -> Unit,
    onHistoryRangeChange: (HistoryRange) -> Unit = {},
    onRunDiagnostics: () -> Unit = {},
    onTemperatureToggle: (Boolean) -> Unit = {},
    onPingToggle: (Boolean) -> Unit = {},
    onUpdateClick: () -> Unit = {},
    onUpdateDismiss: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onCloseSettings: () -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    onAutoUpdateToggle: (Boolean) -> Unit = {},
    onOpenUsagePermission: () -> Unit = {},
    onOpenOverlayPermission: () -> Unit = {},
    onOpenNotificationPermission: () -> Unit = {},
    onOpenInstallPermission: () -> Unit = {},
    onRetryDownload: () -> Unit = {},
    onDismissDownload: () -> Unit = {}
) {
    val colors = rememberTierColors(state.tier)
    val transition = rememberInfiniteTransition(label = "background")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink, Color(0xFF0A1024), Ink)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val first = Offset(size.width * (0.15f + 0.15f * drift), size.height * 0.12f)
            val firstRadius = size.width * 0.85f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.first().copy(alpha = 0.22f), Color.Transparent),
                    center = first,
                    radius = firstRadius
                ),
                radius = firstRadius,
                center = first
            )
            val second = Offset(size.width * (0.9f - 0.2f * drift), size.height * 0.55f)
            val secondRadius = size.width * 0.8f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.last().copy(alpha = 0.18f), Color.Transparent),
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
            Header(
                tier = state.tier,
                active = state.mbps > 0.02f,
                onOpenSettings = onOpenSettings
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SpeedGauge(
                        mbps = state.mbps,
                        rxMbps = state.rxMbps,
                        txMbps = state.txMbps,
                        tier = state.tier,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.05f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InfoTile(
                            modifier = Modifier.weight(1f),
                            label = "ЗА СЕССИЮ",
                            value = formatBytes(state.sessionBytes),
                            accent = colors.first()
                        )
                        InfoTile(
                            modifier = Modifier.weight(1f),
                            label = "ПИК СЕССИИ",
                            value = "${formatSpeed(state.peakMbps)} Мбит/с",
                            accent = colors.last()
                        )
                        InfoTile(
                            modifier = Modifier.weight(1f),
                            label = "ТЕМП.",
                            value = state.temperatureC?.let { formatTemp(it) } ?: "—",
                            accent = Amber
                        )
                    }
                    val comparison = compareBytes(state.sessionBytes)
                    if (comparison != null) {
                        Text(
                            text = "За сессию — $comparison",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = TextMuted,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Пульс сети",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextMain,
                            modifier = Modifier.weight(1f)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = state.tier.hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.last()
                            )
                            if (state.recordMbps > 0f) {
                                Text(
                                    text = "рекорд ${formatSpeed(state.recordMbps)} Мбит/с",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TextMuted
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    WaveChart(
                        history = state.history,
                        colors = colors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Legend(label = "60 сек назад", color = TextMuted)
                        Legend(label = "сейчас", color = colors.last())
                    }
                }
            }

            PingCard(
                pingMs = state.pingMs,
                pingHistory = state.pingHistory
            )

            if (!state.hasAccess) {
                AccessCard(onGrantAccess = onGrantAccess)
            }

            val unlimited = state.quotaBytes <= 0L

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    if (!unlimited && state.totals.totalBytes > state.quotaBytes) {
                        val over = state.totals.totalBytes - state.quotaBytes
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Hot.copy(alpha = 0.14f))
                                .border(1.dp, Hot.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Лимит перекрыт на ${formatBytes(over)}. Кольцо краснеет — притормози загрузки.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = TextMain
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuotaRing(
                            usedFraction = if (unlimited) 0f
                            else state.totals.totalBytes.toFloat() / state.quotaBytes,
                            unlimited = unlimited,
                            colors = colors,
                            modifier = Modifier.size(112.dp)
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Трафик за месяц",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = formatBytes(state.totals.totalBytes),
                                style = NumberStyle.copy(fontSize = 30.sp),
                                color = TextMain
                            )
                            Spacer(Modifier.height(10.dp))
                            TransportBar(
                                label = "Wi-Fi",
                                bytes = state.totals.wifiBytes,
                                total = state.totals.totalBytes,
                                color = Cyan
                            )
                            Spacer(Modifier.height(8.dp))
                            TransportBar(
                                label = "Моб.",
                                bytes = state.totals.mobileBytes,
                                total = state.totals.totalBytes,
                                color = Violet
                            )
                        }
                    }
                }
            }

            HistoryCard(
                range = state.historyRange,
                points = state.trafficHistory,
                loading = state.historyLoading,
                colors = colors,
                onRangeChange = onHistoryRangeChange
            )

            LimitDisplayCard(
                quotaBytes = state.quotaBytes,
                overlayEnabled = state.overlayEnabled,
                notificationEnabled = state.notificationEnabled,
                overlayMode = state.overlayMode,
                showTemperature = state.showTemperature,
                showPing = state.showPing,
                colors = colors,
                onQuotaChange = onQuotaChange,
                onOverlayToggle = onOverlayToggle,
                onNotificationToggle = onNotificationToggle,
                onOverlayModeChange = onOverlayModeChange,
                onTemperatureToggle = onTemperatureToggle,
                onPingToggle = onPingToggle
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "Кто ест трафик",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextMain
                    )
                    Text(
                        text = "За месяц · по приложениям",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(14.dp))
                    if (state.apps.isEmpty()) {
                        AppsEmptyState(
                            hasAccess = state.hasAccess,
                            onRefresh = onRefresh,
                            onGrantAccess = onGrantAccess
                        )
                    } else {
                        val maxBytes = state.apps.firstOrNull()?.bytes ?: 1L
                        state.apps.forEachIndexed { index, app ->
                            AppRow(
                                app = app,
                                maxBytes = maxBytes,
                                accent = appAccent(index),
                                colors = colors
                            )
                            if (index != state.apps.lastIndex) {
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }

            NetworkDiagCard(
                diag = state.diag,
                latencyMs = state.latencyMs,
                pinging = state.pingInProgress,
                colors = colors,
                onCheck = onRunDiagnostics,
                reports = state.dailyReports
            )

            Text(
                text = "Данные считаются на телефоне и никуда не уходят.\nСкорость обновляется каждую секунду.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )
        }

        UpdateBanner(
            update = state.update,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
            onUpdate = onUpdateClick,
            onDismiss = onUpdateDismiss
        )

        if (state.showOnboarding) {
            OnboardingOverlay(onDismiss = onDismissOnboarding)
        }

        if (state.settingsOpen) {
            SettingsOverlay(
                state = state,
                onClose = onCloseSettings,
                onCheckUpdate = onCheckUpdate,
                onDownloadUpdate = onDownloadUpdate,
                onInstallUpdate = onInstallUpdate,
                onAutoUpdateToggle = onAutoUpdateToggle,
                onOpenUsage = onOpenUsagePermission,
                onOpenOverlay = onOpenOverlayPermission,
                onOpenNotifications = onOpenNotificationPermission,
                onOpenInstall = onOpenInstallPermission
            )
        }

        DownloadOverlay(
            download = state.download,
            onInstall = onInstallUpdate,
            onRetry = onRetryDownload,
            onDismiss = onDismissDownload
        )
    }
}

private fun appAccent(index: Int): Color = when (index % 4) {
    0 -> Cyan
    1 -> Violet
    2 -> Sky
    else -> Amber
}

@Composable
private fun Header(tier: SpeedTier, active: Boolean, onOpenSettings: () -> Unit) {
    val headerColors = rememberTierColors(tier)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(headerColors)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val width = size.width
                drawLine(
                    color = Color.White,
                    start = Offset(width * 0.18f, width * 0.5f),
                    end = Offset(width * 0.72f, width * 0.5f),
                    strokeWidth = width * 0.16f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(width * 0.5f, width * 0.18f),
                    end = Offset(width * 0.78f, width * 0.5f),
                    strokeWidth = width * 0.16f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(width * 0.5f, width * 0.82f),
                    end = Offset(width * 0.78f, width * 0.5f),
                    strokeWidth = width * 0.16f,
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "TRAFFIC FLOW",
                style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.sp),
                color = TextMain
            )
            Text(
                text = "живой счётчик трафика",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                .clickable { onOpenSettings() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Настройки",
                tint = TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiveDot(active = active)
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (active) "LIVE" else "СОН",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (active) Color(0xFF5CFFA6) else TextMuted
            )
        }
    }
}

@Composable
private fun InfoTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextMuted
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = NumberStyle.copy(fontSize = 16.sp),
            color = TextMain,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextMuted
        )
    }
}

@Composable
private fun QuotaRing(
    usedFraction: Float,
    unlimited: Boolean,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = usedFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "quota"
    )
    val overflow = usedFraction > 1f
    val ringColors = if (overflow) listOf(Amber, Hot) else colors

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.1f
            val inset = stroke * 0.9f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = Color.White.copy(alpha = 0.07f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animatedFraction > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(ringColors),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke * 1.8f, cap = StrokeCap.Round),
                    alpha = 0.2f
                )
                drawArc(
                    brush = Brush.sweepGradient(ringColors),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (unlimited) "∞" else formatPercent(usedFraction * 100f),
                style = NumberStyle.copy(fontSize = 20.sp),
                color = if (overflow) Hot else TextMain
            )
            Text(
                text = if (unlimited) "без лимита" else "лимита",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted
            )
        }
    }
}

@Composable
private fun TransportBar(label: String, bytes: Long, total: Long, color: Color) {
    val fraction = if (total > 0L) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "transport"
    )
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextMuted,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatBytes(bytes),
                style = NumberStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                color = TextMain
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)))
            )
        }
    }
}

@Composable
private fun AppRow(
    app: AppUsage,
    maxBytes: Long,
    accent: Color,
    colors: List<Color>
) {
    val fraction = if (maxBytes > 0L) (app.bytes.toFloat() / maxBytes).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "appBar"
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppIcon(icon = app.icon, label = app.label, accent = accent)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = TextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatBytes(app.bytes),
                    style = NumberStyle.copy(fontSize = 12.sp),
                    color = TextMain
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.07f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    accent.copy(alpha = 0.55f),
                                    colors.last().copy(alpha = 0.9f)
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun AppIcon(icon: ImageBitmap?, label: String, accent: Color) {
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.take(1).uppercase(Locale.US),
                style = MaterialTheme.typography.titleMedium,
                color = TextMain
            )
        }
    }
}

@Composable
private fun AccessCard(onGrantAccess: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Amber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "!", style = MaterialTheme.typography.titleMedium, color = Amber)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Нужен доступ к статистике",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Сейчас работает только живая скорость. Для истории по дням и списка приложений разреши «Доступ к данным об использовании».",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = TextMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onGrantAccess,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Amber.copy(alpha = 0.9f),
                    contentColor = Ink
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = "Открыть настройки", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AppsEmptyState(
    hasAccess: Boolean,
    onRefresh: () -> Unit,
    onGrantAccess: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(58.dp)) {
            val barWidth = size.width * 0.14f
            val gap = size.width * 0.09f
            val heights = listOf(0.35f, 0.6f, 0.45f, 0.8f)
            heights.forEachIndexed { index, height ->
                val left = index * (barWidth + gap)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(left, size.height * (1f - height)),
                    size = Size(barWidth, size.height * height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (hasAccess) "Список ждёт первого трафика" else "Пока не видно, кто ест трафик",
            style = MaterialTheme.typography.titleMedium,
            color = TextMain,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
                                        text = if (hasAccess)
                "Как только приложение скачает данные, оно появится здесь с цифрами за месяц."
            else
                "Разреши доступ к статистике — и здесь появятся реальные приложения с гигабайтами за месяц.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = TextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        if (hasAccess) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .clickable { onRefresh() }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "Обновить",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = TextMain
                )
            }
        } else {
            Button(
                onClick = onGrantAccess,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Amber.copy(alpha = 0.9f),
                    contentColor = Ink
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = "Разрешить доступ", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
