package com.example.ikapp.core.data

import com.example.ikapp.core.model.CalendarAvailability
import com.example.ikapp.core.model.CalendarCategory
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CalendarOwnerScope
import com.example.ikapp.core.model.CalendarRecurrence
import com.example.ikapp.core.model.CityPreset
import com.example.ikapp.core.model.CityPresets
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.CountdownEventType
import com.example.ikapp.core.model.DailyCareState
import com.example.ikapp.core.model.MemberCareLog
import com.example.ikapp.core.model.MoodType
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class D1PairCreateResponse(
    val deviceToken: String,
    val coupleId: String,
    val pairCode: String,
    val expiresAt: Long
)

data class D1MemberDto(
    val displayName: String,
    val city: CityPreset,
    val mood: MoodType,
    val battery: Int,
    val avatarBase64: String? = null
)

data class D1QuestionDto(
    val dateKey: String,
    val myAnswer: String?,
    val partnerHasAnswered: Boolean,
    val isUnlocked: Boolean,
    val partnerAnswer: String?
)

data class D1HistoryDto(
    val dateKey: String,
    val myAnswer: String,
    val partnerAnswer: String
)

data class D1DoodleMetaDto(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val note: String,
    val createdAt: Long
)

data class D1DoodleDto(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val imageBase64: String,
    val note: String,
    val createdAt: Long,
    val isFavorite: Boolean = false
)

data class D1NudgeDto(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val message: String,
    val emoji: String,
    val createdAt: Long
)

data class D1PhotoDto(
    val id: String,
    val dateKey: String,
    val senderName: String,
    val isMine: Boolean,
    val imageBase64: String,
    val caption: String,
    val createdAt: Long,
    val isFavorite: Boolean = false
)

data class D1VoiceNoteMetaDto(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val title: String,
    val durationSec: Int,
    val unlockAt: Long,
    val createdAt: Long,
    val isUnlocked: Boolean,
    val isFavorite: Boolean = false
)

data class D1CustomQuestionDto(
    val id: String,
    val creatorName: String,
    val isCreatedByMe: Boolean,
    val questionText: String,
    val category: String,
    val createdAt: Long,
    val myAnswer: String?,
    val partnerHasAnswered: Boolean,
    val isUnlocked: Boolean,
    val partnerAnswer: String?
)

data class D1RejoinRequestDto(
    val id: String,
    val pairCode: String,
    val displayName: String,
    val cityName: String,
    val createdAt: Long,
    val expiresAt: Long
)

sealed interface D1JoinRoomResult {
    data class Joined(val deviceToken: String, val state: D1CoupleStateDto) : D1JoinRoomResult
    data class PendingApproval(
        val requestId: String,
        val requesterToken: String,
        val pairCode: String,
        val expiresAt: Long
    ) : D1JoinRoomResult
}

sealed interface D1RejoinPollResult {
    data class Pending(val expiresAt: Long) : D1RejoinPollResult
    data class Approved(val deviceToken: String, val state: D1CoupleStateDto) : D1RejoinPollResult
    data object Rejected : D1RejoinPollResult
    data object Cancelled : D1RejoinPollResult
    data object Expired : D1RejoinPollResult
}

data class D1CoupleStateDto(
    val coupleId: String,
    val pairCode: String,
    val expiresAt: Long,
    val pairedAt: Long?,
    val anniversaryAt: Long?,
    val isPaired: Boolean,
    val partnerConnected: Boolean = true,
    val me: D1MemberDto,
    val partner: D1MemberDto?,
    val pendingRejoinRequest: D1RejoinRequestDto? = null,
    val countdowns: List<CountdownEvent>,
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val todayQuestion: D1QuestionDto,
    val questionHistory: List<D1HistoryDto>,
    val latestDoodleMeta: D1DoodleMetaDto? = null,
    val doodlesLatestAt: Long = 0L,
    val favoriteDoodleIds: Set<String> = emptySet(),
    val latestNudge: D1NudgeDto? = null,
    val todayNudgeCount: Int = 0,
    val photosLatestAt: Long = 0L,
    val favoritePhotoIds: Set<String> = emptySet(),
    val voiceNotes: List<D1VoiceNoteMetaDto> = emptyList(),
    val customQuestions: List<D1CustomQuestionDto> = emptyList(),
    val todayCare: DailyCareState? = null,
    val partnerTouchHolding: Boolean = false,
    val partnerTouchStartedAt: Long = 0L
)

data class D1PulsePhotoDto(
    val id: String,
    val isMine: Boolean,
    val senderName: String,
    val caption: String,
    val createdAt: Long
)

data class D1PulseVoiceDto(
    val id: String,
    val isMine: Boolean,
    val senderName: String,
    val title: String,
    val unlockAt: Long,
    val createdAt: Long
)

data class D1PulseCustomQuestionDto(
    val id: String,
    val isMine: Boolean,
    val creatorName: String,
    val questionText: String,
    val createdAt: Long
)

data class D1PulseTouchDto(
    val senderName: String,
    val holdStartedAt: Long,
    val updatedAt: Long,
    val isMine: Boolean = false
)

data class D1PulseCalendarDto(
    val id: String,
    val isMine: Boolean,
    val senderName: String,
    val title: String,
    val startDateKey: String,
    val category: String,
    val createdAt: Long
)

data class D1PulseDto(
    val serverTime: Long,
    val latestNudge: D1NudgeDto?,
    val latestDoodle: D1DoodleMetaDto?,
    val latestPhoto: D1PulsePhotoDto?,
    val latestVoice: D1PulseVoiceDto?,
    val latestCustomQuestion: D1PulseCustomQuestionDto?,
    val activeTouch: D1PulseTouchDto? = null,
    val latestCalendarEvent: D1PulseCalendarDto? = null,
    val pendingRejoinRequest: D1RejoinRequestDto? = null
)

