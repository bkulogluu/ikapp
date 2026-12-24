package com.example.ikapp.core.sync

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.ikapp.core.data.BackendConfig
import com.example.ikapp.core.data.PartnerNotificationPolicy
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.widget.WidgetSyncHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/**
 * Uygulama arka plandayken veya kaydırılarak kapatıldığında eşten gelen
 * dürtme, çizim, fotoğraf, sesli not ve özel soruları anında yakalayan ForegroundService.
 */
class PartnerLiveSyncService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null
    private val wakeChannel = Channel<Unit>(Channel.CONFLATED)
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        promoteToForeground()
        registerNetworkWakeCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        if (!isEligibleToRun(applicationContext)) {
            stopSelf()
            return START_NOT_STICKY
        }
        _isRunning.value = true
        PartnerSyncWatchdog.cancelRestart(applicationContext)
        startPollingLoopIfNeeded()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (isEligibleToRun(applicationContext)) {
            PartnerSyncWatchdog.scheduleRestart(applicationContext, 2_000L)
        }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        if (isEligibleToRun(applicationContext)) {
            PartnerSyncWatchdog.scheduleRestart(applicationContext, 3_000L)
        }
        stopSelf(startId)
    }

    override fun onDestroy() {
        _isRunning.value = false
        unregisterNetworkWakeCallback()
        pollJob?.cancel()
        serviceScope.cancel()
        if (isEligibleToRun(applicationContext)) {
            PartnerSyncWatchdog.scheduleRestart(applicationContext, 3_000L)
        }
        super.onDestroy()
    }

    private fun promoteToForeground() {
        val partnerName = readPartnerName(applicationContext)
        val notification = HapticAndNotificationHelper.buildLiveSyncServiceNotification(
            context = applicationContext,
            partnerName = partnerName
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    ONGOING_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
                )
            } else {
                startForeground(ONGOING_NOTIFICATION_ID, notification)
            }
        }
    }

    private fun startPollingLoopIfNeeded() {
        if (pollJob?.isActive == true) {
            wakeChannel.trySend(Unit)
            return
        }
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        pollJob = serviceScope.launch {
            while (isActive) {
                if (!isEligibleToRun(applicationContext)) {
                    stopSelf()
                    break
                }
                runCatching {
                    WidgetSyncHelper.syncPulseAndNotify(applicationContext)
                }
                val isInteractive = powerManager?.isInteractive != false
                val delayMs = PartnerNotificationPolicy.pollIntervalMillis(isInteractive)
                withTimeoutOrNull(delayMs) {
                    wakeChannel.receive()
                }
            }
        }
    }

    private fun registerNetworkWakeCallback() {
        runCatching {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    wakeChannel.trySend(Unit)
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            connectivityManager = cm
            networkCallback = callback
        }
    }

    private fun unregisterNetworkWakeCallback() {
        runCatching {
            val callback = networkCallback ?: return
            connectivityManager?.unregisterNetworkCallback(callback)
        }
        networkCallback = null
        connectivityManager = null
    }

    companion object {
        const val ONGOING_NOTIFICATION_ID = 1001
        private const val PREFS_STATE = "ikapp_state"
        const val KEY_LIVE_SYNC_ENABLED = "p2_live_sync_enabled"
        private const val KEY_API_BASE_URL = "d1_api_base_url"
        private const val KEY_USER = "user_json"
        private const val KEY_COUPLE = "couple_json"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun isLiveSyncEnabled(context: Context): Boolean {
            return context.applicationContext
                .getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
                .getBoolean(KEY_LIVE_SYNC_ENABLED, true)
        }

        fun setLiveSyncEnabled(context: Context, enabled: Boolean) {
            context.applicationContext
                .getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LIVE_SYNC_ENABLED, enabled)
                .apply()
        }

        fun isEligibleToRun(context: Context): Boolean {
            val appCtx = context.applicationContext
            if (!isLiveSyncEnabled(appCtx)) return false
            val prefs = appCtx.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
            val rawUrl = prefs.getString(KEY_API_BASE_URL, null)
                ?.takeIf { it.isNotBlank() }
                ?: BackendConfig.DEFAULT_API_BASE_URL
            val baseUrl = BackendConfig.normalizeBaseUrl(rawUrl)
            if (baseUrl.isBlank()) return false

            val userRaw = prefs.getString(KEY_USER, null) ?: return false
            val token = runCatching { JSONObject(userRaw).optString("deviceToken", "") }
                .getOrDefault("")
            if (token.isBlank()) return false

            val coupleRaw = prefs.getString(KEY_COUPLE, null)
            return !coupleRaw.isNullOrBlank()
        }

        fun startIfEligible(context: Context): Boolean {
            val appCtx = context.applicationContext
            if (!isEligibleToRun(appCtx)) return false
            return runCatching {
                ContextCompat.startForegroundService(
                    appCtx,
                    Intent(appCtx, PartnerLiveSyncService::class.java)
                )
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            PartnerSyncWatchdog.cancelRestart(appCtx)
            runCatching {
                appCtx.stopService(Intent(appCtx, PartnerLiveSyncService::class.java))
            }
            _isRunning.value = false
        }

        private fun readPartnerName(context: Context): String? {
            val raw = context.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
                .getString(KEY_COUPLE, null)
                ?: return null
            return runCatching {
                JSONObject(raw).optString("partnerName", "").takeIf { it.isNotBlank() }
            }.getOrNull()
        }
    }
}
