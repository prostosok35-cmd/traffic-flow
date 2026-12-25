package com.freebuff.trafficflow.data

import androidx.compose.ui.graphics.ImageBitmap

data class SpeedSample(
    val rxBytesPerSec: Long,
    val txBytesPerSec: Long,
    val bytes: Long = 0L
) {
    val totalBytesPerSec: Long get() = rxBytesPerSec + txBytesPerSec
}

data class UsageTotals(
    val wifiBytes: Long = 0L,
    val mobileBytes: Long = 0L
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

enum class HistoryRange(val title: String) {
    DAY("День"),
    WEEK("Неделя"),
    MONTH("Месяц"),
    YEAR("Год")
}

data class HistoryPoint(
    val label: String,
    val startMillis: Long,
    val wifiBytes: Long = 0L,
    val mobileBytes: Long = 0L,
    val peakMbps: Float = 0f,
    val title: String = "",
    val pingMs: Long? = null,
    val transport: String? = null
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

/** One automatic network check saved at the end of a day. */
data class DailyReport(
    val dayStart: Long,
    val title: String,
    val transport: String,
    val networkName: String?,
    val operatorName: String?,
    val isMetered: Boolean,
    val latencyMs: Long?,
    val linkSpeedMbps: Int,
    val wifiBytes: Long,
    val mobileBytes: Long,
    val peakMbps: Float,
    val temperatureC: Float?
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

data class NetworkDiag(
    val transport: String = "Нет сети",
    val networkName: String? = null,
    val operatorName: String? = null,
    val isMetered: Boolean = false,
    val isVpn: Boolean = false,
    val linkSpeedMbps: Int = 0,
    val band: String? = null,
    val wifiSignal: Int = -1,
    val rssiDbm: Int = 0,
    val ipv4: List<String> = emptyList(),
    val ipv6: List<String> = emptyList(),
    val dns: List<String> = emptyList()
)

data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val releaseUrl: String,
    val sizeBytes: Long = 0L
)

enum class DownloadPhase { IDLE, DOWNLOADING, DONE, ERROR }

/** Live state of the in-app update download. */
data class DownloadState(
    val phase: DownloadPhase = DownloadPhase.IDLE,
    val version: String = "",
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val message: String? = null,
    val filePath: String? = null
)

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

/**
 * Keeps the shown speed level steady: a new level is accepted only when the speed
 * stays in it for [holdMs]. Prevents the whole UI from flipping back and forth
 * around a threshold.
 */
class TierSmoother(private val holdMs: Long = 1200L) {
    private var current: SpeedTier = SpeedTier.IDLE
    private var pending: SpeedTier? = null
    private var pendingSince: Long = 0L

    fun update(mbps: Float, nowMs: Long): SpeedTier {
        val raw = speedTierFor(mbps)
        if (raw == current) {
            pending = null
            return current
        }
        if (pending != raw) {
            pending = raw
            pendingSince = nowMs
        }
        if (nowMs - pendingSince >= holdMs) {
            current = raw
            pending = null
        }
        return current
    }
}
