package com.freebuff.trafficflow.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.freebuff.trafficflow.MainActivity
import com.freebuff.trafficflow.R
import com.freebuff.trafficflow.data.SpeedTier
import com.freebuff.trafficflow.data.TierSmoother
import com.freebuff.trafficflow.data.TrafficRepository
import com.freebuff.trafficflow.data.UsageTotals
import com.freebuff.trafficflow.ui.formatBytes
import com.freebuff.trafficflow.ui.formatSpeed
import com.freebuff.trafficflow.ui.formatTemp
import com.freebuff.trafficflow.ui.tierAccentArgb
import com.freebuff.trafficflow.ui.overlay.TrafficBubble
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel

/**
 * Keeps live numbers outside the app: a floating pill and the status bar card.
 */
class TrafficMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var repository: TrafficRepository
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private var bubble: TrafficBubble? = null
    private var totals = UsageTotals()
    private var lastTotalsRefresh = 0L
    private var lastDailyCheck = 0L
    private var lastPingCheck = 0L
    private var pingMs: Long? = null
    private var speedMbps = 0f
    private val tierSmoother = TierSmoother()
    private var heldTier: SpeedTier = SpeedTier.IDLE
    private var tickJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        repository = TrafficRepository(applicationContext)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE_TEMP) {
            repository.showTemperature = !repository.showTemperature
        }
        if (!repository.overlayEnabled && !repository.notificationEnabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        val quiet = !repository.notificationEnabled
        startForeground(
            NOTIFICATION_ID,
            buildNotification("${formatSpeed(speedMbps)} Мбит/с", quiet = quiet)
        )
        applyOverlay()
        if (tickJob == null) {
            tickJob = scope.launch {
                while (isActive) {
                    tick()
                    delay(1000L)
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        tickJob?.cancel()
        scope.cancel()
        bubble?.remove()
        bubble = null
        super.onDestroy()
    }

    private fun applyOverlay() {
        val wantsOverlay = repository.overlayEnabled
        if (!wantsOverlay || !Settings.canDrawOverlays(this)) {
            bubble?.remove()
            return
        }
        if (bubble == null) {
            bubble = TrafficBubble(
                context = this,
                onTap = { openApp() },
                onMoved = { x, y ->
                    repository.overlayX = x
                    repository.overlayY = y
                }
            ).also { it.place(repository.overlayX, repository.overlayY) }
        }
        bubble?.show()
    }

    private suspend fun tick() {
        val sample = repository.sample()
        speedMbps = sample.totalBytesPerSec / 125_000f
        heldTier = tierSmoother.update(speedMbps, android.os.SystemClock.elapsedRealtime())
        repository.updatePeak(speedMbps)
        if (System.currentTimeMillis() - lastTotalsRefresh > 15_000L) {
            lastTotalsRefresh = System.currentTimeMillis()
            scope.launch {
                totals = withContext(Dispatchers.IO) {
                    if (repository.hasUsageAccess()) repository.monthTotals() else UsageTotals()
                }
            }
        }
        val temperature = if (repository.showTemperature) {
            withContext(Dispatchers.IO) { repository.temperatureC() }
        } else {
            null
        }
        val now = System.currentTimeMillis()
        if (now - lastDailyCheck > 60_000L) {
            lastDailyCheck = now
            scope.launch(Dispatchers.IO) {
                runCatching { repository.ensureDailyReports() }
            }
        }
        if (repository.showPing && now - lastPingCheck > 30_000L) {
            lastPingCheck = now
            scope.launch {
                pingMs = withContext(Dispatchers.IO) { repository.probeLatency() }
            }
        }
        updateBubble(temperature)
        updateNotification(temperature)
    }

    private fun pingText(): String? =
        if (repository.showPing) pingMs?.let { "пинг $it мс" } else null

    private fun updateBubble(temperature: Float?) {
        val view = bubble ?: return
        val mode = repository.overlayMode
        val tempText = temperature?.let { formatTemp(it) }
        val ping = pingText()
        val detail = when {
            mode == 1 -> listOfNotNull(tempText, ping).joinToString(" · ")
            !repository.hasUsageAccess() -> "нет доступа к статистике"
            else -> listOfNotNull("за месяц ${formatBytes(totals.totalBytes)}", tempText, ping)
                .joinToString(" · ")
        }
        view.showSpeedOnly(mode != 2)
        view.showDetailOnly(mode != 1 || !tempText.isNullOrBlank() || !ping.isNullOrBlank())
        view.update(
            speed = "${formatSpeed(speedMbps)} Мбит/с",
            detail = detail,
            accent = tierAccentArgb(heldTier)
        )
    }

    private fun updateNotification(temperature: Float?) {
        val quiet = !repository.notificationEnabled
        val title = if (quiet) "Traffic Flow работает" else "${formatSpeed(speedMbps)} Мбит/с"
        val tempText = temperature?.let { formatTemp(it) }
        val ping = pingText()
        val text = if (quiet) {
            "Счётчик идёт в фоне. Откройте приложение, чтобы включить живые цифры в шторке."
        } else {
            listOfNotNull(
                "За месяц ${formatBytes(totals.totalBytes)}",
                "Wi-Fi ${formatBytes(totals.wifiBytes)}",
                "Моб. ${formatBytes(totals.mobileBytes)}",
                tempText,
                ping
            ).joinToString(" · ")
        }
        runCatching {
            notificationManager.notify(NOTIFICATION_ID, buildNotification(title, quiet, text))
        }
    }

    private fun buildNotification(
        title: String,
        quiet: Boolean,
        text: String = "Готовлю цифры…"
    ): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleTemp = PendingIntent.getService(
            this,
            1,
            Intent(this, TrafficMonitorService::class.java).setAction(ACTION_TOGGLE_TEMP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val tempAction = if (repository.showTemperature) "Скрыть температуру" else "Показать температуру"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_flow)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(if (quiet) NotificationCompat.PRIORITY_MIN else NotificationCompat.PRIORITY_LOW)
            .setColor(0xFF4EF2E2.toInt())
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(open)
            .addAction(R.drawable.ic_stat_flow, tempAction, toggleTemp)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Живой счётчик",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Скорость и трафик за месяц в шторке"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        runCatching { startActivity(intent) }
    }

    companion object {
        private const val CHANNEL_ID = "traffic_flow_live"
        private const val NOTIFICATION_ID = 4211
        private const val ACTION_TOGGLE_TEMP = "com.freebuff.trafficflow.action.TOGGLE_TEMP"

        fun start(context: Context) {
            val intent = Intent(context, TrafficMonitorService::class.java)
            runCatching { context.startForegroundService(intent) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, TrafficMonitorService::class.java)) }
        }
    }
}