data class D1TouchStateDto(
    val myHolding: Boolean,
    val myHasPosition: Boolean = false,
    val myX: Float = 0.5f,
    val myY: Float = 0.5f,
    val partnerHolding: Boolean,
    val partnerHasPosition: Boolean = false,
    val partnerX: Float = 0.5f,
    val partnerY: Float = 0.5f,
    val bothHolding: Boolean,
    val isMatched: Boolean = false,
    val partnerName: String?,
    val partnerHoldStartedAt: Long,
    val serverTime: Long
)

/**
 * Sıfır ek bağımlılıklı Cloudflare Workers + D1 REST istemcisi.
 */
class CloudflareD1Client {

    suspend fun healthCheck(baseUrl: String): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val cleanBase = BackendConfig.normalizeBaseUrl(baseUrl)
        if (!BackendConfig.isValidUrl(cleanBase)) {
            return@withContext RepoResult.Error("Geçerli bir Worker adresi gir (https://...workers.dev).")
        }
        when (val res = request("GET", "$cleanBase/health", token = null, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> {
                if (res.data.optBoolean("ok", false)) RepoResult.Success(Unit)
                else RepoResult.Error("Sunucu yanıt verdi ama D1 bağlantısı doğrulanamadı.")
            }
        }
    }

    suspend fun createPairRoom(
        baseUrl: String,
        displayName: String,
        city: CityPreset,
        mood: MoodType,
        battery: Int
    ): RepoResult<D1PairCreateResponse> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("displayName", displayName)
            put("cityName", city.name)
            put("lat", city.latitude)
            put("lng", city.longitude)
            put("timezone", city.timezoneId)
            put("mood", mood.name)
            put("battery", battery)
        }
        when (val res = request("POST", "$baseUrl/pair/create", token = null, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                val obj = res.data
                RepoResult.Success(
                    D1PairCreateResponse(
                        deviceToken = obj.getString("deviceToken"),
                        coupleId = obj.getString("coupleId"),
                        pairCode = obj.getString("pairCode"),
                        expiresAt = obj.getLong("expiresAt")
                    )
                )
            }.getOrElse { RepoResult.Error("Sunucu yanıtı çözümlenemedi.") }
        }
    }

    suspend fun joinPairRoom(
        baseUrl: String,
        displayName: String,
        pairCode: String,
        city: CityPreset,
        mood: MoodType,
        battery: Int,
        dateKey: String
    ): RepoResult<D1JoinRoomResult> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("displayName", displayName)
            put("pairCode", pairCode)
            put("cityName", city.name)
            put("lat", city.latitude)
            put("lng", city.longitude)
            put("timezone", city.timezoneId)
            put("mood", mood.name)
            put("battery", battery)
            put("dateKey", dateKey)
        }
        when (val res = request("POST", "$baseUrl/pair/join", token = null, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseJoinResult(res.data))
            }.getOrElse { RepoResult.Error("Sunucu yanıtı çözümlenemedi.") }
        }
    }

    suspend fun pollRejoinStatus(
        baseUrl: String,
        requestId: String,
        requesterToken: String,
        dateKey: String
    ): RepoResult<D1RejoinPollResult> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("requestId", requestId)
            put("requesterToken", requesterToken)
            put("dateKey", dateKey)
        }
        when (val res = request("POST", "$baseUrl/pair/rejoin/status", token = null, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseRejoinPollResult(res.data))
            }.getOrElse { RepoResult.Error("Yeniden katılma durumu çözümlenemedi.") }
        }
    }

    suspend fun cancelRejoinRequest(
        baseUrl: String,
        requestId: String,
        requesterToken: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("requestId", requestId)
            put("requesterToken", requesterToken)
        }
        when (val res = request("POST", "$baseUrl/pair/rejoin/cancel", token = null, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun approveRejoinRequest(
        baseUrl: String,
        token: String,
        requestId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("POST", "$baseUrl/pair/rejoin/$requestId/approve", token = token, body = JSONObject())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun rejectRejoinRequest(
        baseUrl: String,
        token: String,
        requestId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("POST", "$baseUrl/pair/rejoin/$requestId/reject", token = token, body = JSONObject())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun refreshPairCode(
        baseUrl: String,
        token: String
    ): RepoResult<Pair<String, Long>> = withContext(Dispatchers.IO) {
        when (val res = request("POST", "$baseUrl/pair/refresh", token = token, body = JSONObject())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(res.data.getString("pairCode") to res.data.getLong("expiresAt"))
            }.getOrElse { RepoResult.Error("Kod yenilenemedi.") }
        }
    }

    suspend fun unpair(baseUrl: String, token: String): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("POST", "$baseUrl/pair/unpair", token = token, body = JSONObject())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun fetchState(
        baseUrl: String,
        token: String,
        dateKey: String,
        isBackground: Boolean = false
    ): RepoResult<D1CoupleStateDto> = withContext(Dispatchers.IO) {
        val query = if (isBackground) "date=$dateKey&bg=1" else "date=$dateKey"
        when (val res = request("GET", "$baseUrl/state?$query", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseCoupleState(res.data))
            }.getOrElse { RepoResult.Error("Veri senkronize edilemedi.") }
        }
    }

    suspend fun updateProfile(
        baseUrl: String,
        token: String,
        displayName: String,
        city: CityPreset,
        mood: MoodType,
        battery: Int,
        avatarBase64: String? = null,
        updateAvatar: Boolean = false
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("displayName", displayName)
            put("cityName", city.name)
            put("lat", city.latitude)
            put("lng", city.longitude)
            put("timezone", city.timezoneId)
            put("mood", mood.name)
            put("battery", battery)
            if (updateAvatar) {
                put("avatarBase64", avatarBase64 ?: JSONObject.NULL)
            }
        }
        when (val res = request("POST", "$baseUrl/profile", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun addCountdown(
        baseUrl: String,
        token: String,
        title: String,
        type: CountdownEventType,
        targetAtMillis: Long,
        endAtMillis: Long? = null,
        isPrimary: Boolean,
        note: String
    ): RepoResult<String> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("title", title)
            put("type", type.name)
            put("targetAt", targetAtMillis)
            if (endAtMillis != null && endAtMillis > targetAtMillis) {
                put("endAt", endAtMillis)
            }
            put("isPrimary", isPrimary)
            put("note", note)
        }
        when (val res = request("POST", "$baseUrl/countdowns", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(res.data.getString("id"))
            }.getOrElse { RepoResult.Error("Sayaç eklenemedi.") }
        }
    }

    suspend fun setPrimaryCountdown(
        baseUrl: String,
        token: String,
        eventId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("POST", "$baseUrl/countdowns/$eventId/primary", token = token, body = JSONObject())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun deleteCountdown(
        baseUrl: String,
        token: String,
        eventId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("DELETE", "$baseUrl/countdowns/$eventId", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun submitDailyAnswer(
        baseUrl: String,
        token: String,
        dateKey: String,
        answerText: String
    ): RepoResult<D1QuestionDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("dateKey", dateKey)
            put("answerText", answerText)
        }
        when (val res = request("POST", "$baseUrl/question/answer", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseQuestion(res.data))
            }.getOrElse { RepoResult.Error("Cevap gönderilemedi.") }
        }
    }

    // ---- Faz 2 API Metotları ----

    suspend fun fetchLatestDoodle(
        baseUrl: String,
        token: String
    ): RepoResult<D1DoodleDto?> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/doodle", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                if (res.data.isNull("doodle")) {
                    RepoResult.Success(null)
                } else {
                    val o = res.data.getJSONObject("doodle")
                    RepoResult.Success(
                        D1DoodleDto(
                            id = o.getString("id"),
                            senderName = o.optString("senderName", "Eşin"),
                            isMine = o.optBoolean("isMine", false),
                            imageBase64 = o.getString("imageBase64"),
                            note = o.optString("note", ""),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            isFavorite = o.optBoolean("isFavorite", false)
                        )
                    )
                }
            }.getOrElse { RepoResult.Error("Çizim alınamadı.") }
        }
    }

    suspend fun fetchDoodles(
        baseUrl: String,
        token: String
    ): RepoResult<List<D1DoodleDto>> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/doodles", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                val arr = res.data.optJSONArray("doodles") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            D1DoodleDto(
                                id = o.getString("id"),
                                senderName = o.optString("senderName", "Eşin"),
                                isMine = o.optBoolean("isMine", false),
                                imageBase64 = o.getString("imageBase64"),
                                note = o.optString("note", ""),
                                createdAt = o.optLong("createdAt", 0L),
                                isFavorite = o.optBoolean("isFavorite", false)
                            )
                        )
                    }
                }
                RepoResult.Success(list)
            }.getOrElse { RepoResult.Error("Çizimler alınamadı.") }
        }
    }

    suspend fun sendDoodle(
        baseUrl: String,
        token: String,
        imageBase64: String,
        note: String
    ): RepoResult<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("imageBase64", imageBase64)
            put("note", note)
        }
        when (val res = request("POST", "$baseUrl/doodle", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(res.data.getString("id") to res.data.optLong("createdAt", System.currentTimeMillis()))
            }.getOrElse { RepoResult.Error("Çizim gönderilemedi.") }
        }
    }

    suspend fun sendNudge(
        baseUrl: String,
        token: String,
        message: String,
        emoji: String
    ): RepoResult<D1NudgeDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("message", message)
            put("emoji", emoji)
        }
        when (val res = request("POST", "$baseUrl/nudge", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseNudge(res.data))
            }.getOrElse { RepoResult.Error("Gönderilemedi.") }
        }
    }

    suspend fun fetchPhotos(
        baseUrl: String,
        token: String
    ): RepoResult<List<D1PhotoDto>> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/photos", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                val arr = res.data.optJSONArray("photos") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            D1PhotoDto(
                                id = o.getString("id"),
                                dateKey = o.getString("dateKey"),
                                senderName = o.optString("senderName", "Eşin"),
                                isMine = o.optBoolean("isMine", false),
                                imageBase64 = o.getString("imageBase64"),
                                caption = o.optString("caption", ""),
                                createdAt = o.optLong("createdAt", 0L),
                                isFavorite = o.optBoolean("isFavorite", false)
                            )
                        )
                    }
                }
                RepoResult.Success(list)
            }.getOrElse { RepoResult.Error("Fotoğraflar alınamadı.") }
        }
    }

    suspend fun uploadDailyPhoto(
        baseUrl: String,
        token: String,
        dateKey: String,
        imageBase64: String,
        caption: String
    ): RepoResult<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("dateKey", dateKey)
            put("imageBase64", imageBase64)
            put("caption", caption)
        }
        when (val res = request("POST", "$baseUrl/photos", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(res.data.getString("id") to res.data.optLong("createdAt", System.currentTimeMillis()))
            }.getOrElse { RepoResult.Error("Fotoğraf yüklenemedi.") }
        }
    }

    suspend fun uploadVoiceNote(
        baseUrl: String,
        token: String,
        title: String,
        audioBase64: String,
        durationSec: Int,
        unlockAtMillis: Long
    ): RepoResult<Triple<String, Long, Long>> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("title", title)
            put("audioBase64", audioBase64)
            put("durationSec", durationSec)
            put("unlockAt", unlockAtMillis)
        }
        when (val res = request("POST", "$baseUrl/voice-notes", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(
                    Triple(
                        res.data.getString("id"),
                        res.data.optLong("unlockAt", unlockAtMillis),
                        res.data.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }.getOrElse { RepoResult.Error("Sesli not gönderilemedi.") }
        }
    }

    suspend fun fetchVoiceNoteAudio(
        baseUrl: String,
        token: String,
        noteId: String
    ): RepoResult<String> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/voice-notes/$noteId/audio", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(res.data.getString("audioBase64"))
            }.getOrElse { RepoResult.Error("Ses kaydı açılamadı.") }
        }
    }

    suspend fun deleteVoiceNote(
        baseUrl: String,
        token: String,
        noteId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("DELETE", "$baseUrl/voice-notes/$noteId", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun toggleFavorite(
        baseUrl: String,
        token: String,
        itemType: String,
        itemId: String
    ): RepoResult<Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("itemType", itemType)
            put("itemId", itemId)
        }
        when (val res = request("POST", "$baseUrl/favorites/toggle", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(res.data.optBoolean("isFavorite", false))
        }
    }

    suspend fun createCustomQuestion(
        baseUrl: String,
        token: String,
        questionText: String,
        category: String
    ): RepoResult<D1CustomQuestionDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("questionText", questionText)
            put("category", category)
        }
        when (val res = request("POST", "$baseUrl/custom-questions", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseCustomQuestion(res.data))
            }.getOrElse { RepoResult.Error("Soru eklenemedi.") }
        }
    }

    suspend fun answerCustomQuestion(
        baseUrl: String,
        token: String,
        questionId: String,
        answerText: String
    ): RepoResult<D1CustomQuestionDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("answerText", answerText)
        }
        when (val res = request("POST", "$baseUrl/custom-questions/$questionId/answer", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseCustomQuestion(res.data))
            }.getOrElse { RepoResult.Error("Cevap gönderilemedi.") }
        }
    }

    suspend fun deleteCustomQuestion(
        baseUrl: String,
        token: String,
        questionId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("DELETE", "$baseUrl/custom-questions/$questionId", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun fetchPulse(
        baseUrl: String,
        token: String
    ): RepoResult<D1PulseDto> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/pulse", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                val o = res.data
                val nudgeObj = if (o.isNull("latestNudge")) null else o.optJSONObject("latestNudge")
                val doodleObj = if (o.isNull("latestDoodle")) null else o.optJSONObject("latestDoodle")
                val photoObj = if (o.isNull("latestPhoto")) null else o.optJSONObject("latestPhoto")
                val voiceObj = if (o.isNull("latestVoice")) null else o.optJSONObject("latestVoice")
                val customQObj = if (o.isNull("latestCustomQuestion")) null else o.optJSONObject("latestCustomQuestion")
                val touchObj = if (o.isNull("activeTouch")) null else o.optJSONObject("activeTouch")
                val calObj = if (o.isNull("latestCalendarEvent")) null else o.optJSONObject("latestCalendarEvent")
                val rejoinObj = if (o.isNull("pendingRejoinRequest")) null else o.optJSONObject("pendingRejoinRequest")

                RepoResult.Success(
                    D1PulseDto(
                        serverTime = o.optLong("serverTime", System.currentTimeMillis()),
                        latestNudge = nudgeObj?.let { D1JsonParser.parseNudge(it) },
                        latestDoodle = doodleObj?.let {
                            D1DoodleMetaDto(
                                id = it.getString("id"),
                                senderName = it.optString("senderName", "Eşin"),
                                isMine = it.optBoolean("isMine", false),
                                note = it.optString("note", ""),
                                createdAt = it.optLong("createdAt", 0L)
                            )
                        },
                        latestPhoto = photoObj?.let {
                            D1PulsePhotoDto(
                                id = it.getString("id"),
                                isMine = it.optBoolean("isMine", false),
                                senderName = it.optString("senderName", "Eşin"),
                                caption = it.optString("caption", ""),
                                createdAt = it.optLong("createdAt", 0L)
                            )
                        },
                        latestVoice = voiceObj?.let {
                            D1PulseVoiceDto(
                                id = it.getString("id"),
                                isMine = it.optBoolean("isMine", false),
                                senderName = it.optString("senderName", "Eşin"),
                                title = it.optString("title", "Sesli Not"),
                                unlockAt = it.optLong("unlockAt", 0L),
                                createdAt = it.optLong("createdAt", 0L)
                            )
                        },
                        latestCustomQuestion = customQObj?.let {
                            D1PulseCustomQuestionDto(
                                id = it.getString("id"),
                                isMine = it.optBoolean("isMine", false),
                                creatorName = it.optString("creatorName", "Eşin"),
                                questionText = it.optString("questionText", ""),
                                createdAt = it.optLong("createdAt", 0L)
                            )
                        },
                        activeTouch = touchObj?.let {
                            D1PulseTouchDto(
                                senderName = it.optString("senderName", "Eşin"),
                                holdStartedAt = it.optLong("holdStartedAt", 0L),
                                updatedAt = it.optLong("updatedAt", 0L),
                                isMine = it.optBoolean("isMine", false)
                            )
                        },
                        latestCalendarEvent = calObj?.let {
                            D1PulseCalendarDto(
                                id = it.getString("id"),
                                isMine = it.optBoolean("isMine", false),
                                senderName = it.optString("senderName", "Eşin"),
                                title = it.optString("title", "Takvim Planı"),
                                startDateKey = it.optString("startDateKey", ""),
                                category = it.optString("category", CalendarCategory.DATE_PLAN.name),
                                createdAt = it.optLong("createdAt", 0L)
                            )
                        },
                        pendingRejoinRequest = D1JsonParser.parseRejoinRequest(rejoinObj)
                    )
                )
            }.getOrElse { RepoResult.Error("Nabız yanıtı çözümlenemedi.") }
        }
    }

    suspend fun updateTouchPresence(
        baseUrl: String,
        token: String,
        isHolding: Boolean,
        x: Float = 0.5f,
        y: Float = 0.5f
    ): RepoResult<D1TouchStateDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("isHolding", isHolding)
            put("x", x.coerceIn(0f, 1f).toDouble())
            put("y", y.coerceIn(0f, 1f).toDouble())
        }
        when (val res = request("POST", "$baseUrl/touch", token = token, body = body, timeoutMs = 5_000)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> parseTouchResponse(res.data)
        }
    }

    suspend fun fetchTouchPresence(
        baseUrl: String,
        token: String
    ): RepoResult<D1TouchStateDto> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/touch", token = token, body = null, timeoutMs = 5_000)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> parseTouchResponse(res.data)
        }
    }

    private fun parseTouchResponse(o: JSONObject): RepoResult<D1TouchStateDto> = runCatching {
        val myHolding = o.optBoolean("myHolding", false)
        val partnerHolding = o.optBoolean("partnerHolding", false)
        RepoResult.Success(
            D1TouchStateDto(
                myHolding = myHolding,
                myHasPosition = o.optBoolean("myHasPosition", myHolding),
                myX = o.optDouble("myX", 0.5).toFloat().coerceIn(0f, 1f),
                myY = o.optDouble("myY", 0.5).toFloat().coerceIn(0f, 1f),
                partnerHolding = partnerHolding,
                partnerHasPosition = o.optBoolean("partnerHasPosition", partnerHolding),
                partnerX = o.optDouble("partnerX", 0.5).toFloat().coerceIn(0f, 1f),
                partnerY = o.optDouble("partnerY", 0.5).toFloat().coerceIn(0f, 1f),
                bothHolding = o.optBoolean("bothHolding", false),
                isMatched = o.optBoolean("isMatched", false),
                partnerName = if (o.isNull("partnerName")) null else o.optString("partnerName").takeIf { it.isNotBlank() },
                partnerHoldStartedAt = o.optLong("partnerHoldStartedAt", 0L),
                serverTime = o.optLong("serverTime", System.currentTimeMillis())
            )
        )
    }.getOrElse { RepoResult.Error("Dokunma durumu alınamadı.") }

    // ---- Ortak Takvim API Metotları ----

    suspend fun createCalendarEvent(
        baseUrl: String,
        token: String,
        event: CalendarEventItem
    ): RepoResult<CalendarEventItem> = withContext(Dispatchers.IO) {
        val body = D1JsonParser.calendarEventToJson(event)
        when (val res = request("POST", "$baseUrl/calendar", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseCalendarEvent(res.data.getJSONObject("event")))
            }.getOrElse { RepoResult.Error("Takvim etkinliği kaydedilemedi.") }
        }
    }

    suspend fun updateCalendarEvent(
        baseUrl: String,
        token: String,
        event: CalendarEventItem
    ): RepoResult<CalendarEventItem> = withContext(Dispatchers.IO) {
        val body = D1JsonParser.calendarEventToJson(event)
        when (val res = request("PUT", "$baseUrl/calendar/${event.id}", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseCalendarEvent(res.data.getJSONObject("event")))
            }.getOrElse { RepoResult.Error("Takvim etkinliği güncellenemedi.") }
        }
    }

    suspend fun toggleCalendarEventCompleted(
        baseUrl: String,
        token: String,
        eventId: String
    ): RepoResult<Boolean> = withContext(Dispatchers.IO) {
        when (val res = request("POST", "$baseUrl/calendar/$eventId/toggle", token = token, body = JSONObject())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(res.data.optBoolean("isCompleted", false))
        }
    }

    suspend fun deleteCalendarEvent(
        baseUrl: String,
        token: String,
        eventId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("DELETE", "$baseUrl/calendar/$eventId", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun saveDailyCare(
        baseUrl: String,
        token: String,
        dateKey: String,
        myLog: MemberCareLog
    ): RepoResult<DailyCareState> = withContext(Dispatchers.IO) {
        val body = D1JsonParser.memberCareToJson(dateKey, myLog)
        when (val res = request("POST", "$baseUrl/care", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> {
                val parsed = D1JsonParser.parseDailyCare(
                    if (res.data.isNull("todayCare")) null else res.data.optJSONObject("todayCare")
                )
                if (parsed != null) RepoResult.Success(parsed)
                else RepoResult.Error("Yemek ve su bilgisi güncellenemedi.")
            }
        }
    }

    private fun request(
        method: String,
        fullUrl: String,
        token: String?,
        body: JSONObject?,
        timeoutMs: Int = 15_000
    ): RepoResult<JSONObject> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }
                .orEmpty()
            val json = if (text.isNotBlank()) JSONObject(text) else JSONObject()

            if (code in 200..299) {
                RepoResult.Success(json)
            } else {
                val msg = json.optString("error").takeIf { it.isNotBlank() }
                    ?: "Sunucu hatası ($code)"
                RepoResult.Error(msg)
            }
        } catch (e: Exception) {
            RepoResult.Error("Bağlantı kurulamadı. İnternetini veya Worker adresini kontrol et.")
        } finally {
            conn?.disconnect()
        }
    }
}

