package com.example.ikapp.core.sync

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.example.ikapp.widget.WidgetSyncHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object PartnerSyncWatchdog {
    const val ACTION_RESTART_LIVE_SYNC = "com.example.ikapp.ACTION_RESTART_LIVE_SYNC"
    private const val RESTART_REQUEST_CODE = 4209

    fun scheduleRestart(context: Context, delayMs: Long) {
        runCatching {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = buildRestartPendingIntent(appCtx)
            val triggerAt = SystemClock.elapsedRealtime() + delayMs.coerceAtLeast(1_000L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pi
                )
            } else {
                alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelRestart(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(buildRestartPendingIntent(appCtx))
        }
    }

    private fun buildRestartPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, PartnerSyncRestartReceiver::class.java).apply {
            action = ACTION_RESTART_LIVE_SYNC
        }
        return PendingIntent.getBroadcast(
            context,
            RESTART_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

private fun handleBackgroundWakeup(context: Context, pendingResult: BroadcastReceiver.PendingResult) {
    val appCtx = context.applicationContext
    WidgetSyncHelper.schedulePeriodicSync(appCtx)
    val started = PartnerLiveSyncService.startIfEligible(appCtx)
    if (started) {
        pendingResult.finish()
        return
    }
    CoroutineScope(Dispatchers.IO).launch {
        try {
            WidgetSyncHelper.syncPulseAndNotify(appCtx)
        } finally {
            pendingResult.finish()
        }
    }
}

class PartnerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            handleBackgroundWakeup(context, goAsync())
        }
    }
}

class PartnerSyncRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == PartnerSyncWatchdog.ACTION_RESTART_LIVE_SYNC) {
            handleBackgroundWakeup(context, goAsync())
        }
    }
}
