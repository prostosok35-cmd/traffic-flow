package com.freebuff.trafficflow.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.telephony.TelephonyManager
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.URL
import java.text.SimpleDateFormat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

    var showTemperature: Boolean
        get() = prefs.getBoolean(KEY_TEMPERATURE, true)
        set(value) = prefs.edit().putBoolean(KEY_TEMPERATURE, value).apply()

    var showPing: Boolean
        get() = prefs.getBoolean(KEY_SHOW_PING, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_PING, value).apply()

    var overlayMode: Int
        get() = prefs.getInt(KEY_OVERLAY_MODE, MODE_BOTH)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_MODE, value).apply()

    var overlayX: Int
        get() = prefs.getInt(KEY_OVERLAY_X, 0)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_X, value).apply()

    var overlayY: Int
        get() = prefs.getInt(KEY_OVERLAY_Y, 0)
        set(value) = prefs.edit().putInt(KEY_OVERLAY_Y, value).apply()

    var dismissedUpdateVersion: String
        get() = prefs.getString(KEY_DISMISSED_UPDATE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DISMISSED_UPDATE, value).apply()

    var autoUpdateCheck: Boolean
        get() = prefs.getBoolean(KEY_AUTO_UPDATE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_UPDATE, value).apply()

    var lastUpdateCheck: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()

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
            txBytesPerSec = (deltaTx / seconds).toLong(),
            bytes = deltaRx + deltaTx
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

    fun monthTotals(): UsageTotals {
        val start = startOfMonthMillis()
        val end = System.currentTimeMillis()
        val wifi = deviceTotal(ConnectivityManager.TYPE_WIFI, start, end)
        val mobile = deviceTotal(ConnectivityManager.TYPE_MOBILE, start, end)
        return UsageTotals(wifiBytes = wifi, mobileBytes = mobile)
    }

    fun topApps(limit: Int): List<AppUsage> {
        val manager = statsManager ?: return emptyList()
        val start = startOfMonthMillis()
        val end = System.currentTimeMillis()
        val mobile = HashMap<Int, Long>()
        val wifi = HashMap<Int, Long>()

        collectUidTotals(manager, ConnectivityManager.TYPE_WIFI, start, end, wifi)
        collectUidTotals(manager, ConnectivityManager.TYPE_MOBILE, start, end, mobile)

        // System uids are grouped in one row, so their traffic is not lost.
        for (map in listOf(wifi, mobile)) {
            val systemTotal = map.filterKeys { it < 10000 }.values.sum()
            map.keys.removeAll { it < 10000 }
            if (systemTotal > 0L) map[SYSTEM_UID] = systemTotal
        }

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

    /** Adds up the traffic of every uid for a transport. Used as a total when the device query fails. */
    private fun deviceTotal(type: Int, start: Long, end: Long): Long {
        val direct = queryDevice(type, start, end)
        if (direct > 0L) return direct
        val perUid = HashMap<Int, Long>()
        val manager = statsManager ?: return 0L
        collectUidTotals(manager, type, start, end, perUid)
        return perUid.values.sum()
    }

    fun history(range: HistoryRange): List<HistoryPoint> {
        val dayStart = startOfTodayMillis()
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        val weekdayFormat = SimpleDateFormat("EE", Locale("ru"))
        val monthFormat = SimpleDateFormat("LLL", Locale("ru"))
        val dayFormat = SimpleDateFormat("d MMM", Locale("ru"))
        val fullMonthFormat = SimpleDateFormat("LLLL yyyy", Locale("ru"))
        val reportsByDay = dailyReports().associateBy { it.dayStart }
        val result = ArrayList<HistoryPoint>()
        when (range) {
            HistoryRange.DAY -> {
                for (hour in 0 until 24) {
                    val start = dayStart + hour * HOUR_MS
                    val label = String.format(Locale.US, "%02d:00", hour)
                    if (start >= now) {
                        result.add(HistoryPoint(label = label, startMillis = start))
                        continue
                    }
                    val end = minOf(start + HOUR_MS, now)
                    val hourTitle = String.format(Locale.US, "%02d:00–%02d:00", hour, hour + 1)
                    result.add(buildPoint(start, end, label, peakMbps = 0f, title = hourTitle))
                }
            }
            HistoryRange.WEEK -> {
                for (daysAgo in 6 downTo 0) {
                    calendar.timeInMillis = dayStart
                    calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
                    val start = calendar.timeInMillis
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                    val end = minOf(calendar.timeInMillis, now)
                    val label = weekdayFormat.format(Date(start))
                        .trimEnd('.')
                        .replaceFirstChar { it.uppercase() }
                    val report = reportsByDay[start]
                    result.add(
                        buildPoint(
                            start = start,
                            end = end,
                            label = label,
                            peakMbps = peakFor(start),
                            title = "$label, ${dayFormat.format(Date(start))}",
                            report = report
                        )
                    )
                }
            }
            HistoryRange.MONTH -> {
                for (daysAgo in 29 downTo 0) {
                    calendar.timeInMillis = dayStart
                    calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
                    val start = calendar.timeInMillis
                    val label = "${calendar.get(Calendar.DAY_OF_MONTH)}.${calendar.get(Calendar.MONTH) + 1}"
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                    val end = minOf(calendar.timeInMillis, now)
                    val report = reportsByDay[start]
                    result.add(
                        buildPoint(
                            start = start,
                            end = end,
                            label = label,
                            peakMbps = peakFor(start),
                            title = dayFormat.format(Date(start)),
                            report = report
                        )
                    )
                }
            }
            HistoryRange.YEAR -> {
                for (monthsAgo in 11 downTo 0) {
                    calendar.timeInMillis = dayStart
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    calendar.add(Calendar.MONTH, -monthsAgo)
                    val start = calendar.timeInMillis
                    val label = monthFormat.format(Date(start))
                        .trimEnd('.')
                        .replaceFirstChar { it.uppercase() }
                    val monthPeak = monthPeak(start)
                    calendar.add(Calendar.MONTH, 1)
                    val end = minOf(calendar.timeInMillis, now)
                    val yearTitle = fullMonthFormat.format(Date(start))
                        .replaceFirstChar { it.uppercase() }
                    result.add(buildPoint(start, end, label, monthPeak, title = yearTitle))
                }
            }
        }
        return result
    }

    private fun buildPoint(
        start: Long,
        end: Long,
        label: String,
        peakMbps: Float,
        title: String = label,
        report: DailyReport? = null
    ): HistoryPoint {
        if (end <= start) {
            return HistoryPoint(
                label = label,
                startMillis = start,
                peakMbps = peakMbps,
                title = title,
                pingMs = report?.latencyMs,
                transport = report?.transport
            )
        }
        val wifi = queryDevice(ConnectivityManager.TYPE_WIFI, start, end)
        val mobile = queryDevice(ConnectivityManager.TYPE_MOBILE, start, end)
        return HistoryPoint(
            label = label,
            startMillis = start,
            wifiBytes = wifi,
            mobileBytes = mobile,
            peakMbps = peakMbps,
            title = title,
            pingMs = report?.latencyMs,
            transport = report?.transport
        )
    }

    /** Saves an automatic network check for yesterday and for today late in the evening. */
    @Synchronized
    fun ensureDailyReports(): Boolean {
        val now = System.currentTimeMillis()
        val today = startOfTodayMillis()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = today
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = calendar.timeInMillis
        val clock = Calendar.getInstance()
        val hour = clock.get(Calendar.HOUR_OF_DAY)
        val minute = clock.get(Calendar.MINUTE)
        val existing = dailyReports().associateBy { it.dayStart }.toMutableMap()
        val targets = ArrayList<Long>()
        if (!existing.containsKey(yesterday)) targets.add(yesterday)
        if (hour >= 23 && minute >= 30 && !existing.containsKey(today)) targets.add(today)
        if (targets.isEmpty()) return false
        val diag = networkDiagnostics()
        val latency = probeLatency()
        val temperature = temperatureC()
        for (dayStart in targets) {
            val dayEnd = Calendar.getInstance().apply {
                timeInMillis = dayStart
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            val end = minOf(dayEnd, now)
            val wifi = queryDevice(ConnectivityManager.TYPE_WIFI, dayStart, end)
            val mobile = queryDevice(ConnectivityManager.TYPE_MOBILE, dayStart, end)
            existing[dayStart] = DailyReport(
                dayStart = dayStart,
                title = SimpleDateFormat("d MMMM", Locale("ru")).format(Date(dayStart)),
                transport = diag.transport,
                networkName = diag.networkName,
                operatorName = diag.operatorName,
                isMetered = diag.isMetered,
                latencyMs = latency,
                linkSpeedMbps = diag.linkSpeedMbps,
                wifiBytes = wifi,
                mobileBytes = mobile,
                peakMbps = peakFor(dayStart),
                temperatureC = temperature
            )
        }
        saveReports(existing.values.sortedBy { it.dayStart }.takeLast(MAX_DAILY_REPORTS))
        return true
    }

    fun dailyReports(): List<DailyReport> {
        val raw = prefs.getString(KEY_DAILY_REPORTS, null) ?: return emptyList()
        val result = ArrayList<DailyReport>()
        try {
            val array = JSONArray(raw)
            for (index in 0 until array.length()) {
                val json = array.optJSONObject(index) ?: continue
                val transport = json.optString("transport")
                if (transport.isBlank()) continue
                result.add(
                    DailyReport(
                        dayStart = json.optLong("dayStart"),
                        title = json.optString("title"),
                        transport = transport,
                        networkName = json.optString("networkName").takeIf { it.isNotBlank() },
                        operatorName = json.optString("operatorName").takeIf { it.isNotBlank() },
                        isMetered = json.optBoolean("isMetered"),
                        latencyMs = if (json.has("latencyMs") && !json.isNull("latencyMs")) json.optLong("latencyMs") else null,
                        linkSpeedMbps = json.optInt("linkSpeedMbps"),
                        wifiBytes = json.optLong("wifiBytes"),
                        mobileBytes = json.optLong("mobileBytes"),
                        peakMbps = json.optDouble("peakMbps", 0.0).toFloat(),
                        temperatureC = if (json.has("temperatureC") && !json.isNull("temperatureC")) json.optDouble("temperatureC").toFloat() else null
                    )
                )
            }
        } catch (throwable: Throwable) {
            return emptyList()
        }
        return result.sortedBy { it.dayStart }
    }

    private fun saveReports(reports: List<DailyReport>) {
        val array = JSONArray()
        for (report in reports) {
            val json = JSONObject()
            json.put("dayStart", report.dayStart)
            json.put("title", report.title)
            json.put("transport", report.transport)
            json.put("networkName", report.networkName ?: "")
            json.put("operatorName", report.operatorName ?: "")
            json.put("isMetered", report.isMetered)
            if (report.latencyMs != null) json.put("latencyMs", report.latencyMs) else json.put("latencyMs", JSONObject.NULL)
            json.put("linkSpeedMbps", report.linkSpeedMbps)
            json.put("wifiBytes", report.wifiBytes)
            json.put("mobileBytes", report.mobileBytes)
            json.put("peakMbps", (report.peakMbps * 100).toInt() / 100.0)
            if (report.temperatureC != null) json.put("temperatureC", report.temperatureC.toDouble()) else json.put("temperatureC", JSONObject.NULL)
            array.put(json)
        }
        prefs.edit().putString(KEY_DAILY_REPORTS, array.toString()).apply()
    }

    /** Battery temperature in Celsius. Falls back to the warmest readable thermal zone. */
    @Suppress("DEPRECATION")
    fun temperatureC(): Float? {
        try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
            if (tenths > 0) return tenths / 10f
        } catch (throwable: Throwable) {
            // Fall through to thermal zones.
        }
        return thermalZoneTemperatureC()
    }

    private fun thermalZoneTemperatureC(): Float? {
        return try {
            val zones = java.io.File("/sys/class/thermal")
                .listFiles { file -> file.name.startsWith("thermal_zone") }
                ?: return null
            var bestRelevant: Float? = null
            var bestAny: Float? = null
            for (zone in zones) {
                val raw = try {
                    java.io.File(zone, "temp").readText().trim().toFloatOrNull()
                } catch (throwable: Throwable) {
                    null
                } ?: continue
                val celsius = if (raw > 1000f) raw / 1000f else raw
                if (celsius !in 1f..120f) continue
                val type = try {
                    java.io.File(zone, "type").readText().trim().lowercase()
                } catch (throwable: Throwable) {
                    ""
                }
                val relevant = type.contains("cpu") || type.contains("soc") ||
                    type.contains("battery") || type.contains("gpu") || type.contains("ap")
                bestAny = maxOf(bestAny ?: celsius, celsius)
                if (relevant) {
                    bestRelevant = maxOf(bestRelevant ?: celsius, celsius)
                }
            }
            bestRelevant ?: bestAny
        } catch (throwable: Throwable) {
            null
        }
    }

    /** Remembers the best speed seen today, so history can show a speed peak per day. */
    fun updatePeak(mbps: Float) {
        if (mbps <= 0f) return
        val key = peakKey(System.currentTimeMillis())
        if (mbps > prefs.getFloat(key, 0f)) {
            prefs.edit().putFloat(key, mbps).apply()
        }
    }

    private fun peakKey(time: Long): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = time
        return "peak_${calendar.get(Calendar.YEAR)}_${calendar.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun peakFor(time: Long): Float = prefs.getFloat(peakKey(time), 0f)

    private fun monthPeak(monthStart: Long): Float {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = monthStart
        val month = calendar.get(Calendar.MONTH)
        var best = 0f
        while (calendar.get(Calendar.MONTH) == month) {
            best = maxOf(best, peakFor(calendar.timeInMillis))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return best
    }

    @Suppress("DEPRECATION")
    fun networkDiagnostics(): NetworkDiag {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkDiag()
        val network = try {
            cm.activeNetwork
        } catch (throwable: Throwable) {
            null
        }
        val caps = try {
            if (network != null) cm.getNetworkCapabilities(network) else null
        } catch (throwable: Throwable) {
            null
        } ?: return NetworkDiag()

        val hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val hasCell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val hasVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val hasEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val transport = when {
            hasWifi -> "Wi-Fi"
            hasCell -> "Мобильная сеть"
            hasEthernet -> "Ethernet"
            hasVpn -> "VPN"
            else -> "Другая сеть"
        }
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        var linkMbps = caps.linkDownstreamBandwidthKbps / 1000

        var networkName: String? = null
        var band: String? = null
        var signal = -1
        var rssi = 0
        if (hasWifi) {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            try {
                val info = wifi?.connectionInfo
                if (info != null) {
                    val ssid = info.ssid?.trim('"')
                    if (!ssid.isNullOrBlank() && !ssid.contains("unknown", ignoreCase = true)) {
                        networkName = ssid
                    }
                    if (info.linkSpeed > 0) linkMbps = info.linkSpeed
                    rssi = info.rssi
                    if (rssi in -120..0) {
                        signal = WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
                    }
                    band = when {
                        info.frequency in 2400..2500 -> "2,4 ГГц"
                        info.frequency in 4900..5900 -> "5 ГГц"
                        info.frequency >= 5900 -> "6 ГГц"
                        else -> null
                    }
                }
            } catch (throwable: Throwable) {
                // Connection info is not available without extra permissions.
            }
        }

        var operatorName: String? = null
        if (hasCell) {
            val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            operatorName = try {
                telephony?.networkOperatorName?.takeIf { it.isNotBlank() }
            } catch (throwable: Throwable) {
                null
            }
        }

        val link = try {
            cm.getLinkProperties(network)
        } catch (throwable: Throwable) {
            null
        }
        val ipv4 = link?.linkAddresses
            ?.mapNotNull { address -> (address.address as? Inet4Address)?.hostAddress }
            ?.filter { !it.startsWith("127.") }
            ?: emptyList()
        val ipv6 = link?.linkAddresses
            ?.mapNotNull { address -> (address.address as? Inet6Address)?.hostAddress?.substringBefore('%') }
            ?.filter { !it.equals("::1", ignoreCase = true) }
            ?: emptyList()
        val dns = link?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()

        return NetworkDiag(
            transport = transport,
            networkName = networkName,
            operatorName = operatorName,
            isMetered = metered,
            isVpn = hasVpn,
            linkSpeedMbps = linkMbps,
            band = band,
            wifiSignal = signal,
            rssiDbm = rssi,
            ipv4 = ipv4,
            ipv6 = ipv6,
            dns = dns
        )
    }

    /** Measures a real request in milliseconds. Returns null when the network does not answer. */
    fun probeLatency(): Long? {
        var connection: HttpURLConnection? = null
        return try {
            val start = SystemClock.elapsedRealtime()
            connection = (URL(LATENCY_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "HEAD"
                useCaches = false
            }
            val code = connection.responseCode
            val elapsed = SystemClock.elapsedRealtime() - start
            if (code in 200..399) elapsed else null
        } catch (throwable: Throwable) {
            null
        } finally {
            try {
                connection?.disconnect()
            } catch (throwable: Throwable) {
                // Ignore close errors.
            }
        }
    }

    /** Reads the latest GitHub release. Returns null when the network or the API does not answer. */
    fun fetchLatestRelease(): UpdateInfo? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TrafficFlow")
                useCaches = false
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim()
            if (tag.isEmpty()) return null
            val releaseUrl = json.optString("html_url")
            var apkUrl: String? = null
            var apkSize = 0L
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }
            if (apkUrl.isNullOrBlank()) apkUrl = releaseUrl
            UpdateInfo(
                version = tag.trimStart('v', 'V'),
                notes = json.optString("body").trim(),
                apkUrl = apkUrl ?: releaseUrl,
                releaseUrl = releaseUrl,
                sizeBytes = apkSize
            )
        } catch (throwable: Throwable) {
            null
        } finally {
            try {
                connection?.disconnect()
            } catch (throwable: Throwable) {
                // Ignore close errors.
            }
        }
    }

    /**
     * Downloads the release APK into internal storage and reports live progress.
     * Returns the saved file path, or null when the download fails.
     */
    fun downloadApk(
        url: String,
        fileName: String,
        onProgress: (downloaded: Long, total: Long, speedBytesPerSec: Long) -> Unit
    ): String? {
        val dir = File(context.filesDir, "updates").apply { mkdirs() }
        // Only the newest APK is kept, so old downloads do not pile up.
        dir.listFiles()?.forEach { file ->
            if (file.name != fileName && !file.name.endsWith(".part")) file.delete()
        }
        val outFile = File(dir, fileName)
        val temp = File(dir, "$fileName.part")
        var connection: HttpURLConnection? = null
        return try {
            var current = URL(url)
            var redirects = 0
            while (true) {
                connection = (current.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "TrafficFlow")
                }
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location") ?: return null
                    connection.disconnect()
                    current = URL(current, location)
                    redirects += 1
                    if (redirects > 6) return null
                    continue
                }
                if (code !in 200..299) return null
                break
            }
            val conn = connection ?: return null
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: 0L
            val started = SystemClock.elapsedRealtime()
            var downloaded = 0L
            var lastReport = 0L
            conn.inputStream.use { source ->
                temp.outputStream().use { target ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        target.write(buffer, 0, read)
                        downloaded += read
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastReport >= 140L) {
                            lastReport = now
                            val seconds = ((now - started).coerceAtLeast(1L)) / 1000f
                            onProgress(downloaded, total, (downloaded / seconds).toLong())
                        }
                    }
                }
            }
            if (downloaded <= 0L) {
                temp.delete()
                return null
            }
            if (outFile.exists()) outFile.delete()
            if (!temp.renameTo(outFile)) {
                temp.delete()
                return null
            }
            onProgress(downloaded, if (total > 0L) total else downloaded, 0L)
            outFile.absolutePath
        } catch (throwable: Throwable) {
            temp.delete()
            null
        } finally {
            try {
                connection?.disconnect()
            } catch (throwable: Throwable) {
                // Ignore close errors.
            }
        }
    }

    /** Compares dotted versions like 1.8.0 and 1.7. Returns true when remote is newer. */
    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = versionParts(remote)
        val currentParts = versionParts(current)
        val size = maxOf(remoteParts.size, currentParts.size)
        for (index in 0 until size) {
            val left = remoteParts.getOrElse(index) { 0 }
            val right = currentParts.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    private fun versionParts(version: String): List<Int> =
        version.trim().trimStart('v', 'V')
            .substringBefore('-')
            .split('.')
            .mapNotNull { it.trim().toIntOrNull() }

    fun startOfMonthMillis(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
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
        if (uid == SYSTEM_UID) {
            return AppUsage(
                packageName = "system",
                label = "Системные службы",
                bytes = mobileBytes + wifiBytes,
                mobileBytes = mobileBytes,
                wifiBytes = wifiBytes,
                icon = null
            )
        }
        val packages = packageManager.getPackagesForUid(uid)
        val candidates = packages?.filter { it != ownPackage }.orEmpty()
        // Some uids share several packages. Pick the first one that is really installed.
        var packageName: String? = null
        var info: android.content.pm.ApplicationInfo? = null
        for (candidate in candidates) {
            try {
                info = packageManager.getApplicationInfo(candidate, 0)
                packageName = candidate
                break
            } catch (throwable: Throwable) {
                // Try the next package of this uid.
            }
        }
        if (packageName == null || info == null) {
            // Android 11+ hides packages without QUERY_ALL_PACKAGES, and another user
            // profile can own the uid. Do not claim the app was removed.
            val hidden = packages != null && packages.isNotEmpty()
            return AppUsage(
                packageName = "uid:$uid",
                label = if (hidden) "Приложение (uid $uid)" else "Другое приложение (uid $uid)",
                bytes = mobileBytes + wifiBytes,
                mobileBytes = mobileBytes,
                wifiBytes = wifiBytes,
                icon = null
            )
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
        // On some Android versions the mobile query fails with a null subscriber id.
        // Try null first, then an empty id.
        for (subscriberId in SUBSCRIBER_IDS) {
            val local = HashMap<Int, Long>()
            var stats: NetworkStats? = null
            try {
                stats = manager.querySummary(type, subscriberId, start, end)
                val bucket = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(bucket)
                    val bytes = bucket.rxBytes + bucket.txBytes
                    local[bucket.uid] = (local[bucket.uid] ?: 0L) + bytes
                }
            } catch (throwable: Throwable) {
                local.clear()
            } finally {
                try {
                    stats?.close()
                } catch (throwable: Throwable) {
                    // Ignore close errors.
                }
            }
            if (local.isNotEmpty()) {
                for ((uid, bytes) in local) {
                    target[uid] = (target[uid] ?: 0L) + bytes
                }
                return
            }
        }
    }

    private fun queryDevice(type: Int, start: Long, end: Long): Long {
        val manager = statsManager ?: return 0L
        for (subscriberId in SUBSCRIBER_IDS) {
            try {
                val bucket = manager.querySummaryForDevice(type, subscriberId, start, end)
                if (bucket != null) {
                    val bytes = bucket.rxBytes + bucket.txBytes
                    if (bytes > 0L) return bytes
                }
            } catch (throwable: Throwable) {
                // Try the next subscriber id variant.
            }
        }
        return 0L
    }

    private fun readTotalRx(): Long = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)

    private fun readTotalTx(): Long = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)

    companion object {
        private const val KEY_QUOTA = "monthly_quota_bytes"
        private const val KEY_DISMISSED_UPDATE = "dismissed_update_version"
        private const val KEY_AUTO_UPDATE = "auto_update_check"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check"
        private const val KEY_DAILY_REPORTS = "daily_reports"
        private const val MAX_DAILY_REPORTS = 62
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/prostosok35-cmd/traffic-flow/releases/latest"
        private const val SYSTEM_UID = -1
        private val SUBSCRIBER_IDS: List<String?> = listOf(null, "")
        private const val KEY_RECORD = "record_mbps"
        private const val KEY_ONBOARDING = "onboarding_seen"
        private const val KEY_OVERLAY = "overlay_enabled"
        private const val KEY_NOTIFICATION = "notification_enabled"
        private const val KEY_TEMPERATURE = "show_temperature"
        private const val KEY_SHOW_PING = "show_ping"
        private const val KEY_OVERLAY_MODE = "overlay_mode"
        private const val KEY_OVERLAY_X = "overlay_x"
        private const val KEY_OVERLAY_Y = "overlay_y"
        private const val DEFAULT_QUOTA = 50L * 1024L * 1024L * 1024L
        private const val HOUR_MS = 60L * 60L * 1000L
        private const val LATENCY_URL = "https://connectivitycheck.gstatic.com/generate_204"
        const val MODE_BOTH = 0
        const val MODE_SPEED = 1
        const val MODE_TOTAL = 2
    }
}
