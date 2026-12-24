package com.example.ikapp.core.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.ikapp.core.model.BucketCategory
import com.example.ikapp.core.model.BucketListItem
import com.example.ikapp.core.model.CityPreset
import com.example.ikapp.core.model.CityPresets
import com.example.ikapp.core.model.CompanionType
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.CountdownEventType
import com.example.ikapp.core.model.CoupleCompanionState
import com.example.ikapp.core.model.CoupleInfo
import com.example.ikapp.core.model.CustomQuestionItem
import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.model.DailyQuestionHistoryItem
import com.example.ikapp.core.model.DailyQuestionState
import com.example.ikapp.core.model.DoodleItem
import com.example.ikapp.core.model.DoodleWidgetSnapshot
import com.example.ikapp.core.model.HapticStrength
import com.example.ikapp.core.model.IkappUiState
import com.example.ikapp.core.model.MoodType
import com.example.ikapp.core.model.NudgeItem
import com.example.ikapp.core.model.PairingCodeInfo
import com.example.ikapp.core.model.QuizPackResult
import com.example.ikapp.core.model.TimeCapsuleItem
import com.example.ikapp.core.model.UserProfile
import com.example.ikapp.core.model.VoiceNoteItem
import com.example.ikapp.core.model.WidgetSnapshot
import com.example.ikapp.core.security.SecurityManager
import com.example.ikapp.core.sync.PartnerLiveSyncService
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.core.util.MediaHelper
import com.example.ikapp.widget.DoodleWidgetSnapshotStore
import com.example.ikapp.widget.IkappDistanceWidgetProvider
import com.example.ikapp.widget.IkappDoodleWidgetProvider
import com.example.ikapp.widget.WidgetSyncHelper
import java.io.File
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>
    data class Error(val message: String) : RepoResult<Nothing>
}

/**
 * Kayıt/şifre gerektirmeyen 2 kişilik repository arayüzü.
 * `apiBaseUrl` tanımlıysa tüm işlemler **Cloudflare Workers + D1** üzerinde çalışır;
 * boşsa yerel demo/çevrimdışı modda çalışır.
 */
interface IkappRepository {
    val state: StateFlow<IkappUiState>
    fun completeOnboarding()
    suspend fun configureBackendUrl(rawUrl: String): RepoResult<Unit>
    fun clearBackendUrl()
    suspend fun syncNow(): RepoResult<Unit>
    suspend fun generatePairingCode(displayName: String): RepoResult<PairingCodeInfo>
    suspend fun refreshPairingCode(): RepoResult<PairingCodeInfo>
    suspend fun joinWithCode(displayName: String, code: String): RepoResult<CoupleInfo>
    fun simulatePartnerPair(displayName: String, partnerName: String = "Deniz"): CoupleInfo
    suspend fun unpair()
    fun resetSession()
    suspend fun updateProfile(displayName: String, city: CityPreset, mood: MoodType): RepoResult<Unit>
    fun updatePartnerCityForPreview(city: CityPreset)
    suspend fun addCountdownEvent(
        title: String,
        type: CountdownEventType,
        targetAtMillis: Long,
        isPrimary: Boolean,
        note: String = ""
    ): RepoResult<Unit>
    suspend fun setPrimaryCountdown(eventId: String): RepoResult<Unit>
    suspend fun deleteCountdownEvent(eventId: String): RepoResult<Unit>
    suspend fun submitDailyAnswer(answerText: String): RepoResult<Unit>
    fun simulatePartnerDailyAnswer()
    // Faz 2
    suspend fun sendDoodle(imageBase64: String, note: String): RepoResult<Unit>
    fun simulatePartnerDoodle()
    suspend fun sendNudge(message: String, emoji: String): RepoResult<Unit>
    fun simulatePartnerNudge()
    fun dismissIncomingNudge()
    suspend fun uploadDailyPhoto(imageBase64: String, caption: String): RepoResult<Unit>
    fun simulatePartnerPhoto()
    suspend fun uploadVoiceNote(
        title: String,
        audioBase64: String,
        durationSec: Int,
        unlockAtMillis: Long
    ): RepoResult<Unit>
    suspend fun loadVoiceNoteAudio(noteId: String): RepoResult<String>
    suspend fun deleteVoiceNote(noteId: String): RepoResult<Unit>
    fun simulatePartnerVoiceNote(lockedForFuture: Boolean)
    suspend fun togglePhotoFavorite(photoId: String): RepoResult<Boolean>
    suspend fun toggleVoiceNoteFavorite(noteId: String): RepoResult<Boolean>
    fun setHapticStrength(strength: HapticStrength)
    fun setNudgeCooldownSeconds(seconds: Int)
    fun setLiveSyncEnabled(enabled: Boolean)
    suspend fun createCustomQuestion(questionText: String, category: String): RepoResult<Unit>
    suspend fun submitCustomQuestionAnswer(questionId: String, answerText: String): RepoResult<Unit>
    suspend fun deleteCustomQuestion(questionId: String): RepoResult<Unit>
    fun simulatePartnerCustomAnswer(questionId: String)
    suspend fun careForCompanion(): RepoResult<Unit>
    suspend fun updateCompanionConfig(type: CompanionType, name: String): RepoResult<Unit>
    suspend fun addBucketItem(title: String, category: BucketCategory): RepoResult<Unit>
    suspend fun toggleBucketItem(itemId: String): RepoResult<Unit>
    suspend fun deleteBucketItem(itemId: String): RepoResult<Unit>
    suspend fun createTimeCapsule(title: String, body: String, moodEmoji: String, unlockAtMillis: Long): RepoResult<Unit>
    suspend fun openTimeCapsule(capsuleId: String): RepoResult<String>
    suspend fun deleteTimeCapsule(capsuleId: String): RepoResult<Unit>
    suspend fun submitQuizAnswers(packId: String, answers: List<Int>): RepoResult<Unit>
    fun simulatePartnerCompanionCare()
    fun simulatePartnerQuizSubmission(packId: String)
    fun setupPin(pin: String)
    fun verifyPin(pin: String): Boolean
    fun disableLock()
    fun setBiometricEnabled(enabled: Boolean)
    fun setScreenshotBlocked(blocked: Boolean)
    fun setAutoLockSeconds(seconds: Int)
    fun lockApp()
    fun unlockApp()
}