object D1JsonParser {

    fun parseRejoinRequest(o: JSONObject?): D1RejoinRequestDto? {
        if (o == null) return null
        val id = o.optString("id").takeIf { it.isNotBlank() } ?: return null
        return D1RejoinRequestDto(
            id = id,
            pairCode = o.optString("pairCode", ""),
            displayName = o.optString("displayName", "Eşin"),
            cityName = o.optString("cityName", ""),
            createdAt = o.optLong("createdAt", 0L),
            expiresAt = o.optLong("expiresAt", 0L)
        )
    }

    fun resolveJoinStatusKind(rawStatus: String?): String {
        return if (rawStatus?.trim()?.uppercase() == "PENDING_APPROVAL") "PENDING_APPROVAL" else "JOINED"
    }

    fun resolveRejoinPollStatusKind(rawStatus: String?): String {
        return when (rawStatus?.trim()?.uppercase()) {
            "PENDING" -> "PENDING"
            "APPROVED" -> "APPROVED"
            "REJECTED" -> "REJECTED"
            "CANCELLED" -> "CANCELLED"
            else -> "EXPIRED"
        }
    }

    fun parseJoinResult(obj: JSONObject): D1JoinRoomResult {
        if (resolveJoinStatusKind(obj.optString("status", "")) == "PENDING_APPROVAL") {
            return D1JoinRoomResult.PendingApproval(
                requestId = obj.getString("requestId"),
                requesterToken = obj.getString("requesterToken"),
                pairCode = obj.optString("pairCode", ""),
                expiresAt = obj.optLong("expiresAt", 0L)
            )
        }
        return D1JoinRoomResult.Joined(
            deviceToken = obj.getString("deviceToken"),
            state = parseCoupleState(obj)
        )
    }

