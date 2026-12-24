package com.example.ikapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.view.View
import android.widget.RemoteViews
import com.example.ikapp.MainActivity
import com.example.ikapp.R
import com.example.ikapp.core.model.DoodleWidgetSnapshot
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.core.util.MediaHelper
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object DoodleWidgetSnapshotStore {
    private const val PREFS = "ikapp_doodle_widget_snapshot"

    fun save(context: Context, snapshot: DoodleWidgetSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("senderName", snapshot.senderName)
            .putString("note", snapshot.note)
            .putString("imageFilePath", snapshot.imageFilePath)
            .putLong("updatedAtMillis", snapshot.updatedAtMillis)
            .putBoolean("isPaired", snapshot.isPaired)
            .apply()
    }

    fun load(context: Context): DoodleWidgetSnapshot {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return DoodleWidgetSnapshot(
            senderName = p.getString("senderName", "Çizim & Not") ?: "Çizim & Not",
            note = p.getString("note", "") ?: "",
            imageFilePath = p.getString("imageFilePath", "") ?: "",
            updatedAtMillis = p.getLong("updatedAtMillis", 0L),
            isPaired = p.getBoolean("isPaired", false)
        )
    }
}

/**
 * Canlı Çizim ve Not (Doodle) Ana Ekran Widget'ı (Faz 2 + Otomatik Arka Plan Güncelleme).
 */
class IkappDoodleWidgetProvider : AppWidgetProvider() {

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
        const val ACTION_REFRESH = "com.example.ikapp.ACTION_REFRESH_DOODLE_WIDGET"

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = DoodleWidgetSnapshotStore.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_ikapp_doodle)

            if (snapshot.isPaired && snapshot.imageFilePath.isNotBlank()) {
                val file = File(snapshot.imageFilePath)
                val bitmap = if (file.exists()) {
                    runCatching {
                        val decoded = BitmapFactory.decodeFile(file.absolutePath)
                        decoded?.let { MediaHelper.scaleBitmapDown(it, 480) }
                    }.getOrNull()
                } else null

                views.setTextViewText(R.id.doodle_widget_sender, "${snapshot.senderName} çizdi")
                views.setTextViewText(
                    R.id.doodle_widget_note,
                    snapshot.note.ifBlank { "Sana küçük bir çizim ♡" }
                )

                if (bitmap != null) {
                    views.setImageViewBitmap(R.id.doodle_widget_image, bitmap)
                    views.setViewVisibility(R.id.doodle_widget_image, View.VISIBLE)
                    views.setViewVisibility(R.id.doodle_widget_placeholder, View.GONE)
                } else {
                    views.setViewVisibility(R.id.doodle_widget_image, View.GONE)
                    views.setViewVisibility(R.id.doodle_widget_placeholder, View.VISIBLE)
                }
            } else {
                views.setTextViewText(R.id.doodle_widget_sender, "ikapp Çizim & Not")
                views.setTextViewText(
                    R.id.doodle_widget_note,
                    if (snapshot.isPaired) "İlk çizimi göndermek için dokun" else "Önce 6 haneli kodla eşleşin"
                )
                views.setViewVisibility(R.id.doodle_widget_image, View.GONE)
                views.setViewVisibility(R.id.doodle_widget_placeholder, View.VISIBLE)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(
                    HapticAndNotificationHelper.EXTRA_OPEN_SECTION,
                    HapticAndNotificationHelper.SECTION_DOODLE
                )
            }
            val openPending = PendingIntent.getActivity(
                context,
                202,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.doodle_widget_root, openPending)

            val refreshIntent = Intent(context, IkappDoodleWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                203,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.doodle_widget_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun notifyAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, IkappDoodleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                ids.forEach { id -> updateAppWidget(context, manager, id) }
            }
        }
    }
}
