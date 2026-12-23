package com.freebuff.trafficflow.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.TrafficStats
import android.os.Build
import android.os.Process
import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.Calendar

class TrafficRepository(private val context: Context) {

    private val statsManager: NetworkStatsManager? =
        context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager

    private val prefs = context.getSharedPreferences("traffic_flow", Context.MODE_PRIVATE)

    private var lastRx: Long = readTotalRx()
    private var lastTx: Long = readTotalTx()
    private var lastTimestamp: Long = SystemClock.elapsedRealtime()

    var quotaBytes: Long
        get() = prefs.getLong(KEY_QUOTA, DEFAULT_QUOTA)
        set(value) = prefs.edit().putLong(KEY_QUOTA, value).apply()

    var recordMbps: Float
        get() = prefs.getFloat(KEY_RECORD, 0f)
        set(value) = prefs.edit().putFloat(KEY_RECORD, value).apply()

    var onboardingSeen: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    var overlayEnabled: Boolean
        get() = prefs.getBoolean(KEY_OVERLAY, false)
        set(value) = prefs.edit().putBoolean(KEY_OVERLAY, value).apply()

    var notificationEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATION, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATION, value).apply()

    var overlayMode: Int
        get() = prefs.getInt(KEY_OVERLAY_MODE, MODE_BOTH)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_MODE, value).apply()

    var overlayX: Int
        get() = prefs.getInt(KEY_OVERLAY_X, 0)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_X, value).apply()

    var overlayY: Int
        get() = prefs.getInt(KEY_OVERLAY_Y, 0)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_Y, value).apply()

    @Synchronized
    fun sample(): SpeedSample {
        val rx = readTotalRx()
        val tx = readTotalTx()
        val now = SystemClock.elapsedRealtime()
        val deltaMs = (now - lastTimestamp).coerceAtLeast(1L)
        val deltaRx = (rx - lastRx).coerceAtLeast(0L)
        val deltaTx = (tx - lastTx).coerceAtLeast(0L)
        lastRx = rx
        lastTx = tx
        lastTimestamp = now
        val seconds = deltaMs / 1000.0
        return SpeedSample(
            rxBytesPerSec = (deltaRx / seconds).toLong(),
            txBytesPerSec = (deltaTx / seconds).toLong()
        )
    }

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
        } catch (throwable: Throwable) {
            return false
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun todayTotals(): UsageTotals {
        val start = startOfTodayMillis()
        val end = System.currentTimeMillis()
        val wifi = queryDevice(ConnectivityManager.TYPE_WIFI, start, end)
        val mobile = queryDevice(ConnectivityManager.TYPE_MOBILE, start, end)
        return UsageTotals(wifiBytes = wifi, mobileBytes = mobile)
    }

    fun topApps(limit: Int): List<AppUsage> {
        val manager = statsManager ?: return emptyList()
        val start = startOfTodayMillis()
        val end = System.currentTimeMillis()
        val mobile = HashMap<Int, Long>()
        val wifi = HashMap<Int, Long>()

        collectUidTotals(manager, ConnectivityManager.TYPE_WIFI, start, end, wifi)
        collectUidTotals(manager, ConnectivityManager.TYPE_MOBILE, start, end, mobile)

        val packageManager = context.packageManager
        val ownPackage = context.packageName
        val uids = (mobile.keys + wifi.keys).toSet()

        return uids
            .mapNotNull { uid ->
                val mobileBytes = mobile[uid] ?: 0L
                val wifiBytes = wifi[uid] ?: 0L
                buildApp(packageManager, uid, mobileBytes, wifiBytes, ownPackage)
            }
            .filter { it.bytes > 0L }
            .sortedByDescending { it.bytes }
            .take(limit)
    }

    fun startOfTodayMillis(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun buildApp(
        packageManager: android.content.pm.PackageManager,
        uid: Int,
        mobileBytes: Long,
        wifiBytes: Long,
        ownPackage: String
    ): AppUsage? {
        if (uid < 10000) return null
        val packages = packageManager.getPackagesForUid(uid) ?: return null
        val packageName = packages.firstOrNull() ?: return null
        if (packageName == ownPackage) return null
        val info = try {
            packageManager.getApplicationInfo(packageName, 0)
        } catch (throwable: Throwable) {
            return null
        }
        val label = try {
            packageManager.getApplicationLabel(info).toString()
        } catch (throwable: Throwable) {
            packageName
        }
        val icon: ImageBitmap? = try {
            @Suppress("DEPRECATION")
            packageManager.getApplicationIcon(packageName).toBitmap(96, 96).asImageBitmap()
        } catch (throwable: Throwable) {
            null
        }
        return AppUsage(
            packageName = packageName,
            label = label,
            bytes = mobileBytes + wifiBytes,
            mobileBytes = mobileBytes,
            wifiBytes = wifiBytes,
            icon = icon
        )
    }

    private fun collectUidTotals(
        manager: NetworkStatsManager,
        type: Int,
        start: Long,
        end: Long,
        target: HashMap<Int, Long>
    ) {
        var stats: NetworkStats? = null
        try {
            stats = manager.querySummary(type, null, start, end)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val bytes = bucket.rxBytes + bucket.txBytes
                target[bucket.uid] = (target[bucket.uid] ?: 0L) + bytes
            }
        } catch (throwable: Throwable) {
            // No access or no data for this transport.
        } finally {
            try {
                stats?.close()
            } catch (throwable: Throwable) {
                // Ignore close errors.
            }
        }
    }

    private fun queryDevice(type: Int, start: Long, end: Long): Long {
        val manager = statsManager ?: return 0L
        return try {
            val bucket = manager.querySummaryForDevice(type, null, start, end) ?: return 0L
            bucket.rxBytes + bucket.txBytes
        } catch (throwable: Throwable) {
            0L
        }
    }

    private fun readTotalRx(): Long = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)

    private fun readTotalTx(): Long = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)

    companion object {
        private const val KEY_QUOTA = "daily_quota_bytes"
        private const val KEY_RECORD = "record_mbps"
        private const val KEY_ONBOARDING = "onboarding_seen"
        private const val KEY_OVERLAY = "overlay_enabled"
        private const val KEY_NOTIFICATION = "notification_enabled"
        private const val KEY_OVERLAY_MODE = "overlay_mode"
        private const val KEY_OVERLAY_X = "overlay_x"
        private const val KEY_OVERLAY_Y = "overlay_y"
        private const val DEFAULT_QUOTA = 5L * 1024L * 1024L * 1024L
        const val MODE_BOTH = 0
        const val MODE_SPEED = 1
        const val MODE_TOTAL = 2
    }
}
