package com.example.ikapp.core.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.ikapp.MainActivity
import com.example.ikapp.R
import com.example.ikapp.core.model.HapticStrength
import kotlin.math.roundToLong

object HapticAndNotificationHelper {

    const val CHANNEL_ID = "ikapp_alerts_v2"
    const val CHANNEL_LIVE_SYNC_ID = "ikapp_live_sync_channel"
    const val EXTRA_OPEN_SECTION = "extra_open_section"
    const val PREFS_STATE = "ikapp_state"
    const val KEY_HAPTIC_STRENGTH = "p2_haptic_strength"

    const val SECTION_HOME = "HOME"
    const val SECTION_DOODLE = "DOODLE"
    const val SECTION_PHOTO = "PHOTO"
    const val SECTION_VOICE = "VOICE"
    const val SECTION_QUESTION = "QUESTION"
    const val SECTION_TOUCH = "TOUCH"
    const val SECTION_CALENDAR = "CALENDAR"
    const val SECTION_REJOIN = "REJOIN"

    fun loadSavedHapticStrength(context: Context): HapticStrength {
        val raw = context.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
            .getString(KEY_HAPTIC_STRENGTH, HapticStrength.MEDIUM.name)
        return HapticStrength.entries.firstOrNull { it.name == raw } ?: HapticStrength.MEDIUM
    }

    /**
     * Kalp atışı ritminde çift titreşim (lub-dub ... lub-dub) — ayarlanan şiddete göre ölçeklenir.
     */
    fun triggerHeartbeatHaptic(
        context: Context,
        strength: HapticStrength = loadSavedHapticStrength(context)
    ) {
        val s = strength.durationScale
        val pattern = longArrayOf(
            0L,
            (65f * s).roundToLong(),
            85L,
            (115f * s).roundToLong(),
            220L,
            (65f * s).roundToLong(),
            85L,
            (115f * s).roundToLong()
        )
        runCatching {
            val vibrator = resolveVibrator(context)
            if (vibrator == null || !vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vibrator.hasAmplitudeControl()) {
                    val amps = intArrayOf(
                        0,
                        strength.amplitudeLow,
                        0,
                        strength.amplitudeHigh,
                        0,
                        strength.amplitudeLow,
                        0,
                        strength.amplitudeHigh
                    )
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
                } else {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }

    /**
     * İlk basışta yumuşak dokunsal onay (henüz eş bağlanmamışken).
     */
    fun triggerSoftTouchFeedback(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vibrator.hasAmplitudeControl()) 110 else VibrationEffect.DEFAULT_AMPLITUDE
                vibrator.vibrate(VibrationEffect.createOneShot(45L, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(45L)
            }
        }
    }

    /**
     * İki taraf da aynı anda basılı tutarken sürekli, maksimum şiddette (255)
     * eş zamanlı titreşim dalgası başlatır. Parmak kalkınca `stopContinuousVibration` ile durdurulur.
     */
    fun startSyncedStrongVibration(context: Context) {
        val pattern = longArrayOf(0L, 420L, 55L, 420L, 55L)
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vibrator.hasAmplitudeControl()) {
                    val amps = intArrayOf(0, 255, 0, 255, 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amps, 0))
                } else {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        }
    }

    fun stopContinuousVibration(context: Context) {
        runCatching {
            resolveVibrator(context)?.cancel()
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val alertChannel = NotificationChannel(
                CHANNEL_ID,
                "ikapp Anlık Etkileşim",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Seni Özledim dürtmeleri, yeni çizimler, fotoğraflar, sesli notlar ve özel sorular"
                enableVibration(true)
                enableLights(true)
                vibrationPattern = longArrayOf(0, 65, 85, 115, 240, 65, 85, 115)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(soundUri, audioAttrs)
            }
            nm.createNotificationChannel(alertChannel)

            val liveSyncChannel = NotificationChannel(
                CHANNEL_LIVE_SYNC_ID,
                "ikapp Canlı Bağlantı",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Eşinden gelen bildirimleri anında almak için sessiz arka plan bağlantısı"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(liveSyncChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showPartnerNotification(
        context: Context,
        id: Int,
        title: String,
        body: String,
        openSection: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SECTION, openSection)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.widget_heart_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    fun buildLiveSyncServiceNotification(
        context: Context,
        partnerName: String?
    ): Notification {
        ensureNotificationChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SECTION, SECTION_HOME)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val contentText = if (partnerName.isNullOrBlank()) {
            "Anlık bildirimler dinleniyor"
        } else {
            "$partnerName ile anlık bildirimler aktif"
        }
        return NotificationCompat.Builder(context, CHANNEL_LIVE_SYNC_ID)
            .setSmallIcon(R.drawable.widget_heart_icon)
            .setContentTitle("ikapp canlı bağlantı aktif")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } else {
            true
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val candidates = listOf(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
        )
        for (intent in candidates) {
            if (context !is android.app.Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
    }
}
