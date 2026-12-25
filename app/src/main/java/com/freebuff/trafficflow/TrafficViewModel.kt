package com.freebuff.trafficflow

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freebuff.trafficflow.data.AppUsage
import com.freebuff.trafficflow.data.DailyReport
import com.freebuff.trafficflow.data.DownloadPhase
import com.freebuff.trafficflow.data.DownloadState
import com.freebuff.trafficflow.data.HistoryPoint
import com.freebuff.trafficflow.data.HistoryRange
import com.freebuff.trafficflow.data.NetworkDiag
import com.freebuff.trafficflow.data.SpeedTier
import com.freebuff.trafficflow.data.SvixWebhookNotifier
import com.freebuff.trafficflow.data.TierSmoother
import com.freebuff.trafficflow.data.TrafficRepository
import com.freebuff.trafficflow.data.UpdateInfo
import com.freebuff.trafficflow.data.UsageTotals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DashboardState(
    val mbps: Float = 0f,
    val rxMbps: Float = 0f,
    val txMbps: Float = 0f,
    val history: List<Float> = List(HistorySize) { 0f },
    val peakMbps: Float = 0f,
    val sessionBytes: Long = 0L,
    val totals: UsageTotals = UsageTotals(),
    val apps: List<AppUsage> = emptyList(),
    val hasAccess: Boolean = false,
    val quotaBytes: Long = 50L * 1024L * 1024L * 1024L,
    val tier: SpeedTier = SpeedTier.IDLE,
    val recordMbps: Float = 0f,
    val showOnboarding: Boolean = false,
    val overlayEnabled: Boolean = false,
    val notificationEnabled: Boolean = true,
    val overlayMode: Int = 0,
    val trafficHistory: List<HistoryPoint> = emptyList(),
    val historyRange: HistoryRange = HistoryRange.WEEK,
    val historyLoading: Boolean = false,
    val diag: NetworkDiag? = null,
    val latencyMs: Long? = null,
    val pingInProgress: Boolean = false,
    val temperatureC: Float? = null,
    val showTemperature: Boolean = true,
    val showPing: Boolean = true,
    val pingMs: Long? = null,
    val pingHistory: List<Long> = emptyList(),
    val dailyReports: List<DailyReport> = emptyList(),
    val update: UpdateInfo? = null,
    val updateChecking: Boolean = false,
    val updateMessage: String? = null,
    val autoUpdateCheck: Boolean = true,
    val download: DownloadState = DownloadState(),
    val settingsOpen: Boolean = false,
    val overlayPermission: Boolean = false,
    val notificationPermission: Boolean = false,
    val installPermission: Boolean = false
)

const val HistorySize = 60
const val PING_HISTORY_SIZE = 24
private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L

class TrafficViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TrafficRepository(application)

    private val webhooks = SvixWebhookNotifier(application)

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private var lastUsageRefresh: Long = 0L
    private var lastHistoryRefresh: Long = 0L
    private var lastDailyCheck: Long = 0L
    private var tickCount: Long = 0L
    private var downloadJob: Job? = null
    private val tierSmoother = TierSmoother()

    private val app: Application get() = getApplication()

    init {
        _state.update {
            it.copy(
                hasAccess = repository.hasUsageAccess(),
                quotaBytes = repository.quotaBytes,
                recordMbps = repository.recordMbps,
                showOnboarding = !repository.onboardingSeen,
                overlayEnabled = repository.overlayEnabled,
                notificationEnabled = repository.notificationEnabled,
                overlayMode = repository.overlayMode,
                showTemperature = repository.showTemperature,
                showPing = repository.showPing,
                autoUpdateCheck = repository.autoUpdateCheck,
                overlayPermission = hasOverlayPermission(),
                notificationPermission = hasNotificationPermission(),
                installPermission = canInstallPackages()
            )
        }
        viewModelScope.launch {
            while (isActive) {
                val sample = repository.sample()
                val mbps = sample.totalBytesPerSec / 125_000f
                val temperature = withContext(Dispatchers.IO) { repository.temperatureC() }
                val tier = tierSmoother.update(mbps, SystemClock.elapsedRealtime())
                repository.updatePeak(mbps)
                if (mbps > repository.recordMbps) {
                    repository.recordMbps = mbps
                }
                _state.update { current ->
                    val history = (current.history + mbps).takeLast(HistorySize)
                    current.copy(
                        mbps = mbps,
                        rxMbps = sample.rxBytesPerSec / 125_000f,
                        txMbps = sample.txBytesPerSec / 125_000f,
                        history = history,
                        peakMbps = maxOf(current.peakMbps, mbps),
                        sessionBytes = current.sessionBytes + sample.bytes,
                        tier = tier,
                        recordMbps = maxOf(current.recordMbps, mbps),
                        temperatureC = temperature
                    )
                }
                tickCount += 1
                if (tickCount % 5L == 0L) {
                    val ping = withContext(Dispatchers.IO) { repository.probeLatency() }
                    _state.update { current ->
                        current.copy(
                            pingMs = ping,
                            pingHistory = if (ping != null) {
                                (current.pingHistory + ping).takeLast(PING_HISTORY_SIZE)
                            } else {
                                current.pingHistory
                            },
                            latencyMs = ping ?: current.latencyMs
                        )
                    }
                }
                val now = System.currentTimeMillis()
                if (now - lastUsageRefresh > 20_000L) {
                    refreshUsage()
                }
                if (now - lastDailyCheck > 60_000L) {
                    lastDailyCheck = now
                    val changed = withContext(Dispatchers.IO) { repository.ensureDailyReports() }
                    if (changed) {
                        val reports = withContext(Dispatchers.IO) { repository.dailyReports() }
                        _state.update { it.copy(dailyReports = reports) }
                        loadHistory(_state.value.historyRange)
                    }
                }
                delay(1000L)
            }
        }
        refreshUsage()
        loadHistory(_state.value.historyRange)
        runDiagnostics()
        maybeAutoCheck()
        viewModelScope.launch {
            val reports = withContext(Dispatchers.IO) {
                repository.ensureDailyReports()
                repository.dailyReports()
            }
            lastDailyCheck = System.currentTimeMillis()
            _state.update { it.copy(dailyReports = reports) }
        }
    }

    /** Automatic check runs at start and on return, but not more than once every 6 hours. */
    private fun maybeAutoCheck() {
        if (!repository.autoUpdateCheck) return
        val now = System.currentTimeMillis()
        if (now - repository.lastUpdateCheck < AUTO_CHECK_INTERVAL_MS) return
        checkUpdate(manual = false)
    }

    /** Asks GitHub for the latest release. Manual checks always show a result in settings. */
    fun checkUpdate(manual: Boolean = false) {
        if (_state.value.updateChecking) return
        viewModelScope.launch {
            _state.update { it.copy(updateChecking = true, updateMessage = null) }
            val release = withContext(Dispatchers.IO) { repository.fetchLatestRelease() }
            repository.lastUpdateCheck = System.currentTimeMillis()
            val current = BuildConfig.VERSION_NAME
            if (release == null) {
                _state.update {
                    it.copy(
                        updateChecking = false,
                        updateMessage = if (manual) "Не удалось проверить обновление. Проверьте интернет и попробуйте снова." else null
                    )
                }
                return@launch
            }
            if (!repository.isNewerVersion(release.version, current)) {
                _state.update {
                    it.copy(
                        updateChecking = false,
                        update = null,
                        updateMessage = if (manual) "У вас последняя версия — $current" else null
                    )
                }
                return@launch
            }
            if (!manual && repository.dismissedUpdateVersion == release.version) {
                _state.update { it.copy(updateChecking = false) }
                return@launch
            }
            _state.update {
                it.copy(
                    updateChecking = false,
                    update = release,
                    updateMessage = if (manual) "Доступна новая версия ${release.version}" else null
                )
            }
        }
    }

    fun dismissUpdate() {
        val download = _state.value.download
        // Keep the release info while the download panel needs it for retry.
        if (download.phase == DownloadPhase.DOWNLOADING || download.phase == DownloadPhase.DONE) return
        val version = _state.value.update?.version ?: return
        repository.dismissedUpdateVersion = version
        _state.update { it.copy(update = null) }
    }

    fun setAutoUpdateCheck(enabled: Boolean) {
        repository.autoUpdateCheck = enabled
        _state.update { it.copy(autoUpdateCheck = enabled) }
    }

    fun openSettings() {
        _state.update {
            it.copy(
                settingsOpen = true,
                overlayPermission = hasOverlayPermission(),
                notificationPermission = hasNotificationPermission(),
                installPermission = canInstallPackages()
            )
        }
    }

    fun closeSettings() {
        _state.update { it.copy(settingsOpen = false) }
    }

    /** Starts the in-app download and streams progress into the animated panel. */
    fun startDownload() {
        val info = _state.value.update ?: return
        if (_state.value.download.phase == DownloadPhase.DOWNLOADING) return
        downloadJob?.cancel()
        _state.update {
            it.copy(
                download = DownloadState(
                    phase = DownloadPhase.DOWNLOADING,
                    version = info.version,
                    totalBytes = info.sizeBytes
                )
            )
        }
        downloadJob = viewModelScope.launch {
            var lastEmit = 0L
            val path = withContext(Dispatchers.IO) {
                repository.downloadApk(info.apkUrl, "TrafficFlow-${info.version}.apk") { downloaded, total, speed ->
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastEmit >= 110L) {
                        lastEmit = now
                        _state.update { current ->
                            val base = current.download
                            val totalBytes = if (total > 0L) total else base.totalBytes
                            val progress = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            current.copy(
                                download = base.copy(
                                    phase = DownloadPhase.DOWNLOADING,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    progress = progress,
                                    speedBytesPerSec = speed
                                )
                            )
                        }
                    }
                }
            }
            if (path != null) {
                _state.update { current ->
                    val total = current.download.totalBytes.takeIf { it > 0L } ?: current.download.downloadedBytes
                    current.copy(
                        download = current.download.copy(
                            phase = DownloadPhase.DONE,
                            progress = 1f,
                            downloadedBytes = total,
                            totalBytes = total,
                            speedBytesPerSec = 0L,
                            filePath = path
                        )
                    )
                }
            } else {
                _state.update { current ->
                    current.copy(
                        download = current.download.copy(
                            phase = DownloadPhase.ERROR,
                            speedBytesPerSec = 0L,
                            message = "Не удалось скачать файл. Проверьте интернет и попробуйте снова."
                        )
                    )
                }
            }
        }
    }

    fun retryDownload() {
        _state.update { it.copy(download = DownloadState()) }
        startDownload()
    }

    fun dismissDownload() {
        if (_state.value.download.phase == DownloadPhase.DOWNLOADING) return
        _state.update { it.copy(download = DownloadState()) }
    }

    fun refreshPermissions() {
        _state.update {
            it.copy(
                hasAccess = repository.hasUsageAccess(),
                overlayEnabled = repository.overlayEnabled,
                notificationEnabled = repository.notificationEnabled,
                overlayMode = repository.overlayMode,
                showTemperature = repository.showTemperature,
                showPing = repository.showPing,
                overlayPermission = hasOverlayPermission(),
                notificationPermission = hasNotificationPermission(),
                installPermission = canInstallPackages()
            )
        }
    }

    private fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(app)

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun canInstallPackages(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return app.packageManager.canRequestPackageInstalls()
    }

    fun refreshUsage() {
        lastUsageRefresh = System.currentTimeMillis()
        viewModelScope.launch {
            val hasAccess = repository.hasUsageAccess()
            if (!hasAccess) {
                _state.update {
                    it.copy(
                        hasAccess = false,
                        totals = UsageTotals(),
                        apps = emptyList(),
                        trafficHistory = emptyList(),
                        historyLoading = false
                    )
                }
                return@launch
            }
            val totals = withContext(Dispatchers.IO) { repository.monthTotals() }
            val apps = withContext(Dispatchers.IO) { repository.topApps(8) }
            _state.update {
                it.copy(
                    hasAccess = true,
                    totals = totals,
                    apps = apps,
                    quotaBytes = repository.quotaBytes
                )
            }
            val quota = repository.quotaBytes
            if (quota > 0L && totals.totalBytes > quota) {
                withContext(Dispatchers.IO) {
                    webhooks.notifyLimitExceeded(quota, totals)
                }
            }
            if (System.currentTimeMillis() - lastHistoryRefresh > 60_000L) {
                val range = _state.value.historyRange
                val points = withContext(Dispatchers.IO) { repository.history(range) }
                lastHistoryRefresh = System.currentTimeMillis()
                _state.update { current ->
                    if (current.historyRange == range) {
                        current.copy(trafficHistory = points, historyLoading = false)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun selectHistoryRange(range: HistoryRange) {
        _state.update { it.copy(historyRange = range, historyLoading = true) }
        loadHistory(range)
    }

    private fun loadHistory(range: HistoryRange) {
        if (!repository.hasUsageAccess()) {
            _state.update { it.copy(trafficHistory = emptyList(), historyLoading = false) }
            return
        }
        viewModelScope.launch {
            val points = withContext(Dispatchers.IO) { repository.history(range) }
            lastHistoryRefresh = System.currentTimeMillis()
            _state.update { current ->
                if (current.historyRange == range) {
                    current.copy(trafficHistory = points, historyLoading = false)
                } else {
                    current
                }
            }
        }
    }

    fun runDiagnostics() {
        if (_state.value.pingInProgress) return
        viewModelScope.launch {
            _state.update { it.copy(pingInProgress = true) }
            val diag = withContext(Dispatchers.IO) { repository.networkDiagnostics() }
            val latency = withContext(Dispatchers.IO) { repository.probeLatency() }
            _state.update {
                it.copy(
                    diag = diag,
                    latencyMs = latency,
                    pingInProgress = false
                )
            }
        }
    }

    fun setQuota(bytes: Long) {
        repository.quotaBytes = bytes
        _state.update { it.copy(quotaBytes = bytes) }
    }

    fun setOverlayEnabled(enabled: Boolean) {
        repository.overlayEnabled = enabled
        _state.update { it.copy(overlayEnabled = enabled) }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        repository.notificationEnabled = enabled
        _state.update { it.copy(notificationEnabled = enabled) }
    }

    fun setShowTemperature(enabled: Boolean) {
        repository.showTemperature = enabled
        _state.update { it.copy(showTemperature = enabled) }
    }

    fun setShowPing(enabled: Boolean) {
        repository.showPing = enabled
        _state.update { it.copy(showPing = enabled) }
    }

    fun setOverlayMode(mode: Int) {
        repository.overlayMode = mode
        _state.update { it.copy(overlayMode = mode) }
    }

    fun dismissOnboarding() {
        repository.onboardingSeen = true
        _state.update { it.copy(showOnboarding = false) }
    }

    fun onResume() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    hasAccess = repository.hasUsageAccess(),
                    overlayEnabled = repository.overlayEnabled,
                    notificationEnabled = repository.notificationEnabled,
                    overlayMode = repository.overlayMode,
                    showTemperature = repository.showTemperature,
                    showPing = repository.showPing,
                    quotaBytes = repository.quotaBytes,
                    autoUpdateCheck = repository.autoUpdateCheck,
                    overlayPermission = hasOverlayPermission(),
                    notificationPermission = hasNotificationPermission(),
                    installPermission = canInstallPackages()
                )
            }
            refreshUsage()
            runDiagnostics()
            maybeAutoCheck()
            loadHistory(_state.value.historyRange)
            viewModelScope.launch {
                val reports = withContext(Dispatchers.IO) {
                    repository.ensureDailyReports()
                    repository.dailyReports()
                }
                lastDailyCheck = System.currentTimeMillis()
                _state.update { it.copy(dailyReports = reports) }
            }
        }
    }
}
