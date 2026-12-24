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
                    onUpdateClick = {
                        val url = viewModel.state.value.update?.apkUrl
                        if (!url.isNullOrBlank()) openLink(url)
                        viewModel.dismissUpdate()
                    },
                    onUpdateDismiss = { viewModel.dismissUpdate() }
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
