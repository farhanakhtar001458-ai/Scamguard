package com.kavachcall.service.monitoring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.kavachcall.KavachCallApplication
import com.kavachcall.MainActivity
import com.kavachcall.R
import com.kavachcall.core.state.DetectionStateStore
import com.kavachcall.detection.RiskResult
import com.kavachcall.detection.RiskTier
import com.kavachcall.domain.model.AlertDeliveryStatus
import com.kavachcall.domain.model.AsrStatus
import com.kavachcall.domain.model.MonitoringState
import com.kavachcall.speech.SystemSpeechProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Visible foreground service for assisted monitoring (microphone FGS type).
 *
 * Platform compliance (docs/ANDROID_CAPABILITIES.md):
 *  - started only by explicit user action, from the foreground
 *  - microphone foreground-service type declared + required permission
 *  - system microphone indicator is never suppressed
 *  - visible Stop action in the notification
 *  - permission revocation stops capture (ERROR_INSUFFICIENT_PERMISSIONS path)
 *  - raw audio buffers are never persisted or uploaded — only recognised text
 *    reaches the on-device detection engine
 */
class MonitoringService : Service() {

    private lateinit var app: KavachCallApplication
    private lateinit var store: DetectionStateStore
    private var provider: SystemSpeechProvider? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lastDisruptiveAtMs = 0L
    private var lastDisruptiveScore = -1

    override fun onCreate() {
        super.onCreate()
        app = application as KavachCallApplication
        store = app.detectionStore
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                return START_NOT_STICKY
            }
            ACTION_START, null -> startMonitoring()
            else -> stopSelf()
        }
        return START_STICKY
    }

    private fun startMonitoring() {
        val micGranted = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            store.setAsr(AsrStatus.PERMISSION_DENIED, "Microphone permission missing")
            store.setMonitoring(MonitoringState.ERROR, "Microphone permission missing")
            stopSelf()
            return
        }

        createChannels()
        val notification = buildForegroundNotification()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIF_MONITORING, notification, type)
        } catch (e: Exception) {
            store.setMonitoring(MonitoringState.ERROR, "Cannot start foreground service: ${e.message}")
            stopSelf()
            return
        }

        store.setMonitoring(MonitoringState.ACTIVE, "Monitoring started — microphone indicator is on")
        store.clearStatus()

        val p = SystemSpeechProvider(this) { app.preferences.allowNetworkRecognition }
        provider = p
        val status = p.initialize()
        if (status == AsrStatus.UNAVAILABLE) {
            store.setAsr(AsrStatus.UNAVAILABLE, "System speech recognition unavailable on this device")
            store.setMonitoring(MonitoringState.ERROR, "Speech recognition unavailable")
            stopSelf()
            return
        }
        p.start(
            onText = { text, _ -> ingest(text) },
            onStatus = { s, msg -> store.setAsr(s, msg) },
        )
    }

    private fun ingest(text: String) {
        val result = store.engine.ingest(text, System.currentTimeMillis(), "assisted")
        store.publish(result)
        if (result.tier == RiskTier.ORANGE || result.tier == RiskTier.RED) {
            handleDisruptive(result)
        }
    }

    private fun handleDisruptive(result: RiskResult) {
        val now = System.currentTimeMillis()
        // Deduplicate: same score within 60s is the same conversation episode.
        if (result.score == lastDisruptiveScore && now - lastDisruptiveAtMs < 60_000L) return
        lastDisruptiveScore = result.score
        lastDisruptiveAtMs = now

        postAlertNotification(result)
        val eventId = DetectionStateStore.newEventId()

        scope.launch {
            var guardianStatus = AlertDeliveryStatus.DISABLED
            if (app.guardianRepository.config.enabled) {
                guardianStatus = AlertDeliveryStatus.SENDING
                guardianStatus = app.guardianRepository.sendAlert(
                    eventId = eventId,
                    timestampMs = result.evaluatedAtMs,
                    tier = result.tier.name,
                    score = result.score,
                    stages = result.matchedStages.map { it.name },
                )
            }
            app.incidentRepository.recordIfConsented(
                eventId = eventId,
                result = result,
                sourceMode = "assisted",
                guardianStatus = guardianStatus,
            )
        }
    }

    private fun stopMonitoring() {
        store.setMonitoring(MonitoringState.STOPPING)
        provider?.stop()
        provider?.release()
        provider = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        store.setMonitoring(MonitoringState.INACTIVE, "Monitoring stopped")
        store.setAsr(AsrStatus.IDLE)
        stopSelf()
    }

    override fun onDestroy() {
        provider?.stop()
        provider?.release()
        provider = null
        scope.cancel()
        if (store.monitoringState.value != MonitoringState.INACTIVE) {
            store.setMonitoring(MonitoringState.INACTIVE, "Monitoring stopped")
        }
        super.onDestroy()
    }

    private fun createChannels() {
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MONITORING,
                getString(R.string.notif_channel_monitoring),
                NotificationManager.IMPORTANCE_LOW,
            )
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS,
                getString(R.string.notif_channel_alerts),
                NotificationManager.IMPORTANCE_HIGH,
            )
        )
    }

    private fun buildForegroundNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, MonitoringService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_MONITORING)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle(getString(R.string.notif_monitoring_title))
            .setContentText(getString(R.string.notif_monitoring_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.action_stop_monitoring), stopIntent)
            .build()
    }

    private fun postAlertNotification(result: RiskResult) {
        val mgr = getSystemService(NotificationManager::class.java)
        val openApp = PendingIntent.getActivity(
            this, 2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (result.tier == RiskTier.RED) {
            getString(R.string.alert_red_title)
        } else {
            getString(R.string.alert_orange_title)
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle(title)
            .setContentText(getString(R.string.alert_body))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            mgr.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS denied — in-app warning still shown; never crash.
        }
    }

    companion object {
        const val ACTION_START = "com.kavachcall.action.START_MONITORING"
        const val ACTION_STOP = "com.kavachcall.action.STOP_MONITORING"
        private const val CHANNEL_MONITORING = "monitoring"
        private const val CHANNEL_ALERTS = "alerts"
        private const val NOTIF_MONITORING = 42

        fun start(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