class LocalIkappRepository(
    private val context: Context,
    val securityManager: SecurityManager,
    private val d1Client: CloudflareD1Client = CloudflareD1Client()
) : IkappRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutationCounter = AtomicLong(0L)
    private val _state = MutableStateFlow(loadInitialState())
    override val state: StateFlow<IkappUiState> = _state.asStateFlow()

    init {
        syncWidgetSnapshot(_state.value)
        WidgetSyncHelper.schedulePeriodicSync(context)
        PartnerLiveSyncService.startIfEligible(context)
    }

    private fun loadInitialState(): IkappUiState {
        val hasSeenOnboarding = prefs.getBoolean(KEY_ONBOARDING, false)
        val savedUrl = prefs.getString(KEY_API_BASE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: BackendConfig.DEFAULT_API_BASE_URL
        val user = loadUser()
        val couple = if (user != null) loadCouple() else null
        val pairingCode = loadPairingCode()
        val events = if (couple != null) loadEvents() else emptyList()
        val todayQuestion = if (couple != null) loadTodayQuestionState() else null
        val history = loadHistory()
        val sec = securityManager.loadSettings()
        return IkappUiState(
            hasSeenOnboarding = hasSeenOnboarding,
            apiBaseUrl = BackendConfig.normalizeBaseUrl(savedUrl),
            lastSyncedAtMillis = prefs.getLong(KEY_LAST_SYNCED_AT, 0L),
            currentUser = user,
            couple = couple,
            activePairingCode = pairingCode,
            countdownEvents = events,
            todayQuestion = todayQuestion,
            questionHistory = history,
            customQuestions = if (couple != null) loadCustomQuestions() else emptyList(),
            companion = if (couple != null) loadCompanion() else null,
            bucketItems = if (couple != null) loadBucketItems() else emptyList(),
            timeCapsules = if (couple != null) loadTimeCapsules() else emptyList(),
            quizResults = if (couple != null) loadQuizResults() else emptyList(),
            latestDoodle = if (couple != null) loadDoodle() else null,
            latestNudge = if (couple != null) loadLatestNudge() else null,
            todayNudgeCount = if (couple != null) prefs.getInt(KEY_TODAY_NUDGE_COUNT, 0) else 0,
            lastSentNudgeAtMillis = prefs.getLong(KEY_LAST_SENT_NUDGE_AT, 0L),
            hapticStrength = HapticAndNotificationHelper.loadSavedHapticStrength(context),
            nudgeCooldownSeconds = prefs.getInt(KEY_NUDGE_COOLDOWN_SEC, 15).coerceIn(3, 30),
            liveSyncEnabled = PartnerLiveSyncService.isLiveSyncEnabled(context),
            dailyPhotos = if (couple != null) loadPhotos() else emptyList(),
            voiceNotes = if (couple != null) loadVoiceNotes() else emptyList(),
            securitySettings = sec,
            isLocked = couple != null && sec.isLockEnabled
        )
    }

    override fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING, true).apply()
        updateState { it.copy(hasSeenOnboarding = true) }
    }

    override suspend fun configureBackendUrl(rawUrl: String): RepoResult<Unit> {
        val normalized = BackendConfig.normalizeBaseUrl(rawUrl)
        if (!BackendConfig.isValidUrl(normalized)) {
            return RepoResult.Error("Geçerli bir Worker adresi gir (ör. https://ikapp-api.ad.workers.dev).")
        }
        updateState { it.copy(isSyncing = true, syncError = null) }
        return when (val health = d1Client.healthCheck(normalized)) {
            is RepoResult.Error -> {
                updateState { it.copy(isSyncing = false, syncError = health.message) }
                health
            }
            is RepoResult.Success -> {
                prefs.edit().putString(KEY_API_BASE_URL, normalized).apply()
                updateState { it.copy(apiBaseUrl = normalized, isSyncing = false, syncError = null) }
                RepoResult.Success(Unit)
            }
        }
    }

    override fun clearBackendUrl() {
        prefs.edit().remove(KEY_API_BASE_URL).apply()
        PartnerLiveSyncService.stop(context)
        WidgetSyncHelper.clearNotificationMarkers(context)
        updateState { it.copy(apiBaseUrl = "", syncError = null) }
    }

    override suspend fun syncNow(): RepoResult<Unit> {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isBlank() || token.isBlank()) {
            return RepoResult.Success(Unit)
        }
        val startMutation = mutationCounter.get()
        val todayKey = IkappFormatters.formatDateKey()
        updateState { it.copy(isSyncing = true, syncError = null) }

        return when (val res = d1Client.fetchState(baseUrl, token, todayKey)) {
            is RepoResult.Error -> {
                updateState { it.copy(isSyncing = false, syncError = res.message) }
                res
            }
            is RepoResult.Success -> {
                // Eşitleme sürerken kullanıcı bir değişiklik (yıldız/favori vb.) yaptıysa eski yanıtı ezme!
                if (mutationCounter.get() != startMutation) {
                    updateState { it.copy(isSyncing = false) }
                    return RepoResult.Success(Unit)
                }
                applyRemoteState(token, res.data)
                RepoResult.Success(Unit)
            }
        }
    }

    override suspend fun generatePairingCode(displayName: String): RepoResult<PairingCodeInfo> {
        if (_state.value.couple != null) {
            return RepoResult.Error("Zaten eşleşmiş durumdasınız.")
        }
        val cleanName = displayName.trim().ifEmpty { _state.value.currentUser?.displayName ?: "Ben" }
        val baseUrl = _state.value.apiBaseUrl

        if (baseUrl.isNotBlank()) {
            val existingCity = _state.value.currentUser?.city ?: CityPresets.findByName("İstanbul")
            val existingMood = _state.value.currentUser?.mood ?: MoodType.EXCITED
            val battery = readDeviceBatteryPercent()
            updateState { it.copy(isSyncing = true, syncError = null) }
            return when (val res = d1Client.createPairRoom(baseUrl, cleanName, existingCity, existingMood, battery)) {
                is RepoResult.Error -> {
                    updateState { it.copy(isSyncing = false, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    val user = UserProfile(
                        id = "a",
                        displayName = cleanName,
                        city = existingCity,
                        mood = existingMood,
                        batteryLevel = battery,
                        deviceToken = res.data.deviceToken
                    )
                    val info = PairingCodeInfo(
                        code = res.data.pairCode,
                        expiresAtMillis = res.data.expiresAt,
                        isUsed = false
                    )
                    saveUser(user)
                    savePairingCode(info)
                    updateState {
                        it.copy(
                            hasSeenOnboarding = true,
                            isSyncing = false,
                            syncError = null,
                            currentUser = user,
                            activePairingCode = info
                        )
                    }
                    RepoResult.Success(info)
                }
            }
        }

        // Yerel demo modu
        val user = ensureLocalUser(cleanName)
        val info = PairingCodeInfo(
            code = IkappFormatters.generateSixDigitCode(),
            expiresAtMillis = System.currentTimeMillis() + PAIRING_TTL_MILLIS,
            isUsed = false
        )
        savePairingCode(info)
        updateState {
            it.copy(
                hasSeenOnboarding = true,
                currentUser = user,
                activePairingCode = info
            )
        }
        return RepoResult.Success(info)
    }

    override suspend fun refreshPairingCode(): RepoResult<PairingCodeInfo> {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            updateState { it.copy(isSyncing = true, syncError = null) }
            return when (val res = d1Client.refreshPairCode(baseUrl, token)) {
                is RepoResult.Error -> {
                    updateState { it.copy(isSyncing = false, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    val info = PairingCodeInfo(res.data.first, res.data.second, false)
                    savePairingCode(info)
                    updateState { it.copy(isSyncing = false, activePairingCode = info) }
                    RepoResult.Success(info)
                }
            }
        }
        return generatePairingCode(_state.value.currentUser?.displayName.orEmpty())
    }

    override suspend fun joinWithCode(displayName: String, code: String): RepoResult<CoupleInfo> {
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            return RepoResult.Error("Önce en az 2 harfli adını yaz.")
        }
        val cleanCode = code.trim()
        if (!IkappFormatters.isValidPairingCode(cleanCode)) {
            return RepoResult.Error("Lütfen 6 haneli geçerli bir kod gir.")
        }
        val ownCode = _state.value.activePairingCode
        if (ownCode != null && ownCode.code == cleanCode) {
            return RepoResult.Error("Kendi oluşturduğun kodla eşleşemezsin.")
        }

        val baseUrl = _state.value.apiBaseUrl
        if (baseUrl.isNotBlank()) {
            val city = _state.value.currentUser?.city ?: CityPresets.findByName("İstanbul")
            val mood = _state.value.currentUser?.mood ?: MoodType.EXCITED
            val battery = readDeviceBatteryPercent()
            val todayKey = IkappFormatters.formatDateKey()
            updateState { it.copy(isSyncing = true, syncError = null) }
            return when (val res = d1Client.joinPairRoom(baseUrl, cleanName, cleanCode, city, mood, battery, todayKey)) {
                is RepoResult.Error -> {
                    updateState { it.copy(isSyncing = false, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    val (token, dto) = res.data
                    applyRemoteState(token, dto)
                    val couple = _state.value.couple
                    if (couple != null) RepoResult.Success(couple)
                    else RepoResult.Error("Eşleşme bilgisi alınamadı.")
                }
            }
        }

        // Yerel demo modu
        val user = ensureLocalUser(cleanName)
        val couple = createLocalPairedCouple(
            user = user,
            roomCode = cleanCode,
            partnerName = "Deniz",
            partnerCity = CityPresets.findByName("Berlin")
        )
        return RepoResult.Success(couple)
    }

    override fun simulatePartnerPair(displayName: String, partnerName: String): CoupleInfo {
        val cleanName = displayName.trim().ifEmpty { _state.value.currentUser?.displayName ?: "Elif" }
        val user = ensureLocalUser(cleanName)
        val code = _state.value.activePairingCode?.code ?: IkappFormatters.generateSixDigitCode()
        return createLocalPairedCouple(
            user = user,
            roomCode = code,
            partnerName = partnerName,
            partnerCity = CityPresets.findByName("Berlin")
        )
    }

    override suspend fun unpair() {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            d1Client.unpair(baseUrl, token)
        }
        prefs.edit()
            .remove(KEY_COUPLE)
            .remove(KEY_PAIRING_CODE)
            .remove(KEY_EVENTS)
            .remove(KEY_HISTORY)
            .remove(KEY_TODAY_MY_ANSWER)
            .remove(KEY_TODAY_PARTNER_ANSWER)
            .remove(KEY_TODAY_DATE_KEY)
            .remove(KEY_DOODLE)
            .remove(KEY_LAST_DOODLE_CREATED_AT)
            .remove(KEY_LATEST_NUDGE)
            .remove(KEY_LAST_NOTIFIED_NUDGE_ID)
            .remove(KEY_TODAY_NUDGE_COUNT)
            .remove(KEY_PHOTOS)
            .remove(KEY_LAST_PHOTOS_LATEST_AT)
            .remove(KEY_VOICE_NOTES)
            .remove(KEY_CUSTOM_QUESTIONS)
            .remove(KEY_COMPANION)
            .remove(KEY_BUCKET_ITEMS)
            .remove(KEY_TIME_CAPSULES)
            .remove(KEY_CAPSULE_BODIES)
            .remove(KEY_QUIZ_RESULTS)
            .apply()
        clearDoodleWidgetFile()
        PartnerLiveSyncService.stop(context)
        WidgetSyncHelper.clearNotificationMarkers(context)
        updateState {
            it.copy(
                couple = null,
                activePairingCode = null,
                countdownEvents = emptyList(),
                todayQuestion = null,
                questionHistory = emptyList(),
                customQuestions = emptyList(),
                companion = null,
                bucketItems = emptyList(),
                timeCapsules = emptyList(),
                quizResults = emptyList(),
                latestDoodle = null,
                latestNudge = null,
                todayNudgeCount = 0,
                dailyPhotos = emptyList(),
                voiceNotes = emptyList(),
                incomingNudgeEvent = null,
                isLocked = false
            )
        }
    }

    override fun resetSession() {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            bgScope.launch { d1Client.unpair(baseUrl, token) }
        }
        prefs.edit()
            .remove(KEY_USER)
            .remove(KEY_COUPLE)
            .remove(KEY_PAIRING_CODE)
            .remove(KEY_EVENTS)
            .remove(KEY_HISTORY)
            .remove(KEY_TODAY_MY_ANSWER)
            .remove(KEY_TODAY_PARTNER_ANSWER)
            .remove(KEY_TODAY_DATE_KEY)
            .remove(KEY_DOODLE)
            .remove(KEY_LAST_DOODLE_CREATED_AT)
            .remove(KEY_LATEST_NUDGE)
            .remove(KEY_LAST_NOTIFIED_NUDGE_ID)
            .remove(KEY_TODAY_NUDGE_COUNT)
            .remove(KEY_PHOTOS)
            .remove(KEY_LAST_PHOTOS_LATEST_AT)
            .remove(KEY_VOICE_NOTES)
            .remove(KEY_CUSTOM_QUESTIONS)
            .remove(KEY_COMPANION)
            .remove(KEY_BUCKET_ITEMS)
            .remove(KEY_TIME_CAPSULES)
            .remove(KEY_CAPSULE_BODIES)
            .remove(KEY_QUIZ_RESULTS)
            .apply()
        clearDoodleWidgetFile()
        PartnerLiveSyncService.stop(context)
        WidgetSyncHelper.clearNotificationMarkers(context)
        updateState {
            it.copy(
                currentUser = null,
                couple = null,
                activePairingCode = null,
                countdownEvents = emptyList(),
                todayQuestion = null,
                questionHistory = emptyList(),
                customQuestions = emptyList(),
                companion = null,
                bucketItems = emptyList(),
                timeCapsules = emptyList(),
                quizResults = emptyList(),
                latestDoodle = null,
                latestNudge = null,
                todayNudgeCount = 0,
                dailyPhotos = emptyList(),
                voiceNotes = emptyList(),
                incomingNudgeEvent = null,
                isLocked = false
            )
        }
    }

    override suspend fun updateProfile(displayName: String, city: CityPreset, mood: MoodType): RepoResult<Unit> {
        val current = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val battery = readDeviceBatteryPercent()
        val updated = current.copy(
            displayName = displayName.trim().ifEmpty { current.displayName },
            city = city,
            mood = mood,
            batteryLevel = battery
        )
        saveUser(updated)
        updateState { it.copy(currentUser = updated) }

        val baseUrl = _state.value.apiBaseUrl
        if (baseUrl.isNotBlank() && updated.deviceToken.isNotBlank()) {
            return when (val res = d1Client.updateProfile(baseUrl, updated.deviceToken, updated.displayName, city, mood, battery)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    updateState { it.copy(syncError = null) }
                    RepoResult.Success(Unit)
                }
            }
        }
        return RepoResult.Success(Unit)
    }

    override fun updatePartnerCityForPreview(city: CityPreset) {
        val couple = _state.value.couple ?: return
        val updated = couple.copy(partnerCity = city)
        saveCouple(updated)
        updateState { it.copy(couple = updated) }
    }

    override suspend fun addCountdownEvent(
        title: String,
        type: CountdownEventType,
        targetAtMillis: Long,
        isPrimary: Boolean,
        note: String
    ): RepoResult<Unit> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return RepoResult.Error("Başlık boş olamaz.")

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.addCountdown(baseUrl, token, cleanTitle, type, targetAtMillis, isPrimary, note.trim())) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    syncNow()
                }
            }
        }

        val currentList = _state.value.countdownEvents.map {
            if (isPrimary) it.copy(isPrimary = false) else it
        }
        val newEvent = CountdownEvent(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            type = type,
            targetAtMillis = targetAtMillis,
            isPrimary = isPrimary || currentList.none { it.isPrimary },
            note = note.trim()
        )
        val updated = (currentList + newEvent).sortedBy { it.targetAtMillis }
        saveEvents(updated)
        updateState { it.copy(countdownEvents = updated) }
        return RepoResult.Success(Unit)
    }

    override suspend fun setPrimaryCountdown(eventId: String): RepoResult<Unit> {
        mutationCounter.incrementAndGet()
        val previous = _state.value.countdownEvents
        val updated = previous.map {
            it.copy(isPrimary = it.id == eventId)
        }
        saveEvents(updated)
        updateState { it.copy(countdownEvents = updated, syncError = null) }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.setPrimaryCountdown(baseUrl, token, eventId)) {
                is RepoResult.Error -> {
                    saveEvents(previous)
                    updateState { it.copy(countdownEvents = previous, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> RepoResult.Success(Unit)
            }
        }
        return RepoResult.Success(Unit)
    }

    override suspend fun togglePhotoFavorite(photoId: String): RepoResult<Boolean> {
        mutationCounter.incrementAndGet()
        val previous = _state.value.dailyPhotos
        val target = previous.firstOrNull { it.id == photoId }
            ?: return RepoResult.Error("Fotoğraf bulunamadı.")
        val optimisticVal = !target.isFavorite
        val updated = previous.map {
            if (it.id == photoId) it.copy(isFavorite = optimisticVal) else it
        }
        savePhotos(updated)
        updateState { it.copy(dailyPhotos = updated, syncError = null) }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.toggleFavorite(baseUrl, token, "PHOTO", photoId)) {
                is RepoResult.Error -> {
                    // Eski yüklemelerden kalan farklı ID önbellekteyse sunucudan tazeleyip bir kez yeniden dene
                    val refreshed = d1Client.fetchPhotos(baseUrl, token)
                    if (refreshed is RepoResult.Success) {
                        val healedList = refreshed.data.map { p ->
                            DailyPhotoItem(
                                id = p.id,
                                dateKey = p.dateKey,
                                senderName = p.senderName,
                                isMine = p.isMine,
                                imageBase64 = p.imageBase64,
                                caption = p.caption,
                                createdAtMillis = p.createdAt,
                                isFavorite = p.isFavorite
                            )
                        }
                        val matched = healedList.firstOrNull {
                            it.dateKey == target.dateKey && it.isMine == target.isMine
                        }
                        if (matched != null && matched.id != photoId) {
                            return when (val retry = d1Client.toggleFavorite(baseUrl, token, "PHOTO", matched.id)) {
                                is RepoResult.Success -> {
                                    val finalList = healedList.map {
                                        if (it.id == matched.id) it.copy(isFavorite = retry.data) else it
                                    }
                                    savePhotos(finalList)
                                    updateState { it.copy(dailyPhotos = finalList, syncError = null) }
                                    retry
                                }
                                is RepoResult.Error -> {
                                    savePhotos(healedList)
                                    updateState { it.copy(dailyPhotos = healedList, syncError = retry.message) }
                                    retry
                                }
                            }
                        }
                    }
                    savePhotos(previous)
                    updateState { it.copy(dailyPhotos = previous, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    val synced = _state.value.dailyPhotos.map {
                        if (it.id == photoId) it.copy(isFavorite = res.data) else it
                    }
                    savePhotos(synced)
                    updateState { it.copy(dailyPhotos = synced) }
                    res
                }
            }
        }
        return RepoResult.Success(optimisticVal)
    }

    override suspend fun toggleVoiceNoteFavorite(noteId: String): RepoResult<Boolean> {
        mutationCounter.incrementAndGet()
        val previous = _state.value.voiceNotes
        val target = previous.firstOrNull { it.id == noteId }
            ?: return RepoResult.Error("Sesli not bulunamadı.")
        val optimisticVal = !target.isFavorite
        val updated = previous.map {
            if (it.id == noteId) it.copy(isFavorite = optimisticVal) else it
        }
        saveVoiceNotes(updated)
        updateState { it.copy(voiceNotes = updated, syncError = null) }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.toggleFavorite(baseUrl, token, "VOICE", noteId)) {
                is RepoResult.Error -> {
                    saveVoiceNotes(previous)
                    updateState { it.copy(voiceNotes = previous, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    val synced = _state.value.voiceNotes.map {
                        if (it.id == noteId) it.copy(isFavorite = res.data) else it
                    }
                    saveVoiceNotes(synced)
                    updateState { it.copy(voiceNotes = synced) }
                    res
                }
            }
        }
        return RepoResult.Success(optimisticVal)
    }

    override suspend fun deleteCountdownEvent(eventId: String): RepoResult<Unit> {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.deleteCountdown(baseUrl, token, eventId)) {
                is RepoResult.Error -> res
                is RepoResult.Success -> syncNow()
            }
        }
        val remaining = _state.value.countdownEvents.filterNot { it.id == eventId }
        val normalized = if (remaining.isNotEmpty() && remaining.none { it.isPrimary }) {
            remaining.mapIndexed { index, item -> if (index == 0) item.copy(isPrimary = true) else item }
        } else {
            remaining
        }
        saveEvents(normalized)
        updateState { it.copy(countdownEvents = normalized) }
        return RepoResult.Success(Unit)
    }

    override suspend fun submitDailyAnswer(answerText: String): RepoResult<Unit> {
        val clean = answerText.trim()
        if (clean.length < 2) {
            return RepoResult.Error("Cevabını biraz daha açabilir misin?")
        }
        val todayKey = IkappFormatters.formatDateKey()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()

        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.submitDailyAnswer(baseUrl, token, todayKey, clean)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    val seed = DailyQuestionsSeed.questionForDateKey(todayKey)
                    val qState = DailyAnswerLockPolicy.buildState(
                        questionId = seed.id,
                        dateKey = todayKey,
                        questionText = seed.text,
                        category = seed.category,
                        rawMyAnswer = res.data.myAnswer,
                        rawPartnerAnswer = res.data.partnerAnswer
                    ).let { built ->
                        if (res.data.partnerHasAnswered && !built.isUnlocked) {
                            built.copy(partnerHasAnswered = true, partnerAnswer = null)
                        } else built
                    }
                    prefs.edit()
                        .putString(KEY_TODAY_DATE_KEY, todayKey)
                        .putString(KEY_TODAY_MY_ANSWER, qState.myAnswer)
                        .apply()
                    if (qState.isUnlocked && qState.partnerAnswer != null) {
                        prefs.edit().putString(KEY_TODAY_PARTNER_ANSWER, qState.partnerAnswer).apply()
                    }
                    val history = maybeAppendHistory(qState)
                    updateState {
                        it.copy(
                            todayQuestion = qState,
                            questionHistory = history,
                            syncError = null
                        )
                    }
                    RepoResult.Success(Unit)
                }
            }
        }

        prefs.edit()
            .putString(KEY_TODAY_DATE_KEY, todayKey)
            .putString(KEY_TODAY_MY_ANSWER, clean)
            .apply()

        val updatedState = loadTodayQuestionState()
        val history = maybeAppendHistory(updatedState)
        updateState {
            it.copy(
                todayQuestion = updatedState,
                questionHistory = history
            )
        }
        return RepoResult.Success(Unit)
    }

    override fun simulatePartnerDailyAnswer() {
        val todayKey = IkappFormatters.formatDateKey()
        val samplePartnerReply =
            "O gün ne kadar sakin ama bir o kadar sıcak gülümsediğin beni anında şaşırtmıştı; sanki yıllardır tanışıyormuşuz gibi hissettim."
        prefs.edit()
            .putString(KEY_TODAY_DATE_KEY, todayKey)
            .putString(KEY_TODAY_PARTNER_ANSWER, samplePartnerReply)
            .apply()

        val updatedState = loadTodayQuestionState()
        val history = maybeAppendHistory(updatedState)
        updateState {
            it.copy(
                todayQuestion = updatedState,
                questionHistory = history
            )
        }
    }

    // ---- Faz 2 Implementasyonları ----

    override suspend fun sendDoodle(imageBase64: String, note: String): RepoResult<Unit> {
        val cleanNote = note.trim().take(100)
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val now = System.currentTimeMillis()

        val doodleId: String
        val createdAt: Long
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.sendDoodle(baseUrl, token, imageBase64, cleanNote)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    return res
                }
                is RepoResult.Success -> {
                    doodleId = res.data.first
                    createdAt = res.data.second
                }
            }
        } else {
            doodleId = UUID.randomUUID().toString()
            createdAt = now
        }

        val item = DoodleItem(
            id = doodleId,
            senderName = user.displayName,
            isMine = true,
            imageBase64 = imageBase64,
            note = cleanNote,
            createdAtMillis = createdAt
        )
        saveDoodle(item)
        prefs.edit().putLong(KEY_LAST_DOODLE_CREATED_AT, createdAt).apply()
        persistDoodleForWidget(item)
        updateState { it.copy(latestDoodle = item, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override fun simulatePartnerDoodle() {
        val partnerName = _state.value.couple?.partnerName ?: "Deniz"
        val now = System.currentTimeMillis()
        val item = DoodleItem(
            id = UUID.randomUUID().toString(),
            senderName = partnerName,
            isMine = false,
            imageBase64 = MediaHelper.createSampleHeartDoodleBase64(),
            note = "Bugün çok aklımdasın ♡",
            createdAtMillis = now
        )
        saveDoodle(item)
        prefs.edit().putLong(KEY_LAST_DOODLE_CREATED_AT, now).apply()
        persistDoodleForWidget(item)
        updateState { it.copy(latestDoodle = item) }
        HapticAndNotificationHelper.showPartnerNotification(
            context = context,
            id = 301,
            title = "$partnerName sana çizim gönderdi 🎨",
            body = item.note,
            openSection = HapticAndNotificationHelper.SECTION_DOODLE
        )
    }

    override suspend fun sendNudge(message: String, emoji: String): RepoResult<Unit> {
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val now = System.currentTimeMillis()
        val remaining = NudgeCooldownPolicy.remainingCooldownSeconds(
            lastSentMillis = _state.value.lastSentNudgeAtMillis,
            nowMillis = now,
            cooldownMs = _state.value.nudgeCooldownSeconds * 1000L
        )
        if (remaining > 0) {
            return RepoResult.Error("Biraz nefes al 💓 $remaining sn sonra tekrar gönderebilirsin.")
        }

        val cleanMsg = message.trim().ifEmpty { "Seni özledim" }.take(80)
        val cleanEmoji = emoji.trim().ifEmpty { "💓" }.take(8)
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken

        val nudge = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.sendNudge(baseUrl, token, cleanMsg, cleanEmoji)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    return res
                }
                is RepoResult.Success -> NudgeItem(
                    id = res.data.id,
                    senderName = res.data.senderName,
                    isMine = true,
                    message = res.data.message,
                    emoji = res.data.emoji,
                    createdAtMillis = res.data.createdAt
                )
            }
        } else {
            NudgeItem(
                id = UUID.randomUUID().toString(),
                senderName = user.displayName,
                isMine = true,
                message = cleanMsg,
                emoji = cleanEmoji,
                createdAtMillis = now
            )
        }

        val newCount = _state.value.todayNudgeCount + 1
        saveLatestNudge(nudge)
        prefs.edit()
            .putLong(KEY_LAST_SENT_NUDGE_AT, now)
            .putInt(KEY_TODAY_NUDGE_COUNT, newCount)
            .putString(KEY_LAST_NOTIFIED_NUDGE_ID, nudge.id)
            .apply()
        HapticAndNotificationHelper.triggerHeartbeatHaptic(context, _state.value.hapticStrength)
        updateState {
            it.copy(
                latestNudge = nudge,
                lastSentNudgeAtMillis = now,
                todayNudgeCount = newCount,
                syncError = null
            )
        }
        return RepoResult.Success(Unit)
    }

    override fun setHapticStrength(strength: HapticStrength) {
        prefs.edit().putString(HapticAndNotificationHelper.KEY_HAPTIC_STRENGTH, strength.name).apply()
        updateState { it.copy(hapticStrength = strength) }
        HapticAndNotificationHelper.triggerHeartbeatHaptic(context, strength)
    }

    override fun setNudgeCooldownSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(3, 30)
        prefs.edit().putInt(KEY_NUDGE_COOLDOWN_SEC, clamped).apply()
        updateState { it.copy(nudgeCooldownSeconds = clamped) }
    }

    override fun setLiveSyncEnabled(enabled: Boolean) {
        PartnerLiveSyncService.setLiveSyncEnabled(context, enabled)
        updateState { it.copy(liveSyncEnabled = enabled) }
        if (enabled) {
            PartnerLiveSyncService.startIfEligible(context)
        } else {
            PartnerLiveSyncService.stop(context)
        }
    }

    override suspend fun createCustomQuestion(questionText: String, category: String): RepoResult<Unit> {
        val cleanText = questionText.trim().take(240)
        if (cleanText.length < 5) {
            return RepoResult.Error("Soru en az 5 karakter olmalı.")
        }
        val cleanCategory = category.trim().ifEmpty { "Özel" }.take(24)
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        mutationCounter.incrementAndGet()

        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val created = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.createCustomQuestion(baseUrl, token, cleanText, cleanCategory)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toItem()
            }
        } else {
            CustomQuestionItem(
                id = UUID.randomUUID().toString(),
                creatorName = user.displayName,
                isCreatedByMe = true,
                questionText = cleanText,
                category = cleanCategory,
                createdAtMillis = System.currentTimeMillis(),
                myAnswer = null,
                partnerHasAnswered = false,
                partnerAnswer = null
            )
        }
        val updated = (listOf(created) + _state.value.customQuestions).take(25)
        saveCustomQuestions(updated)
        updateState { it.copy(customQuestions = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun submitCustomQuestionAnswer(questionId: String, answerText: String): RepoResult<Unit> {
        val cleanAns = answerText.trim().take(1000)
        if (cleanAns.length < 2) {
            return RepoResult.Error("Cevabını biraz daha açabilir misin?")
        }
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        mutationCounter.incrementAndGet()

        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val updatedItem = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.answerCustomQuestion(baseUrl, token, questionId, cleanAns)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toItem()
            }
        } else {
            val existing = _state.value.customQuestions.firstOrNull { it.id == questionId }
                ?: return RepoResult.Error("Soru bulunamadı.")
            existing.copy(myAnswer = cleanAns)
        }
        val updated = _state.value.customQuestions.map {
            if (it.id == questionId) updatedItem else it
        }
        saveCustomQuestions(updated)
        updateState { it.copy(customQuestions = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun deleteCustomQuestion(questionId: String): RepoResult<Unit> {
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            val res = d1Client.deleteCustomQuestion(baseUrl, token, questionId)
            if (res is RepoResult.Error) return res
        }
        val updated = _state.value.customQuestions.filterNot { it.id == questionId }
        saveCustomQuestions(updated)
        updateState { it.copy(customQuestions = updated) }
        return RepoResult.Success(Unit)
    }

    override fun simulatePartnerCustomAnswer(questionId: String) {
        val updated = _state.value.customQuestions.map { q ->
            if (q.id == questionId) {
                q.copy(
                    partnerHasAnswered = true,
                    partnerAnswer = "Harika bir soruymuş! Seninle bu anları konuşmak çok güzel ♡"
                )
            } else q
        }
        saveCustomQuestions(updated)
        updateState { it.copy(customQuestions = updated) }
    }

    // ---- Faz 3 Metotları ----

    override suspend fun careForCompanion(): RepoResult<Unit> {
        val todayKey = IkappFormatters.formatDateKey()
        val now = System.currentTimeMillis()
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        val updated = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.careCompanion(baseUrl, token, todayKey)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toState()
            }
        } else {
            val current = _state.value.companion ?: CoupleCompanionState(lastInteractionAtMillis = now)
            if (current.caredByMeToday) {
                return RepoResult.Error("Bugün bakımını zaten yaptın! Yarın tekrar gel ♡")
            }
            val bonus = if (current.caredByPartnerToday) 10 else 0
            val newPoints = current.carePoints + 15 + bonus
            val newStreak = if (current.caredByPartnerToday) current.streakDays else current.streakDays + 1
            val decayed = CompanionPolicy.computeDecayedHealth(current.health, current.lastInteractionAtMillis, now)
            current.copy(
                streakDays = newStreak,
                bestStreak = maxOf(current.bestStreak, newStreak),
                carePoints = newPoints,
                stage = CompanionPolicy.stageForPoints(newPoints),
                health = (decayed + 25).coerceAtMost(100),
                caredByMeToday = true,
                lastInteractionAtMillis = now
            )
        }
        saveCompanion(updated)
        updateState { it.copy(companion = updated, syncError = null) }
        HapticAndNotificationHelper.triggerHeartbeatHaptic(context, _state.value.hapticStrength)
        return RepoResult.Success(Unit)
    }

    override suspend fun updateCompanionConfig(type: CompanionType, name: String): RepoResult<Unit> {
        val cleanName = name.trim().take(24)
        if (cleanName.length < 2) {
            return RepoResult.Error("İsim en az 2 karakter olmalı.")
        }
        val todayKey = IkappFormatters.formatDateKey()
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        val updated = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.updateCompanionConfig(baseUrl, token, type, cleanName, todayKey)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toState()
            }
        } else {
            (_state.value.companion ?: CoupleCompanionState()).copy(
                companionType = type,
                name = cleanName
            )
        }
        saveCompanion(updated)
        updateState { it.copy(companion = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun addBucketItem(title: String, category: BucketCategory): RepoResult<Unit> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.length < 2) {
            return RepoResult.Error("Madde en az 2 karakter olmalı.")
        }
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val created = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.createBucketItem(baseUrl, token, cleanTitle, category)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toItem()
            }
        } else {
            BucketListItem(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                category = category,
                isCompleted = false,
                createdByName = user.displayName,
                completedByName = null,
                createdAtMillis = System.currentTimeMillis(),
                completedAtMillis = null
            )
        }
        val updated = (listOf(created) + _state.value.bucketItems)
            .sortedWith(compareBy<BucketListItem> { it.isCompleted }.thenByDescending { it.createdAtMillis })
            .take(80)
        saveBucketItems(updated)
        updateState { it.copy(bucketItems = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun toggleBucketItem(itemId: String): RepoResult<Unit> {
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val updatedItem = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.toggleBucketItem(baseUrl, token, itemId)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toItem()
            }
        } else {
            val existing = _state.value.bucketItems.firstOrNull { it.id == itemId }
                ?: return RepoResult.Error("Kayıt bulunamadı.")
            val nextDone = !existing.isCompleted
            existing.copy(
                isCompleted = nextDone,
                completedByName = if (nextDone) user.displayName else null,
                completedAtMillis = if (nextDone) System.currentTimeMillis() else null
            )
        }
        val updated = _state.value.bucketItems
            .map { if (it.id == itemId) updatedItem else it }
            .sortedWith(compareBy<BucketListItem> { it.isCompleted }.thenByDescending { it.createdAtMillis })
        saveBucketItems(updated)
        updateState { it.copy(bucketItems = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun deleteBucketItem(itemId: String): RepoResult<Unit> {
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            val res = d1Client.deleteBucketItem(baseUrl, token, itemId)
            if (res is RepoResult.Error) return res
        }
        val updated = _state.value.bucketItems.filterNot { it.id == itemId }
        saveBucketItems(updated)
        updateState { it.copy(bucketItems = updated) }
        return RepoResult.Success(Unit)
    }

    override suspend fun createTimeCapsule(
        title: String,
        body: String,
        moodEmoji: String,
        unlockAtMillis: Long
    ): RepoResult<Unit> {
        val cleanTitle = title.trim().take(80)
        val cleanBody = body.trim().take(2000)
        val cleanEmoji = moodEmoji.trim().ifEmpty { "💌" }.take(8)
        val now = System.currentTimeMillis()
        if (cleanTitle.length < 2) return RepoResult.Error("Başlık en az 2 karakter olmalı.")
        if (cleanBody.length < 5) return RepoResult.Error("Mektup en az 5 karakter olmalı.")
        if (unlockAtMillis <= now + 60_000L) return RepoResult.Error("Açılış tarihi gelecekte olmalı.")

        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val created = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.createTimeCapsule(baseUrl, token, cleanTitle, cleanBody, cleanEmoji, unlockAtMillis)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toItem(unlocked = TimeCapsulePolicy.isUnlocked(res.data.unlockAt, now), body = null)
            }
        } else {
            val id = UUID.randomUUID().toString()
            saveCapsuleBody(id, cleanBody)
            TimeCapsuleItem(
                id = id,
                senderName = user.displayName,
                isMine = true,
                title = cleanTitle,
                moodEmoji = cleanEmoji,
                unlockAtMillis = unlockAtMillis,
                createdAtMillis = now,
                isUnlocked = false,
                openedBody = null
            )
        }
        val updated = (listOf(created) + _state.value.timeCapsules).sortedBy { it.unlockAtMillis }.take(30)
        saveTimeCapsules(updated)
        updateState { it.copy(timeCapsules = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun openTimeCapsule(capsuleId: String): RepoResult<String> {
        val existing = _state.value.timeCapsules.firstOrNull { it.id == capsuleId }
            ?: return RepoResult.Error("Kapsül bulunamadı.")
        val now = System.currentTimeMillis()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        val bodyText = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.openTimeCapsule(baseUrl, token, capsuleId)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.body
            }
        } else {
            if (!TimeCapsulePolicy.isUnlocked(existing.unlockAtMillis, now)) {
                return RepoResult.Error("Bu mektup kapsülü henüz açılma tarihine ulaşmadı.")
            }
            loadCapsuleBodies()[capsuleId] ?: return RepoResult.Error("Mektup içeriği bulunamadı.")
        }
        saveCapsuleBody(capsuleId, bodyText)
        val updated = _state.value.timeCapsules.map {
            if (it.id == capsuleId) it.copy(isUnlocked = true, openedBody = bodyText) else it
        }
        saveTimeCapsules(updated)
        updateState { it.copy(timeCapsules = updated) }
        return RepoResult.Success(bodyText)
    }

    override suspend fun deleteTimeCapsule(capsuleId: String): RepoResult<Unit> {
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            val res = d1Client.deleteTimeCapsule(baseUrl, token, capsuleId)
            if (res is RepoResult.Error) return res
        }
        val updated = _state.value.timeCapsules.filterNot { it.id == capsuleId }
        saveTimeCapsules(updated)
        updateState { it.copy(timeCapsules = updated) }
        return RepoResult.Success(Unit)
    }

    override suspend fun submitQuizAnswers(packId: String, answers: List<Int>): RepoResult<Unit> {
        if (answers.size != 5) {
            return RepoResult.Error("Lütfen tüm 5 soruyu yanıtla.")
        }
        val cleanAnswers = answers.map { it.coerceIn(0, 3) }
        mutationCounter.incrementAndGet()
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        val resultItem = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.submitQuizAnswers(baseUrl, token, packId, cleanAnswers)) {
                is RepoResult.Error -> return res
                is RepoResult.Success -> res.data.toItem()
            }
        } else {
            val prev = _state.value.quizResults.firstOrNull { it.packId == packId }
            QuizPackResult(
                packId = packId,
                myAnswers = cleanAnswers,
                partnerHasSubmitted = prev?.partnerHasSubmitted == true,
                partnerAnswers = if (prev?.partnerHasSubmitted == true) prev.partnerAnswers else null
            )
        }
        val updated = _state.value.quizResults.filterNot { it.packId == packId } + resultItem
        saveQuizResults(updated)
        updateState { it.copy(quizResults = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override fun simulatePartnerCompanionCare() {
        val now = System.currentTimeMillis()
        val current = _state.value.companion ?: CoupleCompanionState(lastInteractionAtMillis = now)
        if (current.caredByPartnerToday) return
        val bonus = if (current.caredByMeToday) 10 else 0
        val newPoints = current.carePoints + 15 + bonus
        val updated = current.copy(
            carePoints = newPoints,
            stage = CompanionPolicy.stageForPoints(newPoints),
            health = (current.health + 15).coerceAtMost(100),
            caredByPartnerToday = true,
            lastInteractionAtMillis = now
        )
        saveCompanion(updated)
        updateState { it.copy(companion = updated) }
    }

    override fun simulatePartnerQuizSubmission(packId: String) {
        val prev = _state.value.quizResults.firstOrNull { it.packId == packId }
        val demoAnswers = listOf(0, 2, 0, 1, 3)
        val item = QuizPackResult(
            packId = packId,
            myAnswers = prev?.myAnswers,
            partnerHasSubmitted = true,
            partnerAnswers = demoAnswers
        )
        val updated = _state.value.quizResults.filterNot { it.packId == packId } + item
        saveQuizResults(updated)
        updateState { it.copy(quizResults = updated) }
    }

    override fun simulatePartnerNudge() {
        val partnerName = _state.value.couple?.partnerName ?: "Deniz"
        val nudge = NudgeItem(
            id = UUID.randomUUID().toString(),
            senderName = partnerName,
            isMine = false,
            message = "Şu an seni düşünüyorum",
            emoji = "💓",
            createdAtMillis = System.currentTimeMillis()
        )
        val newCount = _state.value.todayNudgeCount + 1
        saveLatestNudge(nudge)
        prefs.edit()
            .putInt(KEY_TODAY_NUDGE_COUNT, newCount)
            .putString(KEY_LAST_NOTIFIED_NUDGE_ID, nudge.id)
            .apply()
        HapticAndNotificationHelper.triggerHeartbeatHaptic(context)
        HapticAndNotificationHelper.showPartnerNotification(
            context = context,
            id = 302,
            title = "$partnerName ${nudge.emoji}",
            body = nudge.message,
            openSection = HapticAndNotificationHelper.SECTION_HOME
        )
        updateState {
            it.copy(
                latestNudge = nudge,
                todayNudgeCount = newCount,
                incomingNudgeEvent = nudge
            )
        }
    }

    override fun dismissIncomingNudge() {
        updateState { it.copy(incomingNudgeEvent = null) }
    }

    override suspend fun uploadDailyPhoto(imageBase64: String, caption: String): RepoResult<Unit> {
        mutationCounter.incrementAndGet()
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val todayKey = IkappFormatters.formatDateKey()
        val cleanCaption = caption.trim().take(120)
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val now = System.currentTimeMillis()
        val previousToday = _state.value.dailyPhotos.firstOrNull { it.dateKey == todayKey && it.isMine }

        val photoId: String
        val createdAt: Long
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.uploadDailyPhoto(baseUrl, token, todayKey, imageBase64, cleanCaption)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    return res
                }
                is RepoResult.Success -> {
                    photoId = res.data.first
                    createdAt = res.data.second
                }
            }
        } else {
            photoId = previousToday?.id ?: UUID.randomUUID().toString()
            createdAt = now
        }

        val newPhoto = DailyPhotoItem(
            id = photoId,
            dateKey = todayKey,
            senderName = user.displayName,
            isMine = true,
            imageBase64 = imageBase64,
            caption = cleanCaption,
            createdAtMillis = createdAt,
            isFavorite = previousToday?.isFavorite ?: false
        )
        val updated = (listOf(newPhoto) + _state.value.dailyPhotos.filterNot {
            it.dateKey == todayKey && it.isMine
        }).sortedByDescending { it.createdAtMillis }.take(14)
        savePhotos(updated)
        prefs.edit().putLong(KEY_LAST_PHOTOS_LATEST_AT, createdAt).apply()
        updateState { it.copy(dailyPhotos = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override fun simulatePartnerPhoto() {
        val partnerName = _state.value.couple?.partnerName ?: "Deniz"
        val todayKey = IkappFormatters.formatDateKey()
        val now = System.currentTimeMillis()
        val item = DailyPhotoItem(
            id = UUID.randomUUID().toString(),
            dateKey = todayKey,
            senderName = partnerName,
            isMine = false,
            imageBase64 = MediaHelper.createSamplePhotoBase64(),
            caption = "Kahve molasında seni düşündüm ☕",
            createdAtMillis = now
        )
        val updated = (listOf(item) + _state.value.dailyPhotos.filterNot {
            it.dateKey == todayKey && !it.isMine
        }).sortedByDescending { it.createdAtMillis }.take(14)
        savePhotos(updated)
        prefs.edit().putLong(KEY_LAST_PHOTOS_LATEST_AT, now).apply()
        updateState { it.copy(dailyPhotos = updated) }
        HapticAndNotificationHelper.showPartnerNotification(
            context = context,
            id = 303,
            title = "$partnerName anlık fotoğraf paylaştı 📸",
            body = item.caption,
            openSection = HapticAndNotificationHelper.SECTION_PHOTO
        )
    }

    override suspend fun uploadVoiceNote(
        title: String,
        audioBase64: String,
        durationSec: Int,
        unlockAtMillis: Long
    ): RepoResult<Unit> {
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val cleanTitle = title.trim().ifEmpty { "Sesli Not" }.take(60)
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val now = System.currentTimeMillis()

        val noteId: String
        val finalUnlockAt: Long
        val createdAt: Long
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.uploadVoiceNote(baseUrl, token, cleanTitle, audioBase64, durationSec, unlockAtMillis)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    return res
                }
                is RepoResult.Success -> {
                    noteId = res.data.first
                    finalUnlockAt = res.data.second
                    createdAt = res.data.third
                }
            }
        } else {
            noteId = UUID.randomUUID().toString()
            finalUnlockAt = unlockAtMillis
            createdAt = now
        }

        cacheVoiceAudio(noteId, audioBase64)
        val item = VoiceNoteItem(
            id = noteId,
            senderName = user.displayName,
            isMine = true,
            title = cleanTitle,
            durationSec = durationSec.coerceIn(1, 35),
            unlockAtMillis = finalUnlockAt,
            createdAtMillis = createdAt,
            isUnlocked = true,
            localAudioBase64 = audioBase64
        )
        val updated = (listOf(item) + _state.value.voiceNotes.filterNot { it.id == noteId }).take(20)
        saveVoiceNotes(updated)
        updateState { it.copy(voiceNotes = updated, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun loadVoiceNoteAudio(noteId: String): RepoResult<String> {
        val cached = readCachedVoiceAudio(noteId)
        if (!cached.isNullOrBlank()) return RepoResult.Success(cached)

        val note = _state.value.voiceNotes.firstOrNull { it.id == noteId }
            ?: return RepoResult.Error("Sesli not bulunamadı.")
        if (!VoiceNoteLockPolicy.isUnlocked(note.isMine, note.unlockAtMillis, System.currentTimeMillis())) {
            return RepoResult.Error("Bu sesli not henüz açılış saatine ulaşmadı.")
        }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isBlank() || token.isBlank()) {
            return RepoResult.Error("Bu demo sesli notta oynatılabilir ses verisi yok.")
        }

        return when (val res = d1Client.fetchVoiceNoteAudio(baseUrl, token, noteId)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> {
                cacheVoiceAudio(noteId, res.data)
                val updated = _state.value.voiceNotes.map {
                    if (it.id == noteId) it.copy(localAudioBase64 = res.data, isUnlocked = true) else it
                }
                updateState { it.copy(voiceNotes = updated) }
                RepoResult.Success(res.data)
            }
        }
    }

    override suspend fun deleteVoiceNote(noteId: String): RepoResult<Unit> {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            val res = d1Client.deleteVoiceNote(baseUrl, token, noteId)
            if (res is RepoResult.Error) return res
        }
        deleteCachedVoiceAudio(noteId)
        val updated = _state.value.voiceNotes.filterNot { it.id == noteId }
        saveVoiceNotes(updated)
        updateState { it.copy(voiceNotes = updated) }
        return RepoResult.Success(Unit)
    }

    override fun simulatePartnerVoiceNote(lockedForFuture: Boolean) {
        val partnerName = _state.value.couple?.partnerName ?: "Deniz"
        val now = System.currentTimeMillis()
        val unlockAt = if (lockedForFuture) {
            VoiceNoteLockPolicy.nextOccurrenceMillis(8, 0, now)
        } else {
            now - 60_000L
        }
        val item = VoiceNoteItem(
            id = UUID.randomUUID().toString(),
            senderName = partnerName,
            isMine = false,
            title = if (lockedForFuture) "Sabah Uyanınca Dinle ☀️" else "İyi Geceler Notu 🌙",
            durationSec = 14,
            unlockAtMillis = unlockAt,
            createdAtMillis = now,
            isUnlocked = !lockedForFuture
        )
        val updated = (listOf(item) + _state.value.voiceNotes).take(20)
        saveVoiceNotes(updated)
        updateState { it.copy(voiceNotes = updated) }
    }

    override fun setupPin(pin: String) {
        val sec = securityManager.savePin(pin)
        updateState { it.copy(securitySettings = sec) }
    }

    override fun verifyPin(pin: String): Boolean = securityManager.verifyPin(pin)

    override fun disableLock() {
        val sec = securityManager.disableLock()
        updateState { it.copy(securitySettings = sec, isLocked = false) }
    }

    override fun setBiometricEnabled(enabled: Boolean) {
        val sec = securityManager.setBiometricEnabled(enabled)
        updateState { it.copy(securitySettings = sec) }
    }

    override fun setScreenshotBlocked(blocked: Boolean) {
        val sec = securityManager.setScreenshotBlocked(blocked)
        updateState { it.copy(securitySettings = sec) }
    }

    override fun setAutoLockSeconds(seconds: Int) {
        val sec = securityManager.setAutoLockSeconds(seconds)
        updateState { it.copy(securitySettings = sec) }
    }

    override fun lockApp() {
        if (_state.value.securitySettings.isLockEnabled && _state.value.couple != null) {
            updateState { it.copy(isLocked = true) }
        }
    }

    override fun unlockApp() {
        updateState { it.copy(isLocked = false) }
    }

    // ---- Internal helpers ----

    private suspend fun applyRemoteState(token: String, dto: D1CoupleStateDto) {
        val now = System.currentTimeMillis()
        val baseUrl = _state.value.apiBaseUrl
        val user = UserProfile(
            id = "me",
            displayName = dto.me.displayName,
            city = dto.me.city,
            mood = dto.me.mood,
            batteryLevel = dto.me.battery,
            deviceToken = token
        )
        saveUser(user)

        val partner = dto.partner
        val couple = if (partner != null && dto.isPaired) {
            CoupleInfo(
                coupleId = dto.coupleId,
                roomCode = dto.pairCode,
                partnerId = "partner",
                partnerName = partner.displayName,
                partnerCity = partner.city,
                partnerMood = partner.mood,
                partnerBattery = partner.battery,
                pairedAtMillis = dto.pairedAt ?: now,
                anniversaryMillis = dto.anniversaryAt
            ).also { saveCouple(it) }
        } else {
            null
        }

        val pairingCode = if (couple == null) {
            PairingCodeInfo(dto.pairCode, dto.expiresAt, false).also { savePairingCode(it) }
        } else {
            prefs.edit().remove(KEY_PAIRING_CODE).apply()
            null
        }

        val seed = DailyQuestionsSeed.questionForDateKey(dto.todayQuestion.dateKey)
        val todayState = DailyAnswerLockPolicy.buildState(
            questionId = seed.id,
            dateKey = dto.todayQuestion.dateKey,
            questionText = seed.text,
            category = seed.category,
            rawMyAnswer = dto.todayQuestion.myAnswer,
            rawPartnerAnswer = dto.todayQuestion.partnerAnswer
        ).let { built ->
            if (dto.todayQuestion.partnerHasAnswered && !built.isUnlocked) {
                built.copy(partnerHasAnswered = true, partnerAnswer = null)
            } else built
        }

        val history = dto.questionHistory.map { h ->
            val hSeed = DailyQuestionsSeed.questionForDateKey(h.dateKey)
            DailyQuestionHistoryItem(
                questionId = hSeed.id,
                dateKey = h.dateKey,
                questionText = hSeed.text,
                category = hSeed.category,
                myAnswer = h.myAnswer,
                partnerAnswer = h.partnerAnswer
            )
        }

        // ---- Faz 2 Delta Senkron ----
        var latestDoodle = _state.value.latestDoodle
        val lastDoodleTs = prefs.getLong(KEY_LAST_DOODLE_CREATED_AT, 0L)
        val metaDoodle = dto.latestDoodleMeta
        if (couple != null && metaDoodle != null && metaDoodle.createdAt > lastDoodleTs && baseUrl.isNotBlank()) {
            when (val doodleRes = d1Client.fetchLatestDoodle(baseUrl, token)) {
                is RepoResult.Success -> {
                    val d = doodleRes.data
                    if (d != null) {
                        val item = DoodleItem(
                            id = d.id,
                            senderName = d.senderName,
                            isMine = d.isMine,
                            imageBase64 = d.imageBase64,
                            note = d.note,
                            createdAtMillis = d.createdAt
                        )
                        latestDoodle = item
                        saveDoodle(item)
                        prefs.edit().putLong(KEY_LAST_DOODLE_CREATED_AT, d.createdAt).apply()
                        persistDoodleForWidget(item)
                    }
                }
                is RepoResult.Error -> Unit
            }
        }

        val incomingNudgeDto = dto.latestNudge
        var incomingAlert: NudgeItem? = _state.value.incomingNudgeEvent
        val latestNudge = incomingNudgeDto?.let {
            NudgeItem(
                id = it.id,
                senderName = it.senderName,
                isMine = it.isMine,
                message = it.message,
                emoji = it.emoji,
                createdAtMillis = it.createdAt
            )
        }
        val lastNotifiedNudgeId = prefs.getString(KEY_LAST_NOTIFIED_NUDGE_ID, null)
        if (latestNudge != null) {
            saveLatestNudge(latestNudge)
            if (!latestNudge.isMine && latestNudge.id != lastNotifiedNudgeId) {
                prefs.edit().putString(KEY_LAST_NOTIFIED_NUDGE_ID, latestNudge.id).apply()
                if (lastNotifiedNudgeId != null) {
                    incomingAlert = latestNudge
                }
            } else if (lastNotifiedNudgeId == null) {
                prefs.edit().putString(KEY_LAST_NOTIFIED_NUDGE_ID, latestNudge.id).apply()
            }
        }

        var photos = _state.value.dailyPhotos
        val lastPhotosTs = prefs.getLong(KEY_LAST_PHOTOS_LATEST_AT, 0L)
        if (couple != null && dto.photosLatestAt > lastPhotosTs && baseUrl.isNotBlank()) {
            when (val photosRes = d1Client.fetchPhotos(baseUrl, token)) {
                is RepoResult.Success -> {
                    photos = photosRes.data.map { p ->
                        DailyPhotoItem(
                            id = p.id,
                            dateKey = p.dateKey,
                            senderName = p.senderName,
                            isMine = p.isMine,
                            imageBase64 = p.imageBase64,
                            caption = p.caption,
                            createdAtMillis = p.createdAt,
                            isFavorite = p.isFavorite || dto.favoritePhotoIds.contains(p.id)
                        )
                    }
                    savePhotos(photos)
                    prefs.edit().putLong(KEY_LAST_PHOTOS_LATEST_AT, dto.photosLatestAt).apply()
                }
                is RepoResult.Error -> Unit
            }
        } else if (couple != null && photos.isNotEmpty()) {
            // Fotoğraf blob'u değişmese bile eşin favori değişikliğini anında uygula
            val syncedPhotos = photos.map { p ->
                p.copy(isFavorite = dto.favoritePhotoIds.contains(p.id))
            }
            if (syncedPhotos != photos) {
                photos = syncedPhotos
                savePhotos(photos)
            }
        }

        val voiceNotes = dto.voiceNotes.map { v ->
            VoiceNoteItem(
                id = v.id,
                senderName = v.senderName,
                isMine = v.isMine,
                title = v.title,
                durationSec = v.durationSec,
                unlockAtMillis = v.unlockAt,
                createdAtMillis = v.createdAt,
                isUnlocked = VoiceNoteLockPolicy.isUnlocked(v.isMine, v.unlockAt, now) || v.isUnlocked,
                localAudioBase64 = readCachedVoiceAudio(v.id),
                isFavorite = v.isFavorite
            )
        }
        saveVoiceNotes(voiceNotes)
        val customQuestions = dto.customQuestions.map { it.toItem() }
        saveCustomQuestions(customQuestions)

        val companion = dto.companion?.toState() ?: _state.value.companion
        if (companion != null) saveCompanion(companion)

        val bucketItems = dto.bucketItems.map { it.toItem() }
        saveBucketItems(bucketItems)

        val cachedBodies = loadCapsuleBodies()
        val timeCapsules = dto.timeCapsules.map { c ->
            val unlocked = TimeCapsulePolicy.isUnlocked(c.unlockAt, now) || c.isUnlocked
            c.toItem(unlocked = unlocked, body = if (unlocked) cachedBodies[c.id] else null)
        }
        saveTimeCapsules(timeCapsules)

        val quizResults = dto.quizResults.map { it.toItem() }
        saveQuizResults(quizResults)

        if (couple != null && baseUrl.isNotBlank()) {
            val newestPhoto = photos.maxByOrNull { it.createdAtMillis }?.let { p ->
                D1PulsePhotoDto(
                    id = p.id,
                    isMine = p.isMine,
                    senderName = p.senderName,
                    caption = p.caption,
                    createdAt = p.createdAtMillis
                )
            }
            val newestVoice = voiceNotes.maxByOrNull { it.createdAtMillis }?.let { v ->
                D1PulseVoiceDto(
                    id = v.id,
                    isMine = v.isMine,
                    senderName = v.senderName,
                    title = v.title,
                    unlockAt = v.unlockAtMillis,
                    createdAt = v.createdAtMillis
                )
            }
            val newestCustomQ = customQuestions.maxByOrNull { it.createdAtMillis }?.let { q ->
                D1PulseCustomQuestionDto(
                    id = q.id,
                    isMine = q.isCreatedByMe,
                    creatorName = q.creatorName,
                    questionText = q.questionText,
                    createdAt = q.createdAtMillis
                )
            }
            WidgetSyncHelper.processPulseNotifications(
                context = context,
                pulse = D1PulseDto(
                    serverTime = now,
                    latestNudge = incomingNudgeDto,
                    latestDoodle = metaDoodle,
                    latestPhoto = newestPhoto,
                    latestVoice = newestVoice,
                    latestCustomQuestion = newestCustomQ
                )
            )
        }

        WidgetSyncHelper.schedulePeriodicSync(context)
        if (couple != null && baseUrl.isNotBlank()) {
            PartnerLiveSyncService.startIfEligible(context)
        }

        saveEvents(dto.countdowns)
        saveHistory(history)
        prefs.edit()
            .putLong(KEY_LAST_SYNCED_AT, now)
            .putInt(KEY_TODAY_NUDGE_COUNT, dto.todayNudgeCount)
            .putString(KEY_TODAY_DATE_KEY, todayState.dateKey)
            .apply()

        updateState {
            it.copy(
                hasSeenOnboarding = true,
                isSyncing = false,
                syncError = null,
                lastSyncedAtMillis = now,
                currentUser = user,
                couple = couple,
                activePairingCode = pairingCode,
                countdownEvents = dto.countdowns,
                todayQuestion = if (couple != null) todayState else null,
                questionHistory = history,
                customQuestions = if (couple != null) customQuestions else emptyList(),
                companion = if (couple != null) companion else null,
                bucketItems = if (couple != null) bucketItems else emptyList(),
                timeCapsules = if (couple != null) timeCapsules else emptyList(),
                quizResults = if (couple != null) quizResults else emptyList(),
                latestDoodle = if (couple != null) latestDoodle else null,
                latestNudge = if (couple != null) latestNudge else null,
                todayNudgeCount = dto.todayNudgeCount,
                dailyPhotos = if (couple != null) photos else emptyList(),
                voiceNotes = if (couple != null) voiceNotes else emptyList(),
                incomingNudgeEvent = incomingAlert
            )
        }
    }

    private fun readDeviceBatteryPercent(): Int {
        return runCatching {
            val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 85
        }.getOrDefault(85)
    }

    private fun ensureLocalUser(displayName: String): UserProfile {
        val existing = _state.value.currentUser ?: loadUser()
        val user = if (existing != null) {
            existing.copy(displayName = displayName)
        } else {
            UserProfile(
                id = UUID.randomUUID().toString(),
                displayName = displayName,
                city = CityPresets.findByName("İstanbul"),
                mood = MoodType.EXCITED,
                batteryLevel = readDeviceBatteryPercent(),
                deviceToken = ""
            )
        }
        saveUser(user)
        return user
    }

    private fun createLocalPairedCouple(
        user: UserProfile,
        roomCode: String,
        partnerName: String,
        partnerCity: CityPreset
    ): CoupleInfo {
        val now = System.currentTimeMillis()
        val couple = CoupleInfo(
            coupleId = UUID.randomUUID().toString(),
            roomCode = roomCode,
            partnerId = UUID.randomUUID().toString(),
            partnerName = partnerName,
            partnerCity = partnerCity,
            partnerMood = MoodType.MISSING_YOU,
            partnerBattery = 64,
            pairedAtMillis = now,
            anniversaryMillis = offsetDaysMillis(-182)
        )
        saveCouple(couple)
        prefs.edit().remove(KEY_PAIRING_CODE).apply()

        val events = ensureInitialEvents()
        val history = ensureInitialHistory()
        val todayState = loadTodayQuestionState()

        updateState {
            it.copy(
                hasSeenOnboarding = true,
                currentUser = user,
                couple = couple,
                activePairingCode = null,
                countdownEvents = events,
                todayQuestion = todayState,
                questionHistory = history
            )
        }
        return couple
    }

    private fun updateState(transform: (IkappUiState) -> IkappUiState) {
        val next = transform(_state.value)
        _state.value = next
        syncWidgetSnapshot(next)
    }

    private fun syncWidgetSnapshot(uiState: IkappUiState) {
        val user = uiState.currentUser
        val couple = uiState.couple
        val primary = uiState.countdownEvents.firstOrNull { it.isPrimary }
            ?: uiState.countdownEvents.minByOrNull { it.targetAtMillis }

        val snapshot = if (user != null && couple != null) {
            val distance = IkappFormatters.calculateDistanceKm(
                user.city.latitude,
                user.city.longitude,
                couple.partnerCity.latitude,
                couple.partnerCity.longitude
            )
            val tzDiff = IkappFormatters.calculateTimeDifferenceLabel(
                user.city.timezoneId,
                couple.partnerCity.timezoneId
            )
            val days = primary?.let {
                IkappFormatters.formatCountdownBreakdown(it.targetAtMillis).days
            } ?: 0L
            WidgetSnapshot(
                myName = user.displayName,
                partnerName = couple.partnerName,
                myCity = user.city.name,
                partnerCity = couple.partnerCity.name,
                distanceKm = distance,
                timeDiffLabel = tzDiff,
                primaryEventTitle = primary?.title ?: "Bir sonraki buluşma",
                daysRemaining = days,
                isPaired = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        } else {
            WidgetSnapshot(
                myName = user?.displayName ?: "Sen",
                partnerName = "Eşin",
                myCity = user?.city?.name ?: "İstanbul",
                partnerCity = "—",
                distanceKm = 0,
                timeDiffLabel = "Kod bekleniyor",
                primaryEventTitle = "ikapp'ı açıp kodla bağlan",
                daysRemaining = 0,
                isPaired = false,
                updatedAtMillis = System.currentTimeMillis()
            )
        }

        WidgetSnapshotStore.save(context, snapshot)
        IkappDistanceWidgetProvider.notifyAllWidgets(context)
    }

    private fun maybeAppendHistory(today: DailyQuestionState): List<DailyQuestionHistoryItem> {
        val current = loadHistory()
        if (!today.isUnlocked) return current
        if (current.any { it.dateKey == today.dateKey }) return current
        val entry = DailyQuestionHistoryItem(
            questionId = today.questionId,
            dateKey = today.dateKey,
            questionText = today.questionText,
            category = today.category,
            myAnswer = today.myAnswer.orEmpty(),
            partnerAnswer = today.partnerAnswer.orEmpty()
        )
        val updated = listOf(entry) + current
        saveHistory(updated)
        return updated
    }

    private fun loadTodayQuestionState(): DailyQuestionState {
        val todayKey = IkappFormatters.formatDateKey()
        val storedKey = prefs.getString(KEY_TODAY_DATE_KEY, null)
        val seed = DailyQuestionsSeed.questionForDateKey(todayKey)
        val rawMy = if (storedKey == todayKey) prefs.getString(KEY_TODAY_MY_ANSWER, null) else null
        val rawPartner = if (storedKey == todayKey) prefs.getString(KEY_TODAY_PARTNER_ANSWER, null) else null

        return DailyAnswerLockPolicy.buildState(
            questionId = seed.id,
            dateKey = todayKey,
            questionText = seed.text,
            category = seed.category,
            rawMyAnswer = rawMy,
            rawPartnerAnswer = rawPartner
        )
    }

    private fun ensureInitialEvents(): List<CountdownEvent> {
        val existing = loadEvents()
        if (existing.isNotEmpty()) return existing
        val initial = listOf(
            CountdownEvent(
                id = UUID.randomUUID().toString(),
                title = "Bir Sonraki Buluşma",
                type = CountdownEventType.MEETING,
                targetAtMillis = offsetDaysMillis(18, hour = 14),
                isPrimary = true,
                note = "Havalimanında kavuşma günü!"
            ),
            CountdownEvent(
                id = UUID.randomUUID().toString(),
                title = "1. Yıl Dönümümüz",
                type = CountdownEventType.ANNIVERSARY,
                targetAtMillis = offsetDaysMillis(124, hour = 0),
                isPrimary = false,
                note = "Özel akşam yemeği planı"
            ),
            CountdownEvent(
                id = UUID.randomUUID().toString(),
                title = "Doğum Günü",
                type = CountdownEventType.BIRTHDAY,
                targetAtMillis = offsetDaysMillis(68, hour = 0),
                isPrimary = false,
                note = "Sürpriz mektup hazırla"
            )
        )
        saveEvents(initial)
        return initial
    }

    private fun ensureInitialHistory(): List<DailyQuestionHistoryItem> {
        val existing = loadHistory()
        if (existing.isNotEmpty()) return existing
        val initial = listOf(
            DailyQuestionHistoryItem(
                questionId = "q03",
                dateKey = IkappFormatters.formatDateKey(offsetDaysMillis(-1)),
                questionText = "Şu an sihirli bir kapı olsa birlikte hangi şehre ışınlanırdık?",
                category = "Eğlenceli",
                myAnswer = "Kesinlikle akşam ışıklarında Paris'te yürürdük!",
                partnerAnswer = "Ben de Kyoto'da kiraz çiçeklerinin altında kahve içmek isterdim."
            ),
            DailyQuestionHistoryItem(
                questionId = "q04",
                dateKey = IkappFormatters.formatDateKey(offsetDaysMillis(-2)),
                questionText = "Bende seni en çok güldüren minik alışkanlığım nedir?",
                category = "Günlük",
                myAnswer = "Heyecanlanınca ellerini ovuşturman çok tatlı.",
                partnerAnswer = "Görüntülü konuşmada ilk 10 saniye kameraya doğru saçını düzeltmen!"
            )
        )
        saveHistory(initial)
        return initial
    }

    private fun offsetDaysMillis(days: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun saveUser(user: UserProfile) {
        val obj = JSONObject().apply {
            put("id", user.id)
            put("displayName", user.displayName)
            put("city", user.city.name)
            put("mood", user.mood.name)
            put("battery", user.batteryLevel)
            put("deviceToken", user.deviceToken)
        }
        prefs.edit().putString(KEY_USER, obj.toString()).apply()
    }

    private fun loadUser(): UserProfile? {
        val raw = prefs.getString(KEY_USER, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val moodName = obj.optString("mood", MoodType.HAPPY.name)
            UserProfile(
                id = obj.getString("id"),
                displayName = obj.getString("displayName"),
                city = CityPresets.findByName(obj.optString("city", "İstanbul")),
                mood = MoodType.entries.firstOrNull { it.name == moodName } ?: MoodType.HAPPY,
                batteryLevel = obj.optInt("battery", 82),
                deviceToken = obj.optString("deviceToken", "")
            )
        }.getOrNull()
    }

    private fun saveCouple(couple: CoupleInfo) {
        val obj = JSONObject().apply {
            put("coupleId", couple.coupleId)
            put("roomCode", couple.roomCode)
            put("partnerId", couple.partnerId)
            put("partnerName", couple.partnerName)
            put("partnerCity", couple.partnerCity.name)
            put("partnerMood", couple.partnerMood.name)
            put("partnerBattery", couple.partnerBattery)
            put("pairedAtMillis", couple.pairedAtMillis)
            couple.anniversaryMillis?.let { put("anniversaryMillis", it) }
        }
        prefs.edit().putString(KEY_COUPLE, obj.toString()).apply()
    }

    private fun loadCouple(): CoupleInfo? {
        val raw = prefs.getString(KEY_COUPLE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val moodName = obj.optString("partnerMood", MoodType.MISSING_YOU.name)
            CoupleInfo(
                coupleId = obj.getString("coupleId"),
                roomCode = obj.optString("roomCode", "------"),
                partnerId = obj.getString("partnerId"),
                partnerName = obj.getString("partnerName"),
                partnerCity = CityPresets.findByName(obj.optString("partnerCity", "Berlin")),
                partnerMood = MoodType.entries.firstOrNull { it.name == moodName } ?: MoodType.MISSING_YOU,
                partnerBattery = obj.optInt("partnerBattery", 64),
                pairedAtMillis = obj.getLong("pairedAtMillis"),
                anniversaryMillis = if (obj.has("anniversaryMillis")) obj.getLong("anniversaryMillis") else null
            )
        }.getOrNull()
    }

    private fun savePairingCode(info: PairingCodeInfo) {
        val obj = JSONObject().apply {
            put("code", info.code)
            put("expiresAtMillis", info.expiresAtMillis)
            put("isUsed", info.isUsed)
        }
        prefs.edit().putString(KEY_PAIRING_CODE, obj.toString()).apply()
    }

    private fun loadPairingCode(): PairingCodeInfo? {
        val raw = prefs.getString(KEY_PAIRING_CODE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val info = PairingCodeInfo(
                code = obj.getString("code"),
                expiresAtMillis = obj.getLong("expiresAtMillis"),
                isUsed = obj.optBoolean("isUsed", false)
            )
            if (info.expiresAtMillis < System.currentTimeMillis() || info.isUsed) null else info
        }.getOrNull()
    }

    private fun saveEvents(events: List<CountdownEvent>) {
        val arr = JSONArray()
        events.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("type", e.type.name)
                put("targetAtMillis", e.targetAtMillis)
                put("isPrimary", e.isPrimary)
                put("note", e.note)
            })
        }
        prefs.edit().putString(KEY_EVENTS, arr.toString()).apply()
    }

    private fun loadEvents(): List<CountdownEvent> {
        val raw = prefs.getString(KEY_EVENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val typeName = obj.optString("type", CountdownEventType.CUSTOM.name)
                    add(
                        CountdownEvent(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            type = CountdownEventType.entries.firstOrNull { it.name == typeName }
                                ?: CountdownEventType.CUSTOM,
                            targetAtMillis = obj.getLong("targetAtMillis"),
                            isPrimary = obj.optBoolean("isPrimary", false),
                            note = obj.optString("note", "")
                        )
                    )
                }
            }.sortedBy { it.targetAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveHistory(history: List<DailyQuestionHistoryItem>) {
        val arr = JSONArray()
        history.forEach { h ->
            arr.put(JSONObject().apply {
                put("questionId", h.questionId)
                put("dateKey", h.dateKey)
                put("questionText", h.questionText)
                put("category", h.category)
                put("myAnswer", h.myAnswer)
                put("partnerAnswer", h.partnerAnswer)
            })
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun loadHistory(): List<DailyQuestionHistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        DailyQuestionHistoryItem(
                            questionId = obj.getString("questionId"),
                            dateKey = obj.getString("dateKey"),
                            questionText = obj.getString("questionText"),
                            category = obj.getString("category"),
                            myAnswer = obj.getString("myAnswer"),
                            partnerAnswer = obj.getString("partnerAnswer")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistDoodleForWidget(item: DoodleItem) {
        val file = File(context.filesDir, "latest_doodle.png")
        val bitmap = MediaHelper.decodeBase64ToBitmap(item.imageBase64)
        if (bitmap != null) {
            MediaHelper.saveBitmapToFile(bitmap, file, asPng = true)
        }
        DoodleWidgetSnapshotStore.save(
            context,
            DoodleWidgetSnapshot(
                senderName = item.senderName,
                note = item.note,
                imageFilePath = file.absolutePath,
                updatedAtMillis = item.createdAtMillis,
                isPaired = true
            )
        )
        IkappDoodleWidgetProvider.notifyAllWidgets(context)
    }

    private fun clearDoodleWidgetFile() {
        runCatching { File(context.filesDir, "latest_doodle.png").delete() }
        DoodleWidgetSnapshotStore.save(
            context,
            DoodleWidgetSnapshot(
                senderName = "Çizim & Not",
                note = "",
                imageFilePath = "",
                updatedAtMillis = System.currentTimeMillis(),
                isPaired = false
            )
        )
        IkappDoodleWidgetProvider.notifyAllWidgets(context)
    }

    private fun saveDoodle(item: DoodleItem) {
        val obj = JSONObject().apply {
            put("id", item.id)
            put("senderName", item.senderName)
            put("isMine", item.isMine)
            put("imageBase64", item.imageBase64)
            put("note", item.note)
            put("createdAtMillis", item.createdAtMillis)
        }
        prefs.edit().putString(KEY_DOODLE, obj.toString()).apply()
    }

    private fun loadDoodle(): DoodleItem? {
        val raw = prefs.getString(KEY_DOODLE, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            DoodleItem(
                id = o.getString("id"),
                senderName = o.optString("senderName", "Eşin"),
                isMine = o.optBoolean("isMine", false),
                imageBase64 = o.getString("imageBase64"),
                note = o.optString("note", ""),
                createdAtMillis = o.optLong("createdAtMillis", 0L)
            )
        }.getOrNull()
    }

    private fun saveLatestNudge(nudge: NudgeItem) {
        val obj = JSONObject().apply {
            put("id", nudge.id)
            put("senderName", nudge.senderName)
            put("isMine", nudge.isMine)
            put("message", nudge.message)
            put("emoji", nudge.emoji)
            put("createdAtMillis", nudge.createdAtMillis)
        }
        prefs.edit().putString(KEY_LATEST_NUDGE, obj.toString()).apply()
    }

    private fun loadLatestNudge(): NudgeItem? {
        val raw = prefs.getString(KEY_LATEST_NUDGE, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            NudgeItem(
                id = o.getString("id"),
                senderName = o.optString("senderName", "Eşin"),
                isMine = o.optBoolean("isMine", false),
                message = o.optString("message", "Seni özledim"),
                emoji = o.optString("emoji", "💓"),
                createdAtMillis = o.optLong("createdAtMillis", 0L)
            )
        }.getOrNull()
    }

    private fun savePhotos(photos: List<DailyPhotoItem>) {
        val arr = JSONArray()
        photos.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("dateKey", p.dateKey)
                put("senderName", p.senderName)
                put("isMine", p.isMine)
                put("imageBase64", p.imageBase64)
                put("caption", p.caption)
                put("createdAtMillis", p.createdAtMillis)
                put("isFavorite", p.isFavorite)
            })
        }
        prefs.edit().putString(KEY_PHOTOS, arr.toString()).apply()
    }

    private fun loadPhotos(): List<DailyPhotoItem> {
        val raw = prefs.getString(KEY_PHOTOS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DailyPhotoItem(
                            id = o.getString("id"),
                            dateKey = o.getString("dateKey"),
                            senderName = o.optString("senderName", "Eşin"),
                            isMine = o.optBoolean("isMine", false),
                            imageBase64 = o.getString("imageBase64"),
                            caption = o.optString("caption", ""),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            isFavorite = o.optBoolean("isFavorite", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveVoiceNotes(notes: List<VoiceNoteItem>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("senderName", n.senderName)
                put("isMine", n.isMine)
                put("title", n.title)
                put("durationSec", n.durationSec)
                put("unlockAtMillis", n.unlockAtMillis)
                put("createdAtMillis", n.createdAtMillis)
                put("isUnlocked", n.isUnlocked)
                put("isFavorite", n.isFavorite)
            })
        }
        prefs.edit().putString(KEY_VOICE_NOTES, arr.toString()).apply()
    }

    private fun loadVoiceNotes(): List<VoiceNoteItem> {
        val raw = prefs.getString(KEY_VOICE_NOTES, null) ?: return emptyList()
        val now = System.currentTimeMillis()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.getString("id")
                    val isMine = o.optBoolean("isMine", false)
                    val unlockAt = o.optLong("unlockAtMillis", 0L)
                    add(
                        VoiceNoteItem(
                            id = id,
                            senderName = o.optString("senderName", "Eşin"),
                            isMine = isMine,
                            title = o.optString("title", "Sesli Not"),
                            durationSec = o.optInt("durationSec", 1),
                            unlockAtMillis = unlockAt,
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            isUnlocked = VoiceNoteLockPolicy.isUnlocked(isMine, unlockAt, now),
                            localAudioBase64 = readCachedVoiceAudio(id),
                            isFavorite = o.optBoolean("isFavorite", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun cacheVoiceAudio(noteId: String, audioBase64: String) {
        runCatching {
            val safe = noteId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            val dir = File(context.filesDir, "voice_cache").apply { mkdirs() }
            File(dir, "$safe.b64").writeText(audioBase64)
        }
    }

    private fun readCachedVoiceAudio(noteId: String): String? {
        return runCatching {
            val safe = noteId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            val file = File(File(context.filesDir, "voice_cache"), "$safe.b64")
            if (file.exists()) file.readText().takeIf { it.isNotBlank() } else null
        }.getOrNull()
    }

    private fun deleteCachedVoiceAudio(noteId: String) {
        runCatching {
            val safe = noteId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            File(File(context.filesDir, "voice_cache"), "$safe.b64").delete()
        }
    }

    private fun D1CustomQuestionDto.toItem(): CustomQuestionItem {
        val unlocked = myAnswer != null && partnerHasAnswered && partnerAnswer != null
        return CustomQuestionItem(
            id = id,
            creatorName = creatorName,
            isCreatedByMe = isCreatedByMe,
            questionText = questionText,
            category = category,
            createdAtMillis = createdAt,
            myAnswer = myAnswer,
            partnerHasAnswered = partnerHasAnswered,
            partnerAnswer = if (unlocked) partnerAnswer else null
        )
    }

    private fun saveCustomQuestions(list: List<CustomQuestionItem>) {
        val arr = JSONArray()
        list.forEach { q ->
            arr.put(JSONObject().apply {
                put("id", q.id)
                put("creatorName", q.creatorName)
                put("isCreatedByMe", q.isCreatedByMe)
                put("questionText", q.questionText)
                put("category", q.category)
                put("createdAtMillis", q.createdAtMillis)
                if (q.myAnswer != null) put("myAnswer", q.myAnswer)
                put("partnerHasAnswered", q.partnerHasAnswered)
                if (q.partnerAnswer != null) put("partnerAnswer", q.partnerAnswer)
            })
        }
        prefs.edit().putString(KEY_CUSTOM_QUESTIONS, arr.toString()).apply()
    }

    private fun loadCustomQuestions(): List<CustomQuestionItem> {
        val raw = prefs.getString(KEY_CUSTOM_QUESTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val myA = if (o.has("myAnswer") && !o.isNull("myAnswer")) {
                        o.optString("myAnswer").takeIf { it.isNotBlank() }
                    } else null
                    val pA = if (o.has("partnerAnswer") && !o.isNull("partnerAnswer")) {
                        o.optString("partnerAnswer").takeIf { it.isNotBlank() }
                    } else null
                    val pHas = o.optBoolean("partnerHasAnswered", pA != null)
                    val unlocked = myA != null && pHas && pA != null
                    add(
                        CustomQuestionItem(
                            id = o.getString("id"),
                            creatorName = o.optString("creatorName", "Eşin"),
                            isCreatedByMe = o.optBoolean("isCreatedByMe", false),
                            questionText = o.optString("questionText", ""),
                            category = o.optString("category", "Özel"),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            myAnswer = myA,
                            partnerHasAnswered = pHas,
                            partnerAnswer = if (unlocked) pA else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    // ---- Faz 3 Dönüştürücü & Yerel Depolama Yardımcıları ----

    private fun D1CompanionDto.toState(): CoupleCompanionState = CoupleCompanionState(
        companionType = companionType,
        name = name,
        streakDays = streakDays,
        bestStreak = bestStreak,
        carePoints = carePoints,
        stage = stage,
        health = health,
        caredByMeToday = caredByMeToday,
        caredByPartnerToday = caredByPartnerToday,
        lastInteractionAtMillis = lastInteractionAt
    )

    private fun D1BucketItemDto.toItem(): BucketListItem = BucketListItem(
        id = id,
        title = title,
        category = category,
        isCompleted = isCompleted,
        createdByName = createdByName,
        completedByName = completedByName,
        createdAtMillis = createdAt,
        completedAtMillis = completedAt
    )

    private fun D1TimeCapsuleDto.toItem(unlocked: Boolean, body: String?): TimeCapsuleItem = TimeCapsuleItem(
        id = id,
        senderName = senderName,
        isMine = isMine,
        title = title,
        moodEmoji = moodEmoji,
        unlockAtMillis = unlockAt,
        createdAtMillis = createdAt,
        isUnlocked = unlocked,
        openedBody = body
    )

    private fun D1QuizResultDto.toItem(): QuizPackResult {
        val unlocked = myAnswers != null && partnerHasSubmitted && partnerAnswers != null
        return QuizPackResult(
            packId = packId,
            myAnswers = myAnswers,
            partnerHasSubmitted = partnerHasSubmitted,
            partnerAnswers = if (unlocked) partnerAnswers else null
        )
    }

    private fun saveCompanion(c: CoupleCompanionState) {
        val obj = JSONObject().apply {
            put("companionType", c.companionType.name)
            put("name", c.name)
            put("streakDays", c.streakDays)
            put("bestStreak", c.bestStreak)
            put("carePoints", c.carePoints)
            put("stage", c.stage)
            put("health", c.health)
            put("caredByMeToday", c.caredByMeToday)
            put("caredByPartnerToday", c.caredByPartnerToday)
            put("lastInteractionAtMillis", c.lastInteractionAtMillis)
        }
        prefs.edit().putString(KEY_COMPANION, obj.toString()).apply()
    }

    private fun loadCompanion(): CoupleCompanionState? {
        val raw = prefs.getString(KEY_COMPANION, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val rawType = o.optString("companionType", CompanionType.PLANT.name)
            val type = CompanionType.entries.firstOrNull { it.name == rawType } ?: CompanionType.PLANT
            val now = System.currentTimeMillis()
            val lastTs = o.optLong("lastInteractionAtMillis", now)
            CoupleCompanionState(
                companionType = type,
                name = o.optString("name", "Minik Filiz"),
                streakDays = o.optInt("streakDays", 1),
                bestStreak = o.optInt("bestStreak", 1),
                carePoints = o.optInt("carePoints", 10),
                stage = o.optInt("stage", 1),
                health = CompanionPolicy.computeDecayedHealth(o.optInt("health", 100), lastTs, now),
                caredByMeToday = o.optBoolean("caredByMeToday", false),
                caredByPartnerToday = o.optBoolean("caredByPartnerToday", false),
                lastInteractionAtMillis = lastTs
            )
        }.getOrNull()
    }

    private fun saveBucketItems(list: List<BucketListItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("category", item.category.name)
                put("isCompleted", item.isCompleted)
                put("createdByName", item.createdByName)
                if (item.completedByName != null) put("completedByName", item.completedByName)
                put("createdAtMillis", item.createdAtMillis)
                if (item.completedAtMillis != null) put("completedAtMillis", item.completedAtMillis)
            })
        }
        prefs.edit().putString(KEY_BUCKET_ITEMS, arr.toString()).apply()
    }

    private fun loadBucketItems(): List<BucketListItem> {
        val raw = prefs.getString(KEY_BUCKET_ITEMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rawCat = o.optString("category", BucketCategory.MEETING.name)
                    val cat = BucketCategory.entries.firstOrNull { it.name == rawCat } ?: BucketCategory.MEETING
                    add(
                        BucketListItem(
                            id = o.getString("id"),
                            title = o.optString("title", ""),
                            category = cat,
                            isCompleted = o.optBoolean("isCompleted", false),
                            createdByName = o.optString("createdByName", ""),
                            completedByName = if (o.has("completedByName") && !o.isNull("completedByName")) {
                                o.optString("completedByName").takeIf { it.isNotBlank() }
                            } else null,
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            completedAtMillis = if (o.has("completedAtMillis") && !o.isNull("completedAtMillis")) {
                                o.optLong("completedAtMillis")
                            } else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTimeCapsules(list: List<TimeCapsuleItem>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("senderName", c.senderName)
                put("isMine", c.isMine)
                put("title", c.title)
                put("moodEmoji", c.moodEmoji)
                put("unlockAtMillis", c.unlockAtMillis)
                put("createdAtMillis", c.createdAtMillis)
                put("isUnlocked", c.isUnlocked)
            })
        }
        prefs.edit().putString(KEY_TIME_CAPSULES, arr.toString()).apply()
    }

    private fun loadTimeCapsules(): List<TimeCapsuleItem> {
        val raw = prefs.getString(KEY_TIME_CAPSULES, null) ?: return emptyList()
        val bodies = loadCapsuleBodies()
        val now = System.currentTimeMillis()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.getString("id")
                    val unlockAt = o.optLong("unlockAtMillis", 0L)
                    val unlocked = TimeCapsulePolicy.isUnlocked(unlockAt, now) || o.optBoolean("isUnlocked", false)
                    add(
                        TimeCapsuleItem(
                            id = id,
                            senderName = o.optString("senderName", "Eşin"),
                            isMine = o.optBoolean("isMine", false),
                            title = o.optString("title", "Mektup"),
                            moodEmoji = o.optString("moodEmoji", "💌"),
                            unlockAtMillis = unlockAt,
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            isUnlocked = unlocked,
                            openedBody = if (unlocked) bodies[id] else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCapsuleBody(id: String, body: String) {
        val map = loadCapsuleBodies().toMutableMap()
        map[id] = body
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_CAPSULE_BODIES, obj.toString()).apply()
    }

    private fun loadCapsuleBodies(): Map<String, String> {
        val raw = prefs.getString(KEY_CAPSULE_BODIES, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key -> put(key, obj.optString(key, "")) }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveQuizResults(list: List<QuizPackResult>) {
        val arr = JSONArray()
        list.forEach { q ->
            arr.put(JSONObject().apply {
                put("packId", q.packId)
                if (q.myAnswers != null) put("myAnswers", JSONArray(q.myAnswers))
                put("partnerHasSubmitted", q.partnerHasSubmitted)
                if (q.partnerAnswers != null) put("partnerAnswers", JSONArray(q.partnerAnswers))
            })
        }
        prefs.edit().putString(KEY_QUIZ_RESULTS, arr.toString()).apply()
    }

    private fun loadQuizResults(): List<QuizPackResult> {
        val raw = prefs.getString(KEY_QUIZ_RESULTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val myArr = if (o.has("myAnswers") && !o.isNull("myAnswers")) o.optJSONArray("myAnswers") else null
                    val partnerArr = if (o.has("partnerAnswers") && !o.isNull("partnerAnswers")) o.optJSONArray("partnerAnswers") else null
                    val myList = myArr?.let { a -> buildList { for (j in 0 until a.length()) add(a.optInt(j, 0)) } }
                    val partnerList = partnerArr?.let { a -> buildList { for (j in 0 until a.length()) add(a.optInt(j, 0)) } }
                    val pHas = o.optBoolean("partnerHasSubmitted", partnerList != null)
                    val unlocked = myList != null && pHas && partnerList != null
                    add(
                        QuizPackResult(
                            packId = o.getString("packId"),
                            myAnswers = myList,
                            partnerHasSubmitted = pHas,
                            partnerAnswers = if (unlocked) partnerList else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "ikapp_state"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_API_BASE_URL = "d1_api_base_url"
        private const val KEY_LAST_SYNCED_AT = "d1_last_synced_at"
        private const val KEY_USER = "user_json"
        private const val KEY_COUPLE = "couple_json"
        private const val KEY_PAIRING_CODE = "pairing_code_json"
        private const val KEY_EVENTS = "events_json"
        private const val KEY_HISTORY = "history_json"
        private const val KEY_TODAY_DATE_KEY = "today_date_key"
        private const val KEY_TODAY_MY_ANSWER = "today_my_answer"
        private const val KEY_TODAY_PARTNER_ANSWER = "today_partner_answer"
        private const val KEY_DOODLE = "p2_doodle_json"
        private const val KEY_LAST_DOODLE_CREATED_AT = "p2_last_doodle_ts"
        private const val KEY_LATEST_NUDGE = "p2_latest_nudge_json"
        private const val KEY_LAST_NOTIFIED_NUDGE_ID = "p2_last_nudge_id"
        private const val KEY_LAST_SENT_NUDGE_AT = "p2_last_sent_nudge_ts"
        private const val KEY_TODAY_NUDGE_COUNT = "p2_today_nudge_count"
        private const val KEY_NUDGE_COOLDOWN_SEC = "p2_nudge_cooldown_sec"
        private const val KEY_PHOTOS = "p2_photos_json"
        private const val KEY_LAST_PHOTOS_LATEST_AT = "p2_last_photos_ts"
        private const val KEY_VOICE_NOTES = "p2_voice_notes_json"
        private const val KEY_CUSTOM_QUESTIONS = "p2_custom_questions_json"
        private const val KEY_COMPANION = "p3_companion_json"
        private const val KEY_BUCKET_ITEMS = "p3_bucket_json"
        private const val KEY_TIME_CAPSULES = "p3_capsules_json"
        private const val KEY_CAPSULE_BODIES = "p3_capsule_bodies_json"
        private const val KEY_QUIZ_RESULTS = "p3_quizzes_json"
        private const val PAIRING_TTL_MILLIS = 15L * 60L * 1000L
    }
}

object WidgetSnapshotStore {
    private const val PREFS = "ikapp_widget_snapshot"

    fun save(context: Context, snapshot: WidgetSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("myName", snapshot.myName)
            .putString("partnerName", snapshot.partnerName)
            .putString("myCity", snapshot.myCity)
            .putString("partnerCity", snapshot.partnerCity)
            .putInt("distanceKm", snapshot.distanceKm)
            .putString("timeDiffLabel", snapshot.timeDiffLabel)
            .putString("primaryEventTitle", snapshot.primaryEventTitle)
            .putLong("daysRemaining", snapshot.daysRemaining)
            .putBoolean("isPaired", snapshot.isPaired)
            .putLong("updatedAtMillis", snapshot.updatedAtMillis)
            .apply()
    }

    fun load(context: Context): WidgetSnapshot {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WidgetSnapshot(
            myName = p.getString("myName", "Sen") ?: "Sen",
            partnerName = p.getString("partnerName", "Eşin") ?: "Eşin",
            myCity = p.getString("myCity", "İstanbul") ?: "İstanbul",
            partnerCity = p.getString("partnerCity", "—") ?: "—",
            distanceKm = p.getInt("distanceKm", 0),
            timeDiffLabel = p.getString("timeDiffLabel", "Kod bekleniyor") ?: "Kod bekleniyor",
            primaryEventTitle = p.getString("primaryEventTitle", "ikapp'ı açıp kodla bağlan") ?: "ikapp'ı açıp kodla bağlan",
            daysRemaining = p.getLong("daysRemaining", 0L),
            isPaired = p.getBoolean("isPaired", false),
            updatedAtMillis = p.getLong("updatedAtMillis", 0L)
        )
    }
}
