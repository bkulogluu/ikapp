package com.example.ikapp.core.data

import com.example.ikapp.core.model.BucketCategory
import com.example.ikapp.core.model.CityPreset
import com.example.ikapp.core.model.CityPresets
import com.example.ikapp.core.model.CompanionType
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.CountdownEventType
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
    val battery: Int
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
    val createdAt: Long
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

data class D1CoupleStateDto(
    val coupleId: String,
    val pairCode: String,
    val expiresAt: Long,
    val pairedAt: Long?,
    val anniversaryAt: Long?,
    val isPaired: Boolean,
    val me: D1MemberDto,
    val partner: D1MemberDto?,
    val countdowns: List<CountdownEvent>,
    val todayQuestion: D1QuestionDto,
    val questionHistory: List<D1HistoryDto>,
    val latestDoodleMeta: D1DoodleMetaDto? = null,
    val latestNudge: D1NudgeDto? = null,
    val todayNudgeCount: Int = 0,
    val photosLatestAt: Long = 0L,
    val favoritePhotoIds: Set<String> = emptySet(),
    val voiceNotes: List<D1VoiceNoteMetaDto> = emptyList(),
    val customQuestions: List<D1CustomQuestionDto> = emptyList(),
    val companion: D1CompanionDto? = null,
    val bucketItems: List<D1BucketItemDto> = emptyList(),
    val timeCapsules: List<D1TimeCapsuleDto> = emptyList(),
    val quizResults: List<D1QuizResultDto> = emptyList()
)

data class D1CompanionDto(
    val companionType: CompanionType,
    val name: String,
    val streakDays: Int,
    val bestStreak: Int,
    val carePoints: Int,
    val stage: Int,
    val health: Int,
    val caredByMeToday: Boolean,
    val caredByPartnerToday: Boolean,
    val lastInteractionAt: Long
)

data class D1BucketItemDto(
    val id: String,
    val title: String,
    val category: BucketCategory,
    val isCompleted: Boolean,
    val createdByName: String,
    val completedByName: String?,
    val createdAt: Long,
    val completedAt: Long?
)

data class D1TimeCapsuleDto(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val title: String,
    val moodEmoji: String,
    val unlockAt: Long,
    val createdAt: Long,
    val isUnlocked: Boolean
)

data class D1OpenedCapsuleDto(
    val id: String,
    val senderName: String,
    val title: String,
    val body: String,
    val moodEmoji: String,
    val unlockAt: Long,
    val createdAt: Long
)

