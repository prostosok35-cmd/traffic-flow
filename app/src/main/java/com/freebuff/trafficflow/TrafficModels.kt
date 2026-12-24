package com.freebuff.trafficflow.data

/** A speed sample between two repository reads. */
data class SpeedSample(
    val rxBytesPerSec: Long,
    val txBytesPerSec: Long,
    val bytes: Long
) {
    val totalBytesPerSec: Long get() = rxBytesPerSec + txBytesPerSec
}

/** Traffic of one app for the current period. */
data class AppUsage(
    val packageName: String,
    val label: String,
    val bytes: Long,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val icon: androidx.compose.ui.graphics.ImageBitmap?
)

/** Totals for a period. */
data class UsageTotals(
    val wifiBytes: Long = 0L,
    val mobileBytes: Long = 0L
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

/** History point for a chart bucket. */
data class HistoryPoint(
    val label: String,
    val startMillis: Long,
    val wifiBytes: Long = 0L,
    val mobileBytes: Long = 0L,
    val peakMbps: Float = 0f
)

enum class HistoryRange { DAY, WEEK, MONTH, YEAR }

/** Network diagnostics snapshot. */
data class NetworkDiag(
    val transport: String = "",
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

/** A newer release found on GitHub. */
data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val releaseUrl: String
)