    fun parseRejoinPollResult(obj: JSONObject): D1RejoinPollResult {
        return when (resolveRejoinPollStatusKind(obj.optString("status", "EXPIRED"))) {
            "PENDING" -> D1RejoinPollResult.Pending(expiresAt = obj.optLong("expiresAt", 0L))
            "APPROVED" -> D1RejoinPollResult.Approved(
                deviceToken = obj.getString("deviceToken"),
                state = parseCoupleState(obj)
            )
            "REJECTED" -> D1RejoinPollResult.Rejected
            "CANCELLED" -> D1RejoinPollResult.Cancelled
            else -> D1RejoinPollResult.Expired
        }
    }

    fun parseCoupleState(obj: JSONObject): D1CoupleStateDto {
        val cObj = obj.getJSONObject("couple")
        val meObj = obj.getJSONObject("me")
        val partnerObj = if (obj.isNull("partner")) null else obj.optJSONObject("partner")
        val rejoinObj = if (obj.isNull("pendingRejoinRequest")) null else obj.optJSONObject("pendingRejoinRequest")
        val countdownArr = obj.optJSONArray("countdowns") ?: JSONArray()
        val calendarArr = obj.optJSONArray("calendarEvents") ?: JSONArray()
        val historyArr = obj.optJSONArray("questionHistory") ?: JSONArray()
        val questionObj = obj.getJSONObject("todayQuestion")
        val doodleMetaObj = if (obj.isNull("latestDoodleMeta")) null else obj.optJSONObject("latestDoodleMeta")
        val nudgeObj = if (obj.isNull("latestNudge")) null else obj.optJSONObject("latestNudge")
        val voiceNotesArr = obj.optJSONArray("voiceNotes") ?: JSONArray()
        val customQuestionsArr = obj.optJSONArray("customQuestions") ?: JSONArray()
        val favPhotosArr = obj.optJSONArray("favoritePhotoIds") ?: JSONArray()
        val favPhotoIds = buildSet {
            for (i in 0 until favPhotosArr.length()) {
                val id = favPhotosArr.optString(i)
                if (id.isNotBlank()) add(id)
            }
        }
        val favDoodlesArr = obj.optJSONArray("favoriteDoodleIds") ?: JSONArray()
        val favDoodleIds = buildSet {
            for (i in 0 until favDoodlesArr.length()) {
                val id = favDoodlesArr.optString(i)
                if (id.isNotBlank()) add(id)
            }
        }

        return D1CoupleStateDto(
            coupleId = cObj.getString("id"),
            pairCode = cObj.getString("pairCode"),
            expiresAt = cObj.optLong("expiresAt", 0L),
            pairedAt = if (cObj.isNull("pairedAt")) null else cObj.optLong("pairedAt"),
            anniversaryAt = if (cObj.isNull("anniversaryAt")) null else cObj.optLong("anniversaryAt"),
            isPaired = cObj.optBoolean("isPaired", partnerObj != null),
            partnerConnected = cObj.optBoolean("partnerConnected", partnerObj != null),
            me = parseMember(meObj),
            partner = partnerObj?.let { parseMember(it) },
            pendingRejoinRequest = parseRejoinRequest(rejoinObj),
            countdowns = parseCountdowns(countdownArr),
            calendarEvents = parseCalendarEvents(calendarArr),
            todayQuestion = parseQuestion(questionObj),
            questionHistory = parseHistory(historyArr),
            latestDoodleMeta = doodleMetaObj?.let {
                D1DoodleMetaDto(
                    id = it.getString("id"),
                    senderName = it.optString("senderName", "Eşin"),
                    isMine = it.optBoolean("isMine", false),
                    note = it.optString("note", ""),
                    createdAt = it.optLong("createdAt", 0L)
                )
            },
            doodlesLatestAt = obj.optLong("doodlesLatestAt", doodleMetaObj?.optLong("createdAt", 0L) ?: 0L),
            favoriteDoodleIds = favDoodleIds,
            latestNudge = nudgeObj?.let { parseNudge(it) },
            todayNudgeCount = obj.optInt("todayNudgeCount", 0),
            photosLatestAt = obj.optLong("photosLatestAt", 0L),
            favoritePhotoIds = favPhotoIds,
            voiceNotes = parseVoiceNotesMeta(voiceNotesArr),
            customQuestions = buildList {
                for (i in 0 until customQuestionsArr.length()) {
                    add(parseCustomQuestion(customQuestionsArr.getJSONObject(i)))
                }
            },
            todayCare = parseDailyCare(if (obj.isNull("todayCare")) null else obj.optJSONObject("todayCare")),
            partnerTouchHolding = obj.optBoolean("partnerTouchHolding", false),
            partnerTouchStartedAt = obj.optLong("partnerTouchStartedAt", 0L)
        )
    }