data class D1QuizResultDto(
    val packId: String,
    val myAnswers: List<Int>?,
    val partnerHasSubmitted: Boolean,
    val isUnlocked: Boolean,
    val partnerAnswers: List<Int>?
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

data class D1PulseDto(
    val serverTime: Long,
    val latestNudge: D1NudgeDto?,
    val latestDoodle: D1DoodleMetaDto?,
    val latestPhoto: D1PulsePhotoDto?,
    val latestVoice: D1PulseVoiceDto?,
    val latestCustomQuestion: D1PulseCustomQuestionDto?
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
    ): RepoResult<Pair<String, D1CoupleStateDto>> = withContext(Dispatchers.IO) {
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
                val token = res.data.getString("deviceToken")
                val state = D1JsonParser.parseCoupleState(res.data)
                RepoResult.Success(token to state)
            }.getOrElse { RepoResult.Error("Sunucu yanıtı çözümlenemedi.") }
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
        dateKey: String
    ): RepoResult<D1CoupleStateDto> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/state?date=$dateKey", token = token, body = null)) {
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
        battery: Int
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("displayName", displayName)
            put("cityName", city.name)
            put("lat", city.latitude)
            put("lng", city.longitude)
            put("timezone", city.timezoneId)
            put("mood", mood.name)
            put("battery", battery)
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
        isPrimary: Boolean,
        note: String
    ): RepoResult<String> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("title", title)
            put("type", type.name)
            put("targetAt", targetAtMillis)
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
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }.getOrElse { RepoResult.Error("Çizim alınamadı.") }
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
                        }
                    )
                )
            }.getOrElse { RepoResult.Error("Nabız yanıtı çözümlenemedi.") }
        }
    }

    // ---- Faz 3 API Metotları ----

    suspend fun careCompanion(
        baseUrl: String,
        token: String,
        dateKey: String
    ): RepoResult<D1CompanionDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply { put("dateKey", dateKey) }
        when (val res = request("POST", "$baseUrl/companion/care", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseCompanion(res.data.getJSONObject("companion")))
            }.getOrElse { RepoResult.Error("Bakım kaydedilemedi.") }
        }
    }

    suspend fun updateCompanionConfig(
        baseUrl: String,
        token: String,
        companionType: CompanionType,
        name: String,
        dateKey: String
    ): RepoResult<D1CompanionDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("companionType", companionType.name)
            put("name", name)
            put("dateKey", dateKey)
        }
        when (val res = request("PUT", "$baseUrl/companion/config", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseCompanion(res.data.getJSONObject("companion")))
            }.getOrElse { RepoResult.Error("Ayarlar kaydedilemedi.") }
        }
    }

    suspend fun createBucketItem(
        baseUrl: String,
        token: String,
        title: String,
        category: BucketCategory
    ): RepoResult<D1BucketItemDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("title", title)
            put("category", category.name)
        }
        when (val res = request("POST", "$baseUrl/bucket", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseBucketItem(res.data.getJSONObject("item")))
            }.getOrElse { RepoResult.Error("Liste maddesi eklenemedi.") }
        }
    }

    suspend fun toggleBucketItem(
        baseUrl: String,
        token: String,
        itemId: String
    ): RepoResult<D1BucketItemDto> = withContext(Dispatchers.IO) {
        when (val res = request("POST", "$baseUrl/bucket/$itemId/toggle", token = token, body = JSONObject())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseBucketItem(res.data.getJSONObject("item")))
            }.getOrElse { RepoResult.Error("Durum güncellenemedi.") }
        }
    }

    suspend fun deleteBucketItem(
        baseUrl: String,
        token: String,
        itemId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("DELETE", "$baseUrl/bucket/$itemId", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun createTimeCapsule(
        baseUrl: String,
        token: String,
        title: String,
        bodyText: String,
        moodEmoji: String,
        unlockAtMillis: Long
    ): RepoResult<D1TimeCapsuleDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("title", title)
            put("body", bodyText)
            put("moodEmoji", moodEmoji)
            put("unlockAt", unlockAtMillis)
        }
        when (val res = request("POST", "$baseUrl/capsules", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseTimeCapsule(res.data.getJSONObject("capsule")))
            }.getOrElse { RepoResult.Error("Mektup kapsülü oluşturulamadı.") }
        }
    }

    suspend fun openTimeCapsule(
        baseUrl: String,
        token: String,
        capsuleId: String
    ): RepoResult<D1OpenedCapsuleDto> = withContext(Dispatchers.IO) {
        when (val res = request("GET", "$baseUrl/capsules/$capsuleId", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                val o = res.data
                RepoResult.Success(
                    D1OpenedCapsuleDto(
                        id = o.getString("id"),
                        senderName = o.optString("senderName", "Eşin"),
                        title = o.optString("title", "Mektup"),
                        body = o.getString("body"),
                        moodEmoji = o.optString("moodEmoji", "💌"),
                        unlockAt = o.optLong("unlockAt", 0L),
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }.getOrElse { RepoResult.Error("Mektup açılamadı.") }
        }
    }

    suspend fun deleteTimeCapsule(
        baseUrl: String,
        token: String,
        capsuleId: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        when (val res = request("DELETE", "$baseUrl/capsules/$capsuleId", token = token, body = null)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> RepoResult.Success(Unit)
        }
    }

    suspend fun submitQuizAnswers(
        baseUrl: String,
        token: String,
        packId: String,
        answers: List<Int>
    ): RepoResult<D1QuizResultDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("answers", JSONArray(answers))
        }
        when (val res = request("POST", "$baseUrl/quizzes/$packId/submit", token = token, body = body)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> runCatching {
                RepoResult.Success(D1JsonParser.parseQuizResult(res.data.getJSONObject("result")))
            }.getOrElse { RepoResult.Error("Test cevapları gönderilemedi.") }
        }
    }

    private fun request(
        method: String,
        fullUrl: String,
        token: String?,
        body: JSONObject?
    ): RepoResult<JSONObject> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15_000
                readTimeout = 15_000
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

    fun parseCoupleState(obj: JSONObject): D1CoupleStateDto {
        val cObj = obj.getJSONObject("couple")
        val meObj = obj.getJSONObject("me")
        val partnerObj = if (obj.isNull("partner")) null else obj.optJSONObject("partner")
        val countdownArr = obj.optJSONArray("countdowns") ?: JSONArray()
        val historyArr = obj.optJSONArray("questionHistory") ?: JSONArray()
        val questionObj = obj.getJSONObject("todayQuestion")
        val doodleMetaObj = if (obj.isNull("latestDoodleMeta")) null else obj.optJSONObject("latestDoodleMeta")
        val nudgeObj = if (obj.isNull("latestNudge")) null else obj.optJSONObject("latestNudge")
        val voiceNotesArr = obj.optJSONArray("voiceNotes") ?: JSONArray()
        val customQuestionsArr = obj.optJSONArray("customQuestions") ?: JSONArray()
        val companionObj = if (obj.isNull("companion")) null else obj.optJSONObject("companion")
        val bucketArr = obj.optJSONArray("bucketItems") ?: JSONArray()
        val capsulesArr = obj.optJSONArray("timeCapsules") ?: JSONArray()
        val quizzesArr = obj.optJSONArray("quizResults") ?: JSONArray()
        val favPhotosArr = obj.optJSONArray("favoritePhotoIds") ?: JSONArray()
        val favPhotoIds = buildSet {
            for (i in 0 until favPhotosArr.length()) {
                val id = favPhotosArr.optString(i)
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
            me = parseMember(meObj),
            partner = partnerObj?.let { parseMember(it) },
            countdowns = parseCountdowns(countdownArr),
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
            companion = companionObj?.let { parseCompanion(it) },
            bucketItems = buildList {
                for (i in 0 until bucketArr.length()) {
                    add(parseBucketItem(bucketArr.getJSONObject(i)))
                }
            },
            timeCapsules = buildList {
                for (i in 0 until capsulesArr.length()) {
                    add(parseTimeCapsule(capsulesArr.getJSONObject(i)))
                }
            },
            quizResults = buildList {
                for (i in 0 until quizzesArr.length()) {
                    add(parseQuizResult(quizzesArr.getJSONObject(i)))
                }
            }
        )
    }

    fun parseCompanion(o: JSONObject): D1CompanionDto {
        val rawType = o.optString("companionType", CompanionType.PLANT.name)
        val type = CompanionType.entries.firstOrNull { it.name == rawType } ?: CompanionType.PLANT
        return D1CompanionDto(
            companionType = type,
            name = o.optString("name", "Minik Filiz"),
            streakDays = o.optInt("streakDays", 1),
            bestStreak = o.optInt("bestStreak", 1),
            carePoints = o.optInt("carePoints", 10),
            stage = o.optInt("stage", 1),
            health = o.optInt("health", 100),
            caredByMeToday = o.optBoolean("caredByMeToday", false),
            caredByPartnerToday = o.optBoolean("caredByPartnerToday", false),
            lastInteractionAt = o.optLong("lastInteractionAt", 0L)
        )
    }

    fun parseBucketItem(o: JSONObject): D1BucketItemDto {
        val rawCat = o.optString("category", BucketCategory.MEETING.name)
        val cat = BucketCategory.entries.firstOrNull { it.name == rawCat } ?: BucketCategory.MEETING
        return D1BucketItemDto(
            id = o.getString("id"),
            title = o.optString("title", ""),
            category = cat,
            isCompleted = o.optBoolean("isCompleted", false),
            createdByName = o.optString("createdByName", ""),
            completedByName = if (o.isNull("completedByName")) null else o.optString("completedByName").takeIf { it.isNotBlank() },
            createdAt = o.optLong("createdAt", 0L),
            completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt")
        )
    }

    fun parseTimeCapsule(o: JSONObject): D1TimeCapsuleDto = D1TimeCapsuleDto(
        id = o.getString("id"),
        senderName = o.optString("senderName", "Eşin"),
        isMine = o.optBoolean("isMine", false),
        title = o.optString("title", "Mektup"),
        moodEmoji = o.optString("moodEmoji", "💌"),
        unlockAt = o.optLong("unlockAt", 0L),
        createdAt = o.optLong("createdAt", 0L),
        isUnlocked = o.optBoolean("isUnlocked", false)
    )

    fun parseQuizResult(o: JSONObject): D1QuizResultDto {
        val myArr = if (o.isNull("myAnswers")) null else o.optJSONArray("myAnswers")
        val partnerArr = if (o.isNull("partnerAnswers")) null else o.optJSONArray("partnerAnswers")
        val myList = myArr?.let { a -> buildList { for (i in 0 until a.length()) add(a.optInt(i, 0)) } }
        val partnerList = partnerArr?.let { a -> buildList { for (i in 0 until a.length()) add(a.optInt(i, 0)) } }
        val partnerHas = o.optBoolean("partnerHasSubmitted", partnerList != null)
        val unlocked = myList != null && partnerHas && partnerList != null
        return D1QuizResultDto(
            packId = o.getString("packId"),
            myAnswers = myList,
            partnerHasSubmitted = partnerHas,
            isUnlocked = unlocked,
            partnerAnswers = if (unlocked) partnerList else null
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
        return D1MemberDto(
            displayName = obj.optString("displayName", "—"),
            city = preset,
            mood = MoodType.entries.firstOrNull { it.name == moodStr } ?: MoodType.HAPPY,
            battery = obj.optInt("battery", 80)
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
}
