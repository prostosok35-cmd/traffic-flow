package com.freebuff.trafficflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.freebuff.trafficflow.service.TrafficMonitorService
import com.freebuff.trafficflow.ui.DashboardScreen
import com.freebuff.trafficflow.ui.theme.TrafficFlowTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TrafficViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                viewModel.setNotificationEnabled(false)
            }
            viewModel.refreshPermissions()
            syncMonitor()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TrafficFlowTheme {
                val state by viewModel.state.collectAsState()
                DashboardScreen(
                    state = state,
                    onGrantAccess = { openUsageAccessSettings() },
                    onQuotaChange = { viewModel.setQuota(it) },
                    onOverlayToggle = { enabled -> toggleOverlay(enabled) },
                    onNotificationToggle = { enabled -> toggleNotification(enabled) },
                    onOverlayModeChange = {
                        viewModel.setOverlayMode(it)
                        syncMonitor()
                    },
                    onDismissOnboarding = { viewModel.dismissOnboarding() },
                    onRefresh = { viewModel.refreshUsage() },
                    onHistoryRangeChange = { viewModel.selectHistoryRange(it) },
                    onRunDiagnostics = { viewModel.runDiagnostics() },
                    onTemperatureToggle = { viewModel.setShowTemperature(it) },
                    onPingToggle = { viewModel.setShowPing(it) },
                    onUpdateClick = { viewModel.startDownload() },
                    onUpdateDismiss = { viewModel.dismissUpdate() },
                    onOpenSettings = { viewModel.openSettings() },
                    onCloseSettings = { viewModel.closeSettings() },
                    onCheckUpdate = { viewModel.checkUpdate(manual = true) },
                    onDownloadUpdate = { viewModel.startDownload() },
                    onInstallUpdate = { installDownloadedApk() },
                    onAutoUpdateToggle = { viewModel.setAutoUpdateCheck(it) },
                    onOpenUsagePermission = { openUsageAccessSettings() },
                    onOpenOverlayPermission = { openOverlaySettings() },
                    onOpenNotificationPermission = { openNotificationSettings() },
                    onOpenInstallPermission = { openInstallSettings() },
                    onRetryDownload = { viewModel.retryDownload() },
                    onDismissDownload = { viewModel.dismissDownload() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
        syncMonitor()
    }

    private fun toggleOverlay(enabled: Boolean) {
        if (enabled && !Settings.canDrawOverlays(this)) {
            viewModel.setOverlayEnabled(false)
            openOverlaySettings()
            return
        }
        viewModel.setOverlayEnabled(enabled)
        syncMonitor()
    }

    private fun toggleNotification(enabled: Boolean) {
        viewModel.setNotificationEnabled(enabled)
        if (enabled && needsNotificationPermission()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        syncMonitor()
    }

    private fun needsNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    }

    private fun syncMonitor() {
        val state = viewModel.state.value
        if (state.overlayEnabled || state.notificationEnabled) {
            TrafficMonitorService.start(this)
        } else {
            TrafficMonitorService.stop(this)
        }
    }

    private fun installDownloadedApk() {
        val path = viewModel.state.value.download.filePath ?: return
        val file = java.io.File(path)
        if (!file.exists()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            openInstallSettings()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (throwable: Throwable) {
            // No package installer on the device.
        }
    }

    private fun openInstallSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (throwable: Throwable) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (ignored: Throwable) {
                // Nothing else to open.
            }
        }
    }

    private fun openNotificationSettings() {
        if (needsNotificationPermission()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        try {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
            )
        } catch (throwable: Throwable) {
            openUsageAccessSettings()
        }
    }

    private fun openLink(url: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (throwable: Throwable) {
            // No browser on the device.
        }
    }

    private fun openOverlaySettings() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (throwable: Throwable) {
            openUsageAccessSettings()
        }
    }

    private fun openUsageAccessSettings() {
        try {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        } catch (throwable: Throwable) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (ignored: Throwable) {
                // Nothing else to open.
            }
        }
    }
}
