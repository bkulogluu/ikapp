package com.example.ikapp.widget

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.example.ikapp.core.data.BackendConfig
import com.example.ikapp.core.data.CloudflareD1Client
import com.example.ikapp.core.data.CalendarPolicy
import com.example.ikapp.core.data.D1DoodleMetaDto
import com.example.ikapp.core.data.D1PulseCalendarDto
import com.example.ikapp.core.data.D1PulseCustomQuestionDto
import com.example.ikapp.core.data.D1PulseDto
import com.example.ikapp.core.data.D1PulsePhotoDto
import com.example.ikapp.core.data.D1PulseVoiceDto
import com.example.ikapp.core.data.PartnerNotificationPolicy
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.data.WidgetSnapshotStore
import com.example.ikapp.core.model.DoodleWidgetSnapshot
import com.example.ikapp.core.model.WidgetSnapshot
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.core.util.MediaHelper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Uygulama açılmadan widget'ları ve anlık bildirimleri doğrudan Cloudflare D1'den günceller.
 */
object WidgetSyncHelper {

    const val SYNC_JOB_ID = 4201
    private val syncMutex = Mutex()

    private const val PREFS_STATE = "ikapp_state"
    private const val KEY_API_BASE_URL = "d1_api_base_url"
    private const val KEY_USER = "user_json"
    private const val KEY_COUPLE = "couple_json"
    private const val KEY_DOODLE = "p2_doodle_json"
    private const val KEY_LAST_DOODLE_TS = "p2_last_doodle_ts"

    // Bildirim tekilleştirme işaretleyicileri (uygulama önbellek zaman damgalarından ayrı tutulur!)
    private const val KEY_SYNC_BASELINE_READY = "p2_sync_baseline_ready"
    private const val KEY_NOTIFIED_NUDGE_ID = "p2_notified_nudge_id"
    private const val KEY_NOTIFIED_DOODLE_TS = "p2_notified_doodle_ts"
    private const val KEY_NOTIFIED_PHOTO_TS = "p2_notified_photo_ts"
    private const val KEY_NOTIFIED_VOICE_TS = "p2_notified_voice_ts"
    private const val KEY_NOTIFIED_CUSTOM_Q_TS = "p2_notified_custom_q_ts"
    private const val KEY_NOTIFIED_TOUCH_TS = "p2_notified_touch_ts"
    private const val KEY_NOTIFIED_CALENDAR_ID = "p2_last_calendar_event_id"
    private const val KEY_NOTIFIED_REJOIN_ID = "p2_notified_rejoin_id"
    private const val KEY_LAST_PULSE_AT = "p2_last_pulse_at"

    fun schedulePeriodicSync(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val scheduler = appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return
            val alreadyScheduled = scheduler.allPendingJobs.any { it.id == SYNC_JOB_ID }
            if (alreadyScheduled) return

            val component = ComponentName(appCtx, WidgetSyncJobService::class.java)
            val job = JobInfo.Builder(SYNC_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(15L * 60L * 1000L)
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }
    }