    fun memberCareToJson(dateKey: String, log: MemberCareLog): JSONObject = JSONObject().apply {
        put("dateKey", dateKey)
        put("breakfastAt", log.breakfastAtMillis ?: JSONObject.NULL)
        put("lunchAt", log.lunchAtMillis ?: JSONObject.NULL)
        put("dinnerAt", log.dinnerAtMillis ?: JSONObject.NULL)
        put("snackAt", log.lastSnackAtMillis ?: JSONObject.NULL)
        val snackArr = JSONArray()
        log.snackTimesMillis.sorted().takeLast(24).forEach { snackArr.put(it) }
        put("snackTimes", snackArr)
        val waterArr = JSONArray()
        log.waterTimesMillis.sorted().takeLast(24).forEach { waterArr.put(it) }
        put("waterTimes", waterArr)
    }

    fun parseMemberCareLog(o: JSONObject?): MemberCareLog {
        if (o == null) return MemberCareLog()
        fun optPosLong(key: String): Long? {
            if (!o.has(key) || o.isNull(key)) return null
            return o.optLong(key, 0L).takeIf { it > 0L }
        }
        fun parseLongList(key: String): List<Long> {
            val arr = o.optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val ts = arr.optLong(i, 0L)
                    if (ts > 0L) add(ts)
                }
            }.sorted().takeLast(24)
        }
        val parsedSnacks = parseLongList("snackTimes")
        val legacySnack = optPosLong("snackAt")
        val snackTimes = if (parsedSnacks.isNotEmpty()) parsedSnacks else listOfNotNull(legacySnack)
        return MemberCareLog(
            breakfastAtMillis = optPosLong("breakfastAt"),
            lunchAtMillis = optPosLong("lunchAt"),
            dinnerAtMillis = optPosLong("dinnerAt"),
            snackTimesMillis = snackTimes,
            waterTimesMillis = parseLongList("waterTimes")
        )
    }

    fun parseDailyCare(o: JSONObject?): DailyCareState? {
        if (o == null) return null
        val dateKey = o.optString("dateKey").takeIf { it.isNotBlank() } ?: return null
        val myObj = if (o.isNull("my")) null else o.optJSONObject("my")
        val partnerObj = if (o.isNull("partner")) null else o.optJSONObject("partner")
        return DailyCareState(
            dateKey = dateKey,
            my = parseMemberCareLog(myObj),
            partner = parseMemberCareLog(partnerObj)
        )
    }

    fun parseCustomQuestion(o: JSONObject): D1CustomQuestionDto {
        val rawMy = if (o.isNull("myAnswer")) null else o.optString("myAnswer").takeIf { it.isNotBlank() }
        val rawPartner = if (o.isNull("partnerAnswer")) null else o.optString("partnerAnswer").takeIf { it.isNotBlank() }
        val partnerHas = o.optBoolean("partnerHasAnswered", rawPartner != null)
        val unlocked = rawMy != null && partnerHas && rawPartner != null
        return D1CustomQuestionDto(
            id = o.getString("id"),
            creatorName = o.optString("creatorName", "Eşin"),
            isCreatedByMe = o.optBoolean("isCreatedByMe", false),
            questionText = o.optString("questionText", ""),
            category = o.optString("category", "Özel"),
            createdAt = o.optLong("createdAt", 0L),
            myAnswer = rawMy,
            partnerHasAnswered = partnerHas,
            isUnlocked = unlocked,
            partnerAnswer = if (unlocked) rawPartner else null
        )
    }

    fun parseNudge(o: JSONObject): D1NudgeDto = D1NudgeDto(
        id = o.getString("id"),
        senderName = o.optString("senderName", "Eşin"),
        isMine = o.optBoolean("isMine", false),
        message = o.optString("message", "Seni özledim"),
        emoji = o.optString("emoji", "💓"),
        createdAt = o.optLong("createdAt", 0L)
    )

    fun parseVoiceNotesMeta(arr: JSONArray): List<D1VoiceNoteMetaDto> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                D1VoiceNoteMetaDto(
                    id = o.getString("id"),
                    senderName = o.optString("senderName", "Eşin"),
                    isMine = o.optBoolean("isMine", false),
                    title = o.optString("title", "Sesli Not"),
                    durationSec = o.optInt("durationSec", 1),
                    unlockAt = o.optLong("unlockAt", 0L),
                    createdAt = o.optLong("createdAt", 0L),
                    isUnlocked = o.optBoolean("isUnlocked", false),
                    isFavorite = o.optBoolean("isFavorite", false)
                )
            )
        }
    }

    fun parseMember(obj: JSONObject): D1MemberDto {
        val cityName = obj.optString("cityName", "İstanbul")
        val preset = CityPresets.all.firstOrNull { it.name.equals(cityName, ignoreCase = true) }
            ?: CityPreset(
                name = cityName,
                country = "",
                latitude = obj.optDouble("lat", 41.0082),
                longitude = obj.optDouble("lng", 28.9784),
                timezoneId = obj.optString("timezone", "Europe/Istanbul")
            )
        val moodStr = obj.optString("mood", MoodType.HAPPY.name)
        val avatar = if (obj.has("avatarBase64") && !obj.isNull("avatarBase64")) {
            obj.optString("avatarBase64").takeIf { it.isNotBlank() }
        } else null
        return D1MemberDto(
            displayName = obj.optString("displayName", "—"),
            city = preset,
            mood = MoodType.entries.firstOrNull { it.name == moodStr } ?: MoodType.HAPPY,
            battery = obj.optInt("battery", 80),
            avatarBase64 = avatar
        )
    }

    fun parseCountdowns(arr: JSONArray): List<CountdownEvent> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val typeStr = o.optString("type", CountdownEventType.CUSTOM.name)
            add(
                CountdownEvent(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    type = CountdownEventType.entries.firstOrNull { it.name == typeStr }
                        ?: CountdownEventType.CUSTOM,
                    targetAtMillis = o.getLong("targetAt"),
                    endAtMillis = if (o.isNull("endAt") || !o.has("endAt")) null else o.optLong("endAt").takeIf { it > 0L },
                    isPrimary = o.optBoolean("isPrimary", false),
                    note = o.optString("note", "")
                )
            )
        }
    }

    fun parseQuestion(obj: JSONObject): D1QuestionDto {
        val rawMy = if (obj.isNull("myAnswer")) null else obj.optString("myAnswer").takeIf { it.isNotBlank() }
        val rawPartner = if (obj.isNull("partnerAnswer")) null else obj.optString("partnerAnswer").takeIf { it.isNotBlank() }
        val partnerHas = obj.optBoolean("partnerHasAnswered", rawPartner != null)
        return buildQuestionDto(
            dateKey = obj.getString("dateKey"),
            rawMyAnswer = rawMy,
            partnerHasAnswered = partnerHas,
            rawPartnerAnswer = rawPartner
        )
    }

    fun buildQuestionDto(
        dateKey: String,
        rawMyAnswer: String?,
        partnerHasAnswered: Boolean,
        rawPartnerAnswer: String?
    ): D1QuestionDto {
        val myClean = rawMyAnswer?.trim()?.takeIf { it.isNotEmpty() }
        val partnerClean = rawPartnerAnswer?.trim()?.takeIf { it.isNotEmpty() }
        val unlocked = myClean != null && partnerHasAnswered && partnerClean != null
        return D1QuestionDto(
            dateKey = dateKey,
            myAnswer = myClean,
            partnerHasAnswered = partnerHasAnswered,
            isUnlocked = unlocked,
            // İstemci tarafında ikinci güvenlik katmanı: kilit açık değilse daima null.
            partnerAnswer = if (unlocked) partnerClean else null
        )
    }

    fun parseHistory(arr: JSONArray): List<D1HistoryDto> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val myA = o.optString("myAnswer")
            val pA = o.optString("partnerAnswer")
            if (myA.isNotBlank() && pA.isNotBlank()) {
                add(
                    D1HistoryDto(
                        dateKey = o.getString("dateKey"),
                        myAnswer = myA,
                        partnerAnswer = pA
                    )
                )
            }
        }
    }

    fun calendarEventToJson(e: CalendarEventItem): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("title", e.title)
        put("description", e.description)
        put("location", e.location)
        put("startDateKey", e.startDateKey)
        put("endDateKey", e.endDateKey)
        if (!e.isAllDay && e.startTimeMinutes != null) put("startTimeMinutes", e.startTimeMinutes) else put("startTimeMinutes", JSONObject.NULL)
        if (!e.isAllDay && e.endTimeMinutes != null) put("endTimeMinutes", e.endTimeMinutes) else put("endTimeMinutes", JSONObject.NULL)
        put("isAllDay", e.isAllDay)
        put("category", e.category.name)
        put("ownerScope", e.ownerScope.name)
        put("availability", e.availability.name)
        put("recurrence", e.recurrence.name)
        put("isCompleted", e.isCompleted)
        put("createdByName", e.createdByName)
        put("isCreatedByMe", e.isCreatedByMe)
        put("createdAtMillis", e.createdAtMillis)
        put("updatedAtMillis", e.updatedAtMillis)
    }

    fun parseCalendarEvents(arr: JSONArray): List<CalendarEventItem> = buildList {
        for (i in 0 until arr.length()) {
            runCatching { parseCalendarEvent(arr.getJSONObject(i)) }.getOrNull()?.let { add(it) }
        }
    }

    fun parseCalendarEvent(o: JSONObject): CalendarEventItem {
        val catStr = o.optString("category", CalendarCategory.DATE_PLAN.name)
        val ownerStr = o.optString("ownerScope", CalendarOwnerScope.BOTH.name)
        val availStr = o.optString("availability", CalendarAvailability.FREE.name)
        val recStr = o.optString("recurrence", CalendarRecurrence.NONE.name)
        val isAllDay = o.optBoolean("isAllDay", true)
        val startKey = o.optString("startDateKey", "")
        val endKey = o.optString("endDateKey", startKey).ifBlank { startKey }
        return CalendarEventItem(
            id = o.getString("id"),
            title = o.optString("title", "Plan"),
            description = o.optString("description", ""),
            location = o.optString("location", ""),
            startDateKey = startKey,
            endDateKey = endKey,
            startTimeMinutes = if (isAllDay || o.isNull("startTimeMinutes")) null else o.optInt("startTimeMinutes"),
            endTimeMinutes = if (isAllDay || o.isNull("endTimeMinutes")) null else o.optInt("endTimeMinutes"),
            isAllDay = isAllDay,
            category = CalendarCategory.entries.firstOrNull { it.name == catStr } ?: CalendarCategory.DATE_PLAN,
            ownerScope = CalendarOwnerScope.entries.firstOrNull { it.name == ownerStr } ?: CalendarOwnerScope.BOTH,
            availability = CalendarAvailability.entries.firstOrNull { it.name == availStr } ?: CalendarAvailability.FREE,
            recurrence = CalendarRecurrence.entries.firstOrNull { it.name == recStr } ?: CalendarRecurrence.NONE,
            isCompleted = o.optBoolean("isCompleted", false),
            createdByName = o.optString("createdByName", ""),
            isCreatedByMe = o.optBoolean("isCreatedByMe", false),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L)
        )
    }
}
