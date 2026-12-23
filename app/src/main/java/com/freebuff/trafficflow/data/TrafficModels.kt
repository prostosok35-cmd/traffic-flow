package com.freebuff.trafficflow.data

import androidx.compose.ui.graphics.ImageBitmap

data class SpeedSample(
    val rxBytesPerSec: Long,
    val txBytesPerSec: Long
) {
    val totalBytesPerSec: Long get() = rxBytesPerSec + txBytesPerSec
}

data class UsageTotals(
    val wifiBytes: Long = 0L,
    val mobileBytes: Long = 0L
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

data class AppUsage(
    val packageName: String,
    val label: String,
    val bytes: Long,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val icon: ImageBitmap?
)

enum class SpeedTier(val title: String, val hint: String) {
    IDLE("Тишина", "Сеть молчит"),
    CALM("Ручеёк", "Фоновая загрузка"),
    CRUISE("Поток", "Идёт ровно"),
    TURBO("Турбо", "Летит"),
    HYPER("Перегрев", "Сеть на пределе")
}

fun speedTierFor(mbps: Float): SpeedTier = when {
    mbps < 0.03f -> SpeedTier.IDLE
    mbps < 1f -> SpeedTier.CALM
    mbps < 8f -> SpeedTier.CRUISE
    mbps < 40f -> SpeedTier.TURBO
    else -> SpeedTier.HYPER
}