    fun clearNotificationMarkers(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SYNC_BASELINE_READY)
            .remove(KEY_NOTIFIED_NUDGE_ID)
            .remove(KEY_NOTIFIED_DOODLE_TS)
            .remove(KEY_NOTIFIED_PHOTO_TS)
            .remove(KEY_NOTIFIED_VOICE_TS)
            .remove(KEY_NOTIFIED_CUSTOM_Q_TS)
            .remove(KEY_NOTIFIED_TOUCH_TS)
            .remove(KEY_NOTIFIED_CALENDAR_ID)
            .remove(KEY_NOTIFIED_REJOIN_ID)
            .remove(KEY_LAST_PULSE_AT)
            .apply()
    }

    fun getLastPulseAtMillis(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_PULSE_AT, 0L)
    }

    suspend fun processPulseNotifications(
        context: Context,
        pulse: D1PulseDto,
        onNewPartnerDoodle: (suspend () -> Unit)? = null
    ) = syncMutex.withLock {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
        val baselineReady = prefs.getBoolean(KEY_SYNC_BASELINE_READY, false)

        val lastNudgeId = prefs.getString(KEY_NOTIFIED_NUDGE_ID, null)
        val lastDoodleTs = prefs.getLong(KEY_NOTIFIED_DOODLE_TS, 0L)
        val lastPhotoTs = prefs.getLong(KEY_NOTIFIED_PHOTO_TS, 0L)
        val lastVoiceTs = prefs.getLong(KEY_NOTIFIED_VOICE_TS, 0L)
        val lastCustomQTs = prefs.getLong(KEY_NOTIFIED_CUSTOM_Q_TS, 0L)
        val lastTouchTs = prefs.getLong(KEY_NOTIFIED_TOUCH_TS, 0L)
        val lastCalendarId = prefs.getString(KEY_NOTIFIED_CALENDAR_ID, null)
        val lastRejoinId = prefs.getString(KEY_NOTIFIED_REJOIN_ID, null)

        val editor = prefs.edit()
        val now = System.currentTimeMillis()
        editor.putLong(KEY_LAST_PULSE_AT, now)

        // Yeniden katılma onayı isteği baseline hazır olmasa bile derhal bildirim gönderir
        pulse.pendingRejoinRequest?.let { req ->
            if (req.id != lastRejoinId) {
                HapticAndNotificationHelper.triggerHeartbeatHaptic(appCtx)
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("rejoin", req.id),
                    title = "🔑 ${req.displayName} oturuma katılmak istiyor",
                    body = "Oda ${req.pairCode} için yeniden giriş isteğini onaylamak için dokun",
                    openSection = HapticAndNotificationHelper.SECTION_REJOIN
                )
                editor.putString(KEY_NOTIFIED_REJOIN_ID, req.id)
            }
        }

        if (!baselineReady) {
            pulse.latestNudge?.let { editor.putString(KEY_NOTIFIED_NUDGE_ID, it.id) }
            pulse.latestDoodle?.let { editor.putLong(KEY_NOTIFIED_DOODLE_TS, it.createdAt) }
            pulse.latestPhoto?.let { editor.putLong(KEY_NOTIFIED_PHOTO_TS, it.createdAt) }
            pulse.latestVoice?.let { editor.putLong(KEY_NOTIFIED_VOICE_TS, it.createdAt) }
            pulse.latestCustomQuestion?.let { editor.putLong(KEY_NOTIFIED_CUSTOM_Q_TS, it.createdAt) }
            pulse.activeTouch?.let { editor.putLong(KEY_NOTIFIED_TOUCH_TS, it.holdStartedAt) }
            pulse.latestCalendarEvent?.let { editor.putString(KEY_NOTIFIED_CALENDAR_ID, it.id) }
            editor.putBoolean(KEY_SYNC_BASELINE_READY, true).apply()
            return@withLock
        }

        var shouldRefreshDoodle = false

        pulse.latestNudge?.let { n ->
            if (PartnerNotificationPolicy.shouldNotifyById(true, n.isMine, n.id, lastNudgeId)) {
                HapticAndNotificationHelper.triggerHeartbeatHaptic(appCtx)
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("nudge", n.id),
                    title = "${n.senderName} ${n.emoji}",
                    body = n.message,
                    openSection = HapticAndNotificationHelper.SECTION_HOME
                )
            }
            if (n.id != lastNudgeId) {
                editor.putString(KEY_NOTIFIED_NUDGE_ID, n.id)
            }
        }

        pulse.latestDoodle?.let { d ->
            if (PartnerNotificationPolicy.shouldNotifyByTimestamp(true, d.isMine, d.createdAt, lastDoodleTs)) {
                shouldRefreshDoodle = true
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("doodle", d.id),
                    title = "${d.senderName} sana çizim gönderdi 🎨",
                    body = d.note.ifBlank { "Ana ekranına bak ♡" },
                    openSection = HapticAndNotificationHelper.SECTION_DOODLE
                )
            }
            if (d.createdAt > lastDoodleTs) {
                editor.putLong(KEY_NOTIFIED_DOODLE_TS, d.createdAt)
            }
        }

        pulse.latestPhoto?.let { p ->
            if (PartnerNotificationPolicy.shouldNotifyByTimestamp(true, p.isMine, p.createdAt, lastPhotoTs)) {
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("photo", p.id),
                    title = "${p.senderName} anlık fotoğraf paylaştı 📸",
                    body = p.caption.ifBlank { "Görmek için dokun" },
                    openSection = HapticAndNotificationHelper.SECTION_PHOTO
                )
            }
            if (p.createdAt > lastPhotoTs) {
                editor.putLong(KEY_NOTIFIED_PHOTO_TS, p.createdAt)
            }
        }

        pulse.latestVoice?.let { v ->
            if (PartnerNotificationPolicy.shouldNotifyByTimestamp(true, v.isMine, v.createdAt, lastVoiceTs)) {
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("voice", v.id),
                    title = "${v.senderName} sesli not bıraktı 🎙️",
                    body = v.title.ifBlank { "Dinlemek için dokun" },
                    openSection = HapticAndNotificationHelper.SECTION_VOICE
                )
            }
            if (v.createdAt > lastVoiceTs) {
                editor.putLong(KEY_NOTIFIED_VOICE_TS, v.createdAt)
            }
        }

        pulse.latestCustomQuestion?.let { q ->
            if (PartnerNotificationPolicy.shouldNotifyByTimestamp(true, q.isMine, q.createdAt, lastCustomQTs)) {
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("customq", q.id),
                    title = "${q.creatorName} yeni bir soru sordu 💌",
                    body = q.questionText.ifBlank { "Cevaplamak için dokun" },
                    openSection = HapticAndNotificationHelper.SECTION_QUESTION
                )
            }
            if (q.createdAt > lastCustomQTs) {
                editor.putLong(KEY_NOTIFIED_CUSTOM_Q_TS, q.createdAt)
            }
        }

        pulse.activeTouch?.let { t ->
            if (PartnerNotificationPolicy.shouldNotifyByTimestamp(true, t.isMine, t.holdStartedAt, lastTouchTs)) {
                HapticAndNotificationHelper.triggerHeartbeatHaptic(appCtx)
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("touch", "${t.holdStartedAt}"),
                    title = "💓 ${t.senderName} şu an basılı tutuyor!",
                    body = "Aynı anda basılı tutup titreşimi hissetmek için hemen dokun!",
                    openSection = HapticAndNotificationHelper.SECTION_TOUCH
                )
            }
            if (t.holdStartedAt > lastTouchTs) {
                editor.putLong(KEY_NOTIFIED_TOUCH_TS, t.holdStartedAt)
            }
        }

        pulse.latestCalendarEvent?.let { cal ->
            if (PartnerNotificationPolicy.shouldNotifyById(true, cal.isMine, cal.id, lastCalendarId)) {
                val dateLabel = CalendarPolicy.formatShortTurkishDate(cal.startDateKey)
                HapticAndNotificationHelper.showPartnerNotification(
                    context = appCtx,
                    id = PartnerNotificationPolicy.uniqueNotificationId("calendar", cal.id),
                    title = "${cal.senderName} takvime plan ekledi 📅",
                    body = "${cal.title} • $dateLabel",
                    openSection = HapticAndNotificationHelper.SECTION_CALENDAR
                )
            }
            if (cal.id != lastCalendarId) {
                editor.putString(KEY_NOTIFIED_CALENDAR_ID, cal.id)
            }
        }

        editor.apply()

        if (shouldRefreshDoodle) {
            onNewPartnerDoodle?.invoke()
        }
    }

    suspend fun syncPulseAndNotify(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_COUPLE, null).isNullOrBlank()) return@withContext
        val rawUrl = prefs.getString(KEY_API_BASE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: BackendConfig.DEFAULT_API_BASE_URL
        val baseUrl = BackendConfig.normalizeBaseUrl(rawUrl)
        if (baseUrl.isBlank()) return@withContext

        val userRaw = prefs.getString(KEY_USER, null) ?: return@withContext
        val token = runCatching { JSONObject(userRaw).optString("deviceToken", "") }
            .getOrDefault("")
        if (token.isBlank()) return@withContext

        val client = CloudflareD1Client()
        val pulseRes = client.fetchPulse(baseUrl, token)
        if (pulseRes !is RepoResult.Success) return@withContext

        processPulseNotifications(
            context = appCtx,
            pulse = pulseRes.data,
            onNewPartnerDoodle = {
                refreshDoodleWidgetFromCloud(appCtx, baseUrl, token)
            }
        )
    }

    private suspend fun refreshDoodleWidgetFromCloud(
        appCtx: Context,
        baseUrl: String,
        token: String
    ) {
        val client = CloudflareD1Client()
        val doodleRes = client.fetchLatestDoodle(baseUrl, token)
        if (doodleRes !is RepoResult.Success || doodleRes.data == null) return
        val d = doodleRes.data
        val doodleFile = File(appCtx.filesDir, "latest_doodle.png")
        val bitmap = MediaHelper.decodeBase64ToBitmap(d.imageBase64)
        if (bitmap != null) {
            MediaHelper.saveBitmapToFile(bitmap, doodleFile, asPng = true)
        }
        val doodleJson = JSONObject().apply {
            put("id", d.id)
            put("senderName", d.senderName)
            put("isMine", d.isMine)
            put("imageBase64", d.imageBase64)
            put("note", d.note)
            put("createdAtMillis", d.createdAt)
        }
        appCtx.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DOODLE, doodleJson.toString())
            .putLong(KEY_LAST_DOODLE_TS, d.createdAt)
            .apply()
        DoodleWidgetSnapshotStore.save(
            appCtx,
            DoodleWidgetSnapshot(
                senderName = d.senderName,
                note = d.note,
                imageFilePath = doodleFile.absolutePath,
                updatedAtMillis = d.createdAt,
                isPaired = true
            )
        )
        IkappDoodleWidgetProvider.notifyAllWidgets(appCtx)
    }

    suspend fun syncFromCloud(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
        val rawUrl = prefs.getString(KEY_API_BASE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: BackendConfig.DEFAULT_API_BASE_URL
        val baseUrl = BackendConfig.normalizeBaseUrl(rawUrl)
        if (baseUrl.isBlank()) return@withContext

        val userRaw = prefs.getString(KEY_USER, null) ?: return@withContext
        val token = runCatching { JSONObject(userRaw).optString("deviceToken", "") }
            .getOrDefault("")
        if (token.isBlank()) return@withContext

        val client = CloudflareD1Client()
        val stateRes = client.fetchState(
            baseUrl = baseUrl,
            token = token,
            dateKey = IkappFormatters.formatDateKey(),
            isBackground = true
        )
        if (stateRes !is RepoResult.Success) return@withContext
        val dto = stateRes.data

        // 1) Mesafe & Ana Sayaç Widget'ını güncelle
        val partner = dto.partner
        val primary = dto.countdowns.firstOrNull { it.isPrimary }
            ?: dto.countdowns.minByOrNull { it.targetAtMillis }

        val distanceSnapshot = if (partner != null && dto.isPaired) {
            val distance = IkappFormatters.calculateDistanceKm(
                dto.me.city.latitude,
                dto.me.city.longitude,
                partner.city.latitude,
                partner.city.longitude
            )
            val tzDiff = IkappFormatters.calculateTimeDifferenceLabel(
                dto.me.city.timezoneId,
                partner.city.timezoneId
            )
            val days = primary?.let {
                IkappFormatters.formatCountdownBreakdown(it.targetAtMillis).days
            } ?: 0L
            WidgetSnapshot(
                myName = dto.me.displayName,
                partnerName = partner.displayName,
                myCity = dto.me.city.name,
                partnerCity = partner.city.name,
                distanceKm = distance,
                timeDiffLabel = tzDiff,
                primaryEventTitle = primary?.title ?: "Bir sonraki buluşma",
                daysRemaining = days,
                isPaired = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        } else {
            WidgetSnapshot(
                myName = dto.me.displayName,
                partnerName = "Eşin",
                myCity = dto.me.city.name,
                partnerCity = "—",
                distanceKm = 0,
                timeDiffLabel = "Kod bekleniyor",
                primaryEventTitle = "ikapp'ı açıp kodla bağlan",
                daysRemaining = 0,
                isPaired = false,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        WidgetSnapshotStore.save(appCtx, distanceSnapshot)
        IkappDistanceWidgetProvider.notifyAllWidgets(appCtx)

        // 2) Canlı Çizim & Not Widget'ını güncelle
        val meta = dto.latestDoodleMeta
        val lastDoodleTs = prefs.getLong(KEY_LAST_DOODLE_TS, 0L)
        val doodleFile = File(appCtx.filesDir, "latest_doodle.png")
        if (partner != null && dto.isPaired && meta != null && (meta.createdAt > lastDoodleTs || !doodleFile.exists())) {
            refreshDoodleWidgetFromCloud(appCtx, baseUrl, token)
        } else {
            IkappDoodleWidgetProvider.notifyAllWidgets(appCtx)
        }

        // 3) Tüm 5 etkileşim türü için ortak tekilleştirilmiş bildirim akışını çalıştır
        if (partner != null && dto.isPaired) {
            val lastNotifiedPhotoTs = prefs.getLong(KEY_NOTIFIED_PHOTO_TS, 0L)
            val newestPhotoPulse = if (dto.photosLatestAt > lastNotifiedPhotoTs) {
                val pRes = client.fetchPhotos(baseUrl, token)
                if (pRes is RepoResult.Success) {
                    pRes.data.maxByOrNull { it.createdAt }?.let { p ->
                        D1PulsePhotoDto(
                            id = p.id,
                            isMine = p.isMine,
                            senderName = p.senderName,
                            caption = p.caption,
                            createdAt = p.createdAt
                        )
                    }
                } else {
                    null
                }
            } else {
                null
            }
            val newestVoicePulse = dto.voiceNotes.maxByOrNull { it.createdAt }?.let { v ->
                D1PulseVoiceDto(
                    id = v.id,
                    isMine = v.isMine,
                    senderName = v.senderName,
                    title = v.title,
                    unlockAt = v.unlockAt,
                    createdAt = v.createdAt
                )
            }
            val newestCustomQPulse = dto.customQuestions.maxByOrNull { it.createdAt }?.let { q ->
                D1PulseCustomQuestionDto(
                    id = q.id,
                    isMine = q.isCreatedByMe,
                    creatorName = q.creatorName,
                    questionText = q.questionText,
                    createdAt = q.createdAt
                )
            }
            val newestCalendarPulse = dto.calendarEvents.maxByOrNull { it.createdAtMillis }?.let { cal ->
                D1PulseCalendarDto(
                    id = cal.id,
                    isMine = cal.isCreatedByMe,
                    senderName = cal.createdByName,
                    title = cal.title,
                    startDateKey = cal.startDateKey,
                    category = cal.category.name,
                    createdAt = cal.createdAtMillis
                )
            }
            processPulseNotifications(
                context = appCtx,
                pulse = D1PulseDto(
                    serverTime = System.currentTimeMillis(),
                    latestNudge = dto.latestNudge,
                    latestDoodle = meta?.let {
                        D1DoodleMetaDto(
                            id = it.id,
                            senderName = it.senderName,
                            isMine = it.isMine,
                            note = it.note,
                            createdAt = it.createdAt
                        )
                    },
                    latestPhoto = newestPhotoPulse,
                    latestVoice = newestVoicePulse,
                    latestCustomQuestion = newestCustomQPulse,
                    latestCalendarEvent = newestCalendarPulse,
                    pendingRejoinRequest = dto.pendingRejoinRequest
                )
            )
        }
    }
}
