package com.freebuff.trafficflow.data

import android.content.Context
import android.util.Log
import com.freebuff.trafficflow.BuildConfig
import com.svix.kotlin.Svix
import com.svix.kotlin.models.ApplicationIn
import com.svix.kotlin.models.MessageIn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sends Traffic Flow events through Svix. Svix signs every message to the
 * Standard Webhooks spec and handles retries and delivery logs.
 */
class SvixWebhookNotifier(context: Context) {

    private val prefs = context.getSharedPreferences("svix_webhooks", Context.MODE_PRIVATE)

    private val apiKey: String = BuildConfig.SVIX_API_KEY.trim()

    val enabled: Boolean get() = apiKey.isNotEmpty()

    private val svix: Svix by lazy { Svix(apiKey) }

    suspend fun send(
        eventType: String,
        payload: Map<String, Any>,
        eventId: String? = null
    ): Boolean {
        if (!enabled) return false
        return try {
            svix.message.create(
                APP_ID,
                MessageIn(
                    eventType = eventType,
                    payload = payload,
                    eventId = eventId,
                    application = ApplicationIn(name = APP_NAME, uid = APP_ID)
                )
            )
            true
        } catch (e: Exception) {
            Log.w(TAG, "Svix webhook failed: ${e.message}", e)
            false
        }
    }

    /**
     * Sends traffic.limit_exceeded once per month for the current limit.
     */
    suspend fun notifyLimitExceeded(quotaBytes: Long, totals: UsageTotals): Boolean {
        if (quotaBytes <= 0L || totals.totalBytes <= quotaBytes) return false
        val month = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        val marker = "${month}_$quotaBytes"
        if (prefs.getString(KEY_LIMIT_MARKER, null) == marker) return false
        val sent = send(
            eventType = EVENT_LIMIT_EXCEEDED,
            eventId = "evt_limit_$marker",
            payload = mapOf(
                "type" to EVENT_LIMIT_EXCEEDED,
                "quotaBytes" to quotaBytes,
                "usedBytes" to totals.totalBytes,
                "wifiBytes" to totals.wifiBytes,
                "mobileBytes" to totals.mobileBytes,
                "occurredAt" to System.currentTimeMillis()
            )
        )
        if (sent) prefs.edit().putString(KEY_LIMIT_MARKER, marker).apply()
        return sent
    }

    companion object {
        const val APP_ID = "traffic-flow"
        private const val APP_NAME = "Traffic Flow"
        const val EVENT_LIMIT_EXCEEDED = "traffic.limit_exceeded"
        private const val KEY_LIMIT_MARKER = "limit_exceeded_marker"
        private const val TAG = "SvixWebhook"
    }
}
