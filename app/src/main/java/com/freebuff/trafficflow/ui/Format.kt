package com.freebuff.trafficflow.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.freebuff.trafficflow.data.SpeedTier
import com.freebuff.trafficflow.ui.theme.Amber
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.Hot
import com.freebuff.trafficflow.ui.theme.Sky
import com.freebuff.trafficflow.ui.theme.Violet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.freebuff.trafficflow.data.speedTierFor
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes Б"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f КБ", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) {
        return if (mb < 10.0) String.format(Locale.US, "%.2f МБ", mb)
        else String.format(Locale.US, "%.1f МБ", mb)
    }
    val gb = mb / 1024.0
    if (gb < 1024.0) return String.format(Locale.US, "%.2f ГБ", gb)
    return String.format(Locale.US, "%.2f ТБ", gb / 1024.0)
}

fun formatSpeed(mbps: Float): String = when {
    mbps < 0.005f -> "0.00"
    mbps < 1f -> String.format(Locale.US, "%.2f", mbps)
    mbps < 10f -> String.format(Locale.US, "%.1f", mbps)
    else -> String.format(Locale.US, "%.0f", mbps)
}

fun formatPercent(value: Float): String = String.format(Locale.US, "%.0f%%", value)

fun formatTemp(celsius: Float): String = String.format(Locale.US, "%.1f °C", celsius)

/** Turns cold bytes into something a person can picture. */
fun compareBytes(bytes: Long): String? {
    if (bytes < 4L * 1024L * 1024L) return null
    val photo = 4.0 * 1024.0 * 1024.0
    val song = 8.0 * 1024.0 * 1024.0
    val episode = 700.0 * 1024.0 * 1024.0
    return when {
        bytes < song -> "примерно ${(bytes / photo).toInt().coerceAtLeast(1)} фото"
        bytes < episode -> "примерно ${(bytes / song).toInt()} треков"
        else -> "примерно ${String.format(Locale.US, "%.1f", bytes / episode)} серии сериала"
    }
}

/** Same accent as the main gauge, but as a plain ARGB int for the overlay and notification. */
fun tierAccentArgb(mbps: Float): Int = tierColors(speedTierFor(mbps)).last().toArgb()

fun tierAccentArgb(tier: SpeedTier): Int = tierColors(tier).last().toArgb()

fun tierColors(tier: SpeedTier): List<Color> = when (tier) {
    SpeedTier.IDLE -> listOf(Color(0xFF2C4A66), Color(0xFF3A5A8C))
    SpeedTier.CALM -> listOf(Cyan, Sky)
    SpeedTier.CRUISE -> listOf(Sky, Violet)
    SpeedTier.TURBO -> listOf(Violet, Amber)
    SpeedTier.HYPER -> listOf(Amber, Hot)
}

/** Tier palette that glides from one level to another instead of jumping. */
@Composable
fun rememberTierColors(tier: SpeedTier): List<Color> {
    val target = tierColors(tier)
    val first by animateColorAsState(
        targetValue = target[0],
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "tierFirst"
    )
    val last by animateColorAsState(
        targetValue = target[1],
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "tierLast"
    )
    return listOf(first, last)
}
