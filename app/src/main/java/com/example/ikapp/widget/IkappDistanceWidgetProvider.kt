package com.example.ikapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.ikapp.MainActivity
import com.example.ikapp.R
import com.example.ikapp.core.data.WidgetSnapshotStore
import com.example.ikapp.core.util.IkappFormatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Ana ekran Mesafe ve Geri Sayım Widget'ı (Faz 1 + Otomatik Arka Plan Güncelleme).
 */
class IkappDistanceWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetSyncHelper.schedulePeriodicSync(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    WidgetSyncHelper.syncFromCloud(context.applicationContext)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        WidgetSyncHelper.schedulePeriodicSync(context)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetSyncHelper.syncFromCloud(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.example.ikapp.ACTION_REFRESH_DISTANCE_WIDGET"

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = WidgetSnapshotStore.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_ikapp_distance)

            if (snapshot.isPaired) {
                views.setTextViewText(R.id.widget_names, "${snapshot.myName} & ${snapshot.partnerName}")
                views.setTextViewText(R.id.widget_time_diff, snapshot.timeDiffLabel)
                views.setTextViewText(
                    R.id.widget_distance,
                    IkappFormatters.formatDistanceKm(snapshot.distanceKm)
                )
                views.setTextViewText(
                    R.id.widget_cities,
                    "${snapshot.myCity} ↔ ${snapshot.partnerCity}"
                )
                val title = snapshot.primaryEventTitle.ifBlank { "Buluşma" }
                val countdownLabel = if (snapshot.daysRemaining <= 0L) {
                    "$title: Bugün!"
                } else {
                    "$title: ${snapshot.daysRemaining} gün"
                }
                views.setTextViewText(R.id.widget_countdown, countdownLabel)
            } else {
                views.setTextViewText(R.id.widget_names, "ikapp")
                views.setTextViewText(R.id.widget_time_diff, "Eşleş")
                views.setTextViewText(R.id.widget_distance, "♡")
                views.setTextViewText(R.id.widget_cities, "6 haneli kodla eşleşin")
                views.setTextViewText(R.id.widget_countdown, "Uygulamayı aç")
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                101,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            val refreshIntent = Intent(context, IkappDistanceWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                102,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun notifyAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, IkappDistanceWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                ids.forEach { id -> updateAppWidget(context, manager, id) }
            }
        }
    }
}
