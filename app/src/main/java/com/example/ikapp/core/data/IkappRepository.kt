package com.example.ikapp.core.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.ikapp.core.model.CalendarAvailability
import com.example.ikapp.core.model.CalendarCategory
import com.example.ikapp.core.model.CalendarCustomization
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CalendarOwnerScope
import com.example.ikapp.core.model.CalendarRecurrence
import com.example.ikapp.core.model.CityPreset
import com.example.ikapp.core.model.CityPresets
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.CountdownEventType
import com.example.ikapp.core.model.CoupleInfo
import com.example.ikapp.core.model.CustomQuestionItem
import com.example.ikapp.core.model.DailyCareState
import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.model.DailyQuestionHistoryItem
import com.example.ikapp.core.model.DailyQuestionState
import com.example.ikapp.core.model.DoodleItem
import com.example.ikapp.core.model.DoodleWidgetSnapshot
import com.example.ikapp.core.model.HapticStrength
import com.example.ikapp.core.model.HomeCustomization
import com.example.ikapp.core.model.IkappUiState
import com.example.ikapp.core.model.IncomingRejoinRequest
import com.example.ikapp.core.model.MealSlot
import com.example.ikapp.core.model.MemberCareLog
import com.example.ikapp.core.model.MoodType
import com.example.ikapp.core.model.NudgeItem
import com.example.ikapp.core.model.PairingCodeInfo
import com.example.ikapp.core.model.PendingRejoinRequest
import com.example.ikapp.core.model.TouchSyncState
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

sealed interface JoinPairOutcome {
    data class Joined(val couple: CoupleInfo) : JoinPairOutcome
    data class PendingApproval(val request: PendingRejoinRequest) : JoinPairOutcome
}

sealed interface RejoinPollOutcome {
    data object Pending : RejoinPollOutcome
    data class Approved(val couple: CoupleInfo) : RejoinPollOutcome
    data object Rejected : RejoinPollOutcome
    data object Cancelled : RejoinPollOutcome
    data object Expired : RejoinPollOutcome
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
    suspend fun joinWithCode(displayName: String, code: String): RepoResult<JoinPairOutcome>
    suspend fun pollRejoinStatus(): RepoResult<RejoinPollOutcome>
    suspend fun cancelPendingRejoin(): RepoResult<Unit>
    suspend fun approveRejoinRequest(requestId: String): RepoResult<Unit>
    suspend fun rejectRejoinRequest(requestId: String): RepoResult<Unit>
    fun simulatePartnerPair(displayName: String, partnerName: String = "Deniz"): CoupleInfo
    suspend fun unpair()
    fun resetSession()
    suspend fun updateProfile(displayName: String, city: CityPreset, mood: MoodType): RepoResult<Unit>
    suspend fun updateProfilePhoto(avatarBase64: String?): RepoResult<Unit>
    fun updatePartnerCityForPreview(city: CityPreset)
    suspend fun addCountdownEvent(
        title: String,
        type: CountdownEventType,
        targetAtMillis: Long,
        endAtMillis: Long? = null,
        isPrimary: Boolean,
        note: String = ""
    ): RepoResult<Unit>
    suspend fun setPrimaryCountdown(eventId: String): RepoResult<Unit>
    suspend fun deleteCountdownEvent(eventId: String): RepoResult<Unit>
    suspend fun addCalendarEvent(event: CalendarEventItem): RepoResult<CalendarEventItem>
    suspend fun updateCalendarEvent(event: CalendarEventItem): RepoResult<CalendarEventItem>
    suspend fun toggleCalendarEventCompleted(eventId: String): RepoResult<Boolean>
    suspend fun deleteCalendarEvent(eventId: String): RepoResult<Unit>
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
    suspend fun toggleDoodleFavorite(doodleId: String): RepoResult<Boolean>
    fun setHapticStrength(strength: HapticStrength)
    fun setNudgeCooldownSeconds(seconds: Int)
    fun setLiveSyncEnabled(enabled: Boolean)
    fun updateHomeCustomization(config: HomeCustomization)
    fun resetHomeCustomization()
    fun updateCalendarCustomization(config: CalendarCustomization)
    fun resetCalendarCustomization()
    suspend fun syncTouchPresence(isHolding: Boolean, x: Float = 0.5f, y: Float = 0.5f): RepoResult<TouchSyncState>
    suspend fun pollTouchPresence(): RepoResult<TouchSyncState>
    suspend fun createCustomQuestion(questionText: String, category: String): RepoResult<Unit>
    suspend fun submitCustomQuestionAnswer(questionId: String, answerText: String): RepoResult<Unit>
    suspend fun deleteCustomQuestion(questionId: String): RepoResult<Unit>
    fun simulatePartnerCustomAnswer(questionId: String)
    suspend fun toggleMealLogged(slot: MealSlot): RepoResult<Unit>
    suspend fun addSnackIntake(): RepoResult<Unit>
    suspend fun removeLastSnackIntake(): RepoResult<Unit>
    suspend fun addWaterIntake(): RepoResult<Unit>
    suspend fun removeLastWaterIntake(): RepoResult<Unit>
    fun simulatePartnerCare()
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
            pendingRejoinRequest = if (couple == null) loadPendingRejoinRequest() else null,
            countdownEvents = events,
            calendarEvents = if (couple != null) loadCalendarEvents() else emptyList(),
            todayQuestion = todayQuestion,
            questionHistory = history,
            customQuestions = if (couple != null) loadCustomQuestions() else emptyList(),
            todayCare = if (couple != null) loadTodayCare() else null,
            latestDoodle = if (couple != null) loadDoodles().firstOrNull() ?: loadDoodle() else null,
            doodles = if (couple != null) loadDoodles() else emptyList(),
            latestNudge = if (couple != null) loadLatestNudge() else null,
            todayNudgeCount = if (couple != null) prefs.getInt(KEY_TODAY_NUDGE_COUNT, 0) else 0,
            lastSentNudgeAtMillis = prefs.getLong(KEY_LAST_SENT_NUDGE_AT, 0L),
            hapticStrength = HapticAndNotificationHelper.loadSavedHapticStrength(context),
            nudgeCooldownSeconds = prefs.getInt(KEY_NUDGE_COOLDOWN_SEC, 15).coerceIn(3, 30),
            liveSyncEnabled = PartnerLiveSyncService.isLiveSyncEnabled(context),
            dailyPhotos = if (couple != null) loadPhotos() else emptyList(),
            voiceNotes = if (couple != null) loadVoiceNotes() else emptyList(),
            homeCustomization = HomeCustomizationPolicy.deserialize(prefs.getString(KEY_HOME_CUSTOMIZATION, null)),
            calendarCustomization = CalendarCustomizationPolicy.deserialize(prefs.getString(KEY_CALENDAR_CUSTOMIZATION, null)),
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

    override suspend fun joinWithCode(displayName: String, code: String): RepoResult<JoinPairOutcome> {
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
                is RepoResult.Success -> when (val outcome = res.data) {
                    is D1JoinRoomResult.Joined -> {
                        clearPendingRejoinRequest()
                        applyRemoteState(outcome.deviceToken, outcome.state)
                        val couple = _state.value.couple
                        if (couple != null) RepoResult.Success(JoinPairOutcome.Joined(couple))
                        else RepoResult.Error("Eşleşme bilgisi alınamadı.")
                    }
                    is D1JoinRoomResult.PendingApproval -> {
                        val req = PendingRejoinRequest(
                            requestId = outcome.requestId,
                            requesterToken = outcome.requesterToken,
                            pairCode = outcome.pairCode.ifBlank { cleanCode },
                            expiresAtMillis = outcome.expiresAt
                        )
                        savePendingRejoinRequest(req)
                        prefs.edit().remove(KEY_PAIRING_CODE).apply()
                        val cleanedUser = _state.value.currentUser?.copy(
                            displayName = cleanName,
                            deviceToken = ""
                        )?.also { saveUser(it) }
                        updateState {
                            it.copy(
                                isSyncing = false,
                                syncError = null,
                                currentUser = cleanedUser ?: it.currentUser,
                                activePairingCode = null,
                                pendingRejoinRequest = req
                            )
                        }
                        RepoResult.Success(JoinPairOutcome.PendingApproval(req))
                    }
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
        return RepoResult.Success(JoinPairOutcome.Joined(couple))
    }

    override suspend fun pollRejoinStatus(): RepoResult<RejoinPollOutcome> {
        val pending = _state.value.pendingRejoinRequest
            ?: return RepoResult.Success(RejoinPollOutcome.Cancelled)
        val baseUrl = _state.value.apiBaseUrl
        if (baseUrl.isBlank()) {
            clearPendingRejoinRequest()
            updateState { it.copy(pendingRejoinRequest = null) }
            return RepoResult.Success(RejoinPollOutcome.Cancelled)
        }

        return when (val res = d1Client.pollRejoinStatus(baseUrl, pending.requestId, pending.requesterToken, IkappFormatters.formatDateKey())) {
            is RepoResult.Error -> res
            is RepoResult.Success -> when (val poll = res.data) {
                is D1RejoinPollResult.Pending -> {
                    if (poll.expiresAt > 0L && poll.expiresAt != pending.expiresAtMillis) {
                        val updated = pending.copy(expiresAtMillis = poll.expiresAt)
                        savePendingRejoinRequest(updated)
                        updateState { it.copy(pendingRejoinRequest = updated) }
                    }
                    RepoResult.Success(RejoinPollOutcome.Pending)
                }
                is D1RejoinPollResult.Approved -> {
                    clearPendingRejoinRequest()
                    applyRemoteState(poll.deviceToken, poll.state)
                    val couple = _state.value.couple
                    if (couple != null) RepoResult.Success(RejoinPollOutcome.Approved(couple))
                    else RepoResult.Error("Oturum bilgisi alınamadı.")
                }
                D1RejoinPollResult.Rejected -> {
                    clearPendingRejoinRequest()
                    updateState { it.copy(pendingRejoinRequest = null, isSyncing = false) }
                    RepoResult.Success(RejoinPollOutcome.Rejected)
                }
                D1RejoinPollResult.Cancelled -> {
                    clearPendingRejoinRequest()
                    updateState { it.copy(pendingRejoinRequest = null, isSyncing = false) }
                    RepoResult.Success(RejoinPollOutcome.Cancelled)
                }
                D1RejoinPollResult.Expired -> {
                    clearPendingRejoinRequest()
                    updateState { it.copy(pendingRejoinRequest = null, isSyncing = false) }
                    RepoResult.Success(RejoinPollOutcome.Expired)
                }
            }
        }
    }

    override suspend fun cancelPendingRejoin(): RepoResult<Unit> {
        val pending = _state.value.pendingRejoinRequest
        val baseUrl = _state.value.apiBaseUrl
        if (pending != null && baseUrl.isNotBlank()) {
            d1Client.cancelRejoinRequest(baseUrl, pending.requestId, pending.requesterToken)
        }
        clearPendingRejoinRequest()
        updateState { it.copy(pendingRejoinRequest = null, isSyncing = false) }
        return RepoResult.Success(Unit)
    }

    override suspend fun approveRejoinRequest(requestId: String): RepoResult<Unit> {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isBlank() || token.isBlank()) {
            return RepoResult.Error("Sunucu bağlantısı bulunamadı.")
        }
        return when (val res = d1Client.approveRejoinRequest(baseUrl, token, requestId)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> {
                updateState { it.copy(incomingRejoinRequest = null) }
                syncNow()
                RepoResult.Success(Unit)
            }
        }
    }

    override suspend fun rejectRejoinRequest(requestId: String): RepoResult<Unit> {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isBlank() || token.isBlank()) {
            return RepoResult.Error("Sunucu bağlantısı bulunamadı.")
        }
        return when (val res = d1Client.rejectRejoinRequest(baseUrl, token, requestId)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> {
                updateState { it.copy(incomingRejoinRequest = null) }
                RepoResult.Success(Unit)
            }
        }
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
        val cleanedUser = _state.value.currentUser?.copy(deviceToken = "")?.also { saveUser(it) }
        prefs.edit()
            .remove(KEY_COUPLE)
            .remove(KEY_PAIRING_CODE)
            .remove(KEY_PENDING_REJOIN_REQUEST)
            .remove(KEY_EVENTS)
            .remove(KEY_CALENDAR_EVENTS)
            .remove(KEY_HISTORY)
            .remove(KEY_TODAY_MY_ANSWER)
            .remove(KEY_TODAY_PARTNER_ANSWER)
            .remove(KEY_TODAY_DATE_KEY)
            .remove(KEY_DOODLE)
            .remove(KEY_DOODLES)
            .remove(KEY_LAST_DOODLE_CREATED_AT)
            .remove(KEY_LATEST_NUDGE)
            .remove(KEY_LAST_NOTIFIED_NUDGE_ID)
            .remove(KEY_TODAY_NUDGE_COUNT)
            .remove(KEY_PHOTOS)
            .remove(KEY_LAST_PHOTOS_LATEST_AT)
            .remove(KEY_VOICE_NOTES)
            .remove(KEY_CUSTOM_QUESTIONS)
            .remove(KEY_TODAY_CARE)
            .apply()
        clearDoodleWidgetFile()
        PartnerLiveSyncService.stop(context)
        WidgetSyncHelper.clearNotificationMarkers(context)
        updateState {
            it.copy(
                currentUser = cleanedUser ?: it.currentUser,
                couple = null,
                activePairingCode = null,
                pendingRejoinRequest = null,
                incomingRejoinRequest = null,
                countdownEvents = emptyList(),
                calendarEvents = emptyList(),
                todayQuestion = null,
                questionHistory = emptyList(),
                customQuestions = emptyList(),
                todayCare = null,
                latestDoodle = null,
                doodles = emptyList(),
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
            .remove(KEY_PENDING_REJOIN_REQUEST)
            .remove(KEY_EVENTS)
            .remove(KEY_CALENDAR_EVENTS)
            .remove(KEY_HISTORY)
            .remove(KEY_TODAY_MY_ANSWER)
            .remove(KEY_TODAY_PARTNER_ANSWER)
            .remove(KEY_TODAY_DATE_KEY)
            .remove(KEY_DOODLE)
            .remove(KEY_DOODLES)
            .remove(KEY_LAST_DOODLE_CREATED_AT)
            .remove(KEY_LATEST_NUDGE)
            .remove(KEY_LAST_NOTIFIED_NUDGE_ID)
            .remove(KEY_TODAY_NUDGE_COUNT)
            .remove(KEY_PHOTOS)
            .remove(KEY_LAST_PHOTOS_LATEST_AT)
            .remove(KEY_VOICE_NOTES)
            .remove(KEY_CUSTOM_QUESTIONS)
            .remove(KEY_TODAY_CARE)
            .apply()
        clearDoodleWidgetFile()
        PartnerLiveSyncService.stop(context)
        WidgetSyncHelper.clearNotificationMarkers(context)
        updateState {
            it.copy(
                currentUser = null,
                couple = null,
                activePairingCode = null,
                pendingRejoinRequest = null,
                incomingRejoinRequest = null,
                countdownEvents = emptyList(),
                calendarEvents = emptyList(),
                todayQuestion = null,
                questionHistory = emptyList(),
                customQuestions = emptyList(),
                todayCare = null,
                latestDoodle = null,
                doodles = emptyList(),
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

    override suspend fun updateProfilePhoto(avatarBase64: String?): RepoResult<Unit> {
        val current = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val normalized = if (!avatarBase64.isNullOrBlank()) {
            MediaHelper.normalizeOptionalAvatarBase64(avatarBase64)
                ?: return RepoResult.Error("Profil fotoğrafı çok büyük, lütfen başka bir görsel seç.")
        } else {
            null
        }
        mutationCounter.incrementAndGet()
        val battery = readDeviceBatteryPercent()
        val updated = current.copy(
            avatarBase64 = normalized,
            batteryLevel = battery
        )
        saveUser(updated)
        updateState { it.copy(currentUser = updated, syncError = null) }

        val baseUrl = _state.value.apiBaseUrl
        if (baseUrl.isNotBlank() && updated.deviceToken.isNotBlank()) {
            return when (
                val res = d1Client.updateProfile(
                    baseUrl = baseUrl,
                    token = updated.deviceToken,
                    displayName = updated.displayName,
                    city = updated.city,
                    mood = updated.mood,
                    battery = battery,
                    avatarBase64 = normalized,
                    updateAvatar = true
                )
            ) {
                is RepoResult.Error -> {
                    saveUser(current)
                    updateState { it.copy(currentUser = current, syncError = res.message) }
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
        endAtMillis: Long?,
        isPrimary: Boolean,
        note: String
    ): RepoResult<Unit> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return RepoResult.Error("Başlık boş olamaz.")
        val cleanEnd = endAtMillis?.takeIf { it > targetAtMillis }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.addCountdown(baseUrl, token, cleanTitle, type, targetAtMillis, cleanEnd, isPrimary, note.trim())) {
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
            endAtMillis = cleanEnd,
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

    override suspend fun addCalendarEvent(event: CalendarEventItem): RepoResult<CalendarEventItem> {
        mutationCounter.incrementAndGet()
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val now = System.currentTimeMillis()
        val prepared = event.copy(
            id = event.id.ifBlank { UUID.randomUUID().toString() },
            createdByName = user.displayName,
            isCreatedByMe = true,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val saved = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.createCalendarEvent(baseUrl, token, prepared)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    return res
                }
                is RepoResult.Success -> res.data
            }
        } else {
            prepared
        }
        val updated = (_state.value.calendarEvents.filterNot { it.id == saved.id } + saved)
            .sortedWith(compareBy<CalendarEventItem> { it.startDateKey }.thenBy { it.startTimeMinutes ?: -1 })
        saveCalendarEvents(updated)
        updateState { it.copy(calendarEvents = updated, syncError = null) }
        return RepoResult.Success(saved)
    }

    override suspend fun updateCalendarEvent(event: CalendarEventItem): RepoResult<CalendarEventItem> {
        mutationCounter.incrementAndGet()
        val user = _state.value.currentUser ?: return RepoResult.Error("Kullanıcı bulunamadı.")
        val baseUrl = _state.value.apiBaseUrl
        val token = user.deviceToken
        val prepared = event.copy(updatedAtMillis = System.currentTimeMillis())
        val saved = if (baseUrl.isNotBlank() && token.isNotBlank()) {
            when (val res = d1Client.updateCalendarEvent(baseUrl, token, prepared)) {
                is RepoResult.Error -> {
                    updateState { it.copy(syncError = res.message) }
                    return res
                }
                is RepoResult.Success -> res.data
            }
        } else {
            prepared
        }
        val updated = _state.value.calendarEvents
            .map { if (it.id == saved.id) saved else it }
            .sortedWith(compareBy<CalendarEventItem> { it.startDateKey }.thenBy { it.startTimeMinutes ?: -1 })
        saveCalendarEvents(updated)
        updateState { it.copy(calendarEvents = updated, syncError = null) }
        return RepoResult.Success(saved)
    }

    override suspend fun toggleCalendarEventCompleted(eventId: String): RepoResult<Boolean> {
        mutationCounter.incrementAndGet()
        val previous = _state.value.calendarEvents
        val target = previous.firstOrNull { it.id == eventId }
            ?: return RepoResult.Error("Etkinlik bulunamadı.")
        val optimistic = !target.isCompleted
        val updated = previous.map {
            if (it.id == eventId) it.copy(isCompleted = optimistic, updatedAtMillis = System.currentTimeMillis()) else it
        }
        saveCalendarEvents(updated)
        updateState { it.copy(calendarEvents = updated, syncError = null) }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.toggleCalendarEventCompleted(baseUrl, token, eventId)) {
                is RepoResult.Error -> {
                    saveCalendarEvents(previous)
                    updateState { it.copy(calendarEvents = previous, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> {
                    val synced = _state.value.calendarEvents.map {
                        if (it.id == eventId) it.copy(isCompleted = res.data) else it
                    }
                    saveCalendarEvents(synced)
                    updateState { it.copy(calendarEvents = synced) }
                    res
                }
            }
        }
        return RepoResult.Success(optimistic)
    }

    override suspend fun deleteCalendarEvent(eventId: String): RepoResult<Unit> {
        mutationCounter.incrementAndGet()
        val previous = _state.value.calendarEvents
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        val updated = previous.filterNot { it.id == eventId }
        saveCalendarEvents(updated)
        updateState { it.copy(calendarEvents = updated, syncError = null) }

        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.deleteCalendarEvent(baseUrl, token, eventId)) {
                is RepoResult.Error -> {
                    saveCalendarEvents(previous)
                    updateState { it.copy(calendarEvents = previous, syncError = res.message) }
                    res
                }
                is RepoResult.Success -> RepoResult.Success(Unit)
            }
        }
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
            createdAtMillis = createdAt,
            isFavorite = false
        )
        val mergedDoodles = mergeDoodleList(listOf(item) + _state.value.doodles.filterNot { it.id == item.id })
        saveDoodle(item)
        saveDoodles(mergedDoodles)
        prefs.edit().putLong(KEY_LAST_DOODLE_CREATED_AT, createdAt).apply()
        persistDoodleForWidget(item)
        updateState { it.copy(latestDoodle = item, doodles = mergedDoodles, syncError = null) }
        return RepoResult.Success(Unit)
    }

    override suspend fun toggleDoodleFavorite(doodleId: String): RepoResult<Boolean> {
        mutationCounter.incrementAndGet()
        val previous = _state.value.doodles.ifEmpty { listOfNotNull(_state.value.latestDoodle) }
        val target = previous.firstOrNull { it.id == doodleId }
            ?: return RepoResult.Error("Çizim bulunamadı.")
        val optimisticVal = !target.isFavorite
        val updated = previous.map {
            if (it.id == doodleId) it.copy(isFavorite = optimisticVal) else it
        }
        val updatedLatest = updated.firstOrNull()
        saveDoodles(updated)
        updatedLatest?.let { saveDoodle(it) }
        updateState { it.copy(doodles = updated, latestDoodle = updatedLatest, syncError = null) }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isNotBlank() && token.isNotBlank()) {
            return when (val res = d1Client.toggleFavorite(baseUrl, token, "DOODLE", doodleId)) {
                is RepoResult.Error -> {
                    saveDoodles(previous)
                    previous.firstOrNull()?.let { saveDoodle(it) }
                    updateState {
                        it.copy(
                            doodles = previous,
                            latestDoodle = previous.firstOrNull(),
                            syncError = res.message
                        )
                    }
                    res
                }
                is RepoResult.Success -> {
                    val synced = _state.value.doodles.map {
                        if (it.id == doodleId) it.copy(isFavorite = res.data) else it
                    }
                    val syncedLatest = synced.firstOrNull()
                    saveDoodles(synced)
                    syncedLatest?.let { saveDoodle(it) }
                    updateState { it.copy(doodles = synced, latestDoodle = syncedLatest) }
                    res
                }
            }
        }
        return RepoResult.Success(optimisticVal)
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
            createdAtMillis = now,
            isFavorite = false
        )
        val mergedDoodles = mergeDoodleList(listOf(item) + _state.value.doodles)
        saveDoodle(item)
        saveDoodles(mergedDoodles)
        prefs.edit().putLong(KEY_LAST_DOODLE_CREATED_AT, now).apply()
        persistDoodleForWidget(item)
        updateState { it.copy(latestDoodle = item, doodles = mergedDoodles) }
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

    override fun updateHomeCustomization(config: HomeCustomization) {
        val sanitized = config.copy(
            sectionOrder = config.normalizedOrder,
            customMotto = HomeCustomizationPolicy.sanitizeMotto(config.customMotto)
        )
        prefs.edit()
            .putString(KEY_HOME_CUSTOMIZATION, HomeCustomizationPolicy.serialize(sanitized))
            .apply()
        updateState { it.copy(homeCustomization = sanitized) }
    }

    override fun resetHomeCustomization() {
        val defaults = HomeCustomization()
        prefs.edit().remove(KEY_HOME_CUSTOMIZATION).apply()
        updateState { it.copy(homeCustomization = defaults) }
    }

    override fun updateCalendarCustomization(config: CalendarCustomization) {
        val sanitized = config.copy(sectionOrder = config.normalizedOrder)
        prefs.edit()
            .putString(KEY_CALENDAR_CUSTOMIZATION, CalendarCustomizationPolicy.serialize(sanitized))
            .apply()
        updateState { it.copy(calendarCustomization = sanitized) }
    }

    override fun resetCalendarCustomization() {
        val defaults = CalendarCustomization()
        prefs.edit().remove(KEY_CALENDAR_CUSTOMIZATION).apply()
        updateState { it.copy(calendarCustomization = defaults) }
    }

    override suspend fun syncTouchPresence(isHolding: Boolean, x: Float, y: Float): RepoResult<TouchSyncState> {
        val cx = x.coerceIn(0f, 1f)
        val cy = y.coerceIn(0f, 1f)
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isBlank() || token.isBlank()) {
            val partnerHolding = _state.value.partnerTouchHolding
            val matched = TouchSyncPolicy.areCursorsTouching(
                myHolding = isHolding,
                myX = cx,
                myY = cy,
                partnerHolding = partnerHolding,
                partnerX = 0.5f,
                partnerY = 0.5f
            )
            return RepoResult.Success(
                TouchSyncState(
                    myHolding = isHolding,
                    myHasPosition = true,
                    myX = cx,
                    myY = cy,
                    partnerHolding = partnerHolding,
                    partnerHasPosition = partnerHolding,
                    partnerX = 0.5f,
                    partnerY = 0.5f,
                    bothHolding = isHolding && partnerHolding,
                    isMatched = matched
                )
            )
        }
        return when (val res = d1Client.updateTouchPresence(baseUrl, token, isHolding, cx, cy)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> {
                val d = res.data
                updateState { it.copy(partnerTouchHolding = d.partnerHolding) }
                RepoResult.Success(
                    TouchSyncState(
                        myHolding = d.myHolding,
                        myHasPosition = d.myHasPosition,
                        myX = d.myX,
                        myY = d.myY,
                        partnerHolding = d.partnerHolding,
                        partnerHasPosition = d.partnerHasPosition,
                        partnerX = d.partnerX,
                        partnerY = d.partnerY,
                        bothHolding = d.bothHolding,
                        isMatched = d.isMatched,
                        partnerHoldStartedAtMillis = d.partnerHoldStartedAt
                    )
                )
            }
        }
    }

    override suspend fun pollTouchPresence(): RepoResult<TouchSyncState> {
        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isBlank() || token.isBlank()) {
            val partnerHolding = _state.value.partnerTouchHolding
            return RepoResult.Success(
                TouchSyncState(
                    myHolding = false,
                    myHasPosition = false,
                    partnerHolding = partnerHolding,
                    partnerHasPosition = partnerHolding,
                    bothHolding = false,
                    isMatched = false
                )
            )
        }
        return when (val res = d1Client.fetchTouchPresence(baseUrl, token)) {
            is RepoResult.Error -> res
            is RepoResult.Success -> {
                val d = res.data
                updateState { it.copy(partnerTouchHolding = d.partnerHolding) }
                RepoResult.Success(
                    TouchSyncState(
                        myHolding = d.myHolding,
                        myHasPosition = d.myHasPosition,
                        myX = d.myX,
                        myY = d.myY,
                        partnerHolding = d.partnerHolding,
                        partnerHasPosition = d.partnerHasPosition,
                        partnerX = d.partnerX,
                        partnerY = d.partnerY,
                        bothHolding = d.bothHolding,
                        isMatched = d.isMatched,
                        partnerHoldStartedAtMillis = d.partnerHoldStartedAt
                    )
                )
            }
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

    override suspend fun toggleMealLogged(slot: MealSlot): RepoResult<Unit> {
        val now = System.currentTimeMillis()
        return updateMyCare { log -> log.toggleMeal(slot, now) }
    }

    override suspend fun addSnackIntake(): RepoResult<Unit> {
        val now = System.currentTimeMillis()
        return updateMyCare { log -> log.addSnack(now) }
    }

    override suspend fun removeLastSnackIntake(): RepoResult<Unit> {
        return updateMyCare { log -> log.removeLastSnack() }
    }

    override suspend fun addWaterIntake(): RepoResult<Unit> {
        val now = System.currentTimeMillis()
        return updateMyCare { log -> log.addWater(now) }
    }

    override suspend fun removeLastWaterIntake(): RepoResult<Unit> {
        return updateMyCare { log -> log.removeLastWater() }
    }

    override fun simulatePartnerCare() {
        val todayKey = IkappFormatters.formatDateKey()
        val now = System.currentTimeMillis()
        val current = _state.value.todayCare?.takeIf { it.dateKey == todayKey }
            ?: DailyCareState(dateKey = todayKey)
        val partnerLog = MemberCareLog(
            breakfastAtMillis = now - 4 * 3_600_000L,
            lunchAtMillis = now - 90 * 60_000L,
            snackTimesMillis = listOf(
                now - 3 * 3_600_000L,
                now - 45 * 60_000L
            ),
            waterTimesMillis = listOf(
                now - 5 * 3_600_000L,
                now - 2 * 3_600_000L,
                now - 25 * 60_000L
            )
        )
        val updated = current.copy(partner = partnerLog)
        saveTodayCare(updated)
        updateState { it.copy(todayCare = updated) }
    }

    private suspend fun updateMyCare(transform: (MemberCareLog) -> MemberCareLog): RepoResult<Unit> {
        mutationCounter.incrementAndGet()
        val todayKey = IkappFormatters.formatDateKey()
        val current = _state.value.todayCare?.takeIf { it.dateKey == todayKey }
            ?: DailyCareState(dateKey = todayKey)
        val updatedMy = transform(current.my)
        val optimistic = current.copy(my = updatedMy)
        saveTodayCare(optimistic)
        updateState { it.copy(todayCare = optimistic) }

        val baseUrl = _state.value.apiBaseUrl
        val token = _state.value.currentUser?.deviceToken.orEmpty()
        if (baseUrl.isBlank() || token.isBlank()) {
            return RepoResult.Success(Unit)
        }

        return when (val res = d1Client.saveDailyCare(baseUrl, token, todayKey, updatedMy)) {
            is RepoResult.Error -> {
                updateState { it.copy(syncError = res.message) }
                res
            }
            is RepoResult.Success -> {
                saveTodayCare(res.data)
                updateState { it.copy(todayCare = res.data, syncError = null) }
                RepoResult.Success(Unit)
            }
        }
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
            deviceToken = token,
            avatarBase64 = dto.me.avatarBase64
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
                anniversaryMillis = dto.anniversaryAt,
                partnerConnected = dto.partnerConnected,
                partnerAvatarBase64 = partner.avatarBase64
            ).also { saveCouple(it) }
        } else {
            null
        }
        val incomingRejoin = if (couple != null) {
            dto.pendingRejoinRequest?.let {
                IncomingRejoinRequest(
                    id = it.id,
                    pairCode = it.pairCode.ifBlank { couple.roomCode },
                    displayName = it.displayName,
                    cityName = it.cityName,
                    createdAtMillis = it.createdAt,
                    expiresAtMillis = it.expiresAt
                )
            }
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
        var doodles = _state.value.doodles.ifEmpty { listOfNotNull(_state.value.latestDoodle) }
        var latestDoodle = doodles.firstOrNull()
        val lastDoodleTs = prefs.getLong(KEY_LAST_DOODLE_CREATED_AT, 0L)
        val metaDoodle = dto.latestDoodleMeta
        val hasMissingFavDoodle = dto.favoriteDoodleIds.any { favId -> doodles.none { it.id == favId } }
        val shouldFetchDoodles = couple != null && baseUrl.isNotBlank() && (
            (metaDoodle != null && (metaDoodle.createdAt > lastDoodleTs || doodles.isEmpty())) ||
                hasMissingFavDoodle
            )
        if (shouldFetchDoodles) {
            when (val doodlesRes = d1Client.fetchDoodles(baseUrl, token)) {
                is RepoResult.Success -> {
                    doodles = doodlesRes.data.map { d ->
                        DoodleItem(
                            id = d.id,
                            senderName = d.senderName,
                            isMine = d.isMine,
                            imageBase64 = d.imageBase64,
                            note = d.note,
                            createdAtMillis = d.createdAt,
                            isFavorite = d.isFavorite || dto.favoriteDoodleIds.contains(d.id)
                        )
                    }.sortedByDescending { it.createdAtMillis }
                    latestDoodle = doodles.firstOrNull()
                    saveDoodles(doodles)
                    latestDoodle?.let {
                        saveDoodle(it)
                        prefs.edit().putLong(KEY_LAST_DOODLE_CREATED_AT, it.createdAtMillis).apply()
                        persistDoodleForWidget(it)
                    }
                }
                is RepoResult.Error -> Unit
            }
        } else if (couple != null && doodles.isNotEmpty()) {
            val syncedDoodles = doodles.map { d ->
                d.copy(isFavorite = dto.favoriteDoodleIds.contains(d.id))
            }
            if (syncedDoodles != doodles) {
                doodles = syncedDoodles
                latestDoodle = doodles.firstOrNull()
                saveDoodles(doodles)
                latestDoodle?.let { saveDoodle(it) }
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
        val todayCare = if (couple != null) {
            (dto.todayCare ?: loadTodayCare()).also { saveTodayCare(it) }
        } else {
            null
        }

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
            val activeTouch = if (dto.partnerTouchHolding && dto.partnerTouchStartedAt > 0L) {
                D1PulseTouchDto(
                    senderName = couple.partnerName,
                    holdStartedAt = dto.partnerTouchStartedAt,
                    updatedAt = now,
                    isMine = false
                )
            } else null
            WidgetSyncHelper.processPulseNotifications(
                context = context,
                pulse = D1PulseDto(
                    serverTime = now,
                    latestNudge = incomingNudgeDto,
                    latestDoodle = metaDoodle,
                    latestPhoto = newestPhoto,
                    latestVoice = newestVoice,
                    latestCustomQuestion = newestCustomQ,
                    activeTouch = activeTouch,
                    pendingRejoinRequest = dto.pendingRejoinRequest
                )
            )
        }

        WidgetSyncHelper.schedulePeriodicSync(context)
        if (couple != null && baseUrl.isNotBlank()) {
            PartnerLiveSyncService.startIfEligible(context)
        }

        saveEvents(dto.countdowns)
        saveCalendarEvents(dto.calendarEvents)
        saveHistory(history)
        prefs.edit()
            .putLong(KEY_LAST_SYNCED_AT, now)
            .putInt(KEY_TODAY_NUDGE_COUNT, dto.todayNudgeCount)
            .putString(KEY_TODAY_DATE_KEY, todayState.dateKey)
            .apply()

        if (couple != null) {
            clearPendingRejoinRequest()
        }

        updateState {
            it.copy(
                hasSeenOnboarding = true,
                isSyncing = false,
                syncError = null,
                lastSyncedAtMillis = now,
                currentUser = user,
                couple = couple,
                activePairingCode = pairingCode,
                pendingRejoinRequest = if (couple != null) null else it.pendingRejoinRequest,
                incomingRejoinRequest = incomingRejoin,
                countdownEvents = dto.countdowns,
                calendarEvents = if (couple != null) dto.calendarEvents else emptyList(),
                todayQuestion = if (couple != null) todayState else null,
                questionHistory = history,
                customQuestions = if (couple != null) customQuestions else emptyList(),
                todayCare = todayCare,
                latestDoodle = if (couple != null) latestDoodle else null,
                doodles = if (couple != null) doodles else emptyList(),
                latestNudge = if (couple != null) latestNudge else null,
                todayNudgeCount = dto.todayNudgeCount,
                dailyPhotos = if (couple != null) photos else emptyList(),
                voiceNotes = if (couple != null) voiceNotes else emptyList(),
                incomingNudgeEvent = incomingAlert,
                partnerTouchHolding = couple != null && dto.partnerTouchHolding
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
        val calendarEvents = ensureInitialCalendarEvents(user.displayName)
        val history = ensureInitialHistory()
        val todayState = loadTodayQuestionState()

        updateState {
            it.copy(
                hasSeenOnboarding = true,
                currentUser = user,
                couple = couple,
                activePairingCode = null,
                countdownEvents = events,
                calendarEvents = calendarEvents,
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
            put("avatarBase64", user.avatarBase64 ?: JSONObject.NULL)
        }
        prefs.edit().putString(KEY_USER, obj.toString()).apply()
    }

    private fun loadUser(): UserProfile? {
        val raw = prefs.getString(KEY_USER, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val moodName = obj.optString("mood", MoodType.HAPPY.name)
            val avatar = if (obj.has("avatarBase64") && !obj.isNull("avatarBase64")) {
                obj.optString("avatarBase64").takeIf { it.isNotBlank() }
            } else null
            UserProfile(
                id = obj.getString("id"),
                displayName = obj.getString("displayName"),
                city = CityPresets.findByName(obj.optString("city", "İstanbul")),
                mood = MoodType.entries.firstOrNull { it.name == moodName } ?: MoodType.HAPPY,
                batteryLevel = obj.optInt("battery", 82),
                deviceToken = obj.optString("deviceToken", ""),
                avatarBase64 = avatar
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
            put("partnerConnected", couple.partnerConnected)
            put("partnerAvatarBase64", couple.partnerAvatarBase64 ?: JSONObject.NULL)
            couple.anniversaryMillis?.let { put("anniversaryMillis", it) }
        }
        prefs.edit().putString(KEY_COUPLE, obj.toString()).apply()
    }

    private fun loadCouple(): CoupleInfo? {
        val raw = prefs.getString(KEY_COUPLE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val moodName = obj.optString("partnerMood", MoodType.MISSING_YOU.name)
            val partnerAvatar = if (obj.has("partnerAvatarBase64") && !obj.isNull("partnerAvatarBase64")) {
                obj.optString("partnerAvatarBase64").takeIf { it.isNotBlank() }
            } else null
            CoupleInfo(
                coupleId = obj.getString("coupleId"),
                roomCode = obj.optString("roomCode", "------"),
                partnerId = obj.getString("partnerId"),
                partnerName = obj.getString("partnerName"),
                partnerCity = CityPresets.findByName(obj.optString("partnerCity", "Berlin")),
                partnerMood = MoodType.entries.firstOrNull { it.name == moodName } ?: MoodType.MISSING_YOU,
                partnerBattery = obj.optInt("partnerBattery", 64),
                pairedAtMillis = obj.getLong("pairedAtMillis"),
                anniversaryMillis = if (obj.has("anniversaryMillis")) obj.getLong("anniversaryMillis") else null,
                partnerConnected = obj.optBoolean("partnerConnected", true),
                partnerAvatarBase64 = partnerAvatar
            )
        }.getOrNull()
    }

    private fun savePendingRejoinRequest(req: PendingRejoinRequest) {
        val obj = JSONObject().apply {
            put("requestId", req.requestId)
            put("requesterToken", req.requesterToken)
            put("pairCode", req.pairCode)
            put("expiresAtMillis", req.expiresAtMillis)
        }
        prefs.edit().putString(KEY_PENDING_REJOIN_REQUEST, obj.toString()).apply()
    }

    private fun loadPendingRejoinRequest(): PendingRejoinRequest? {
        val raw = prefs.getString(KEY_PENDING_REJOIN_REQUEST, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val req = PendingRejoinRequest(
                requestId = obj.getString("requestId"),
                requesterToken = obj.getString("requesterToken"),
                pairCode = obj.getString("pairCode"),
                expiresAtMillis = obj.getLong("expiresAtMillis")
            )
            if (req.expiresAtMillis < System.currentTimeMillis()) {
                clearPendingRejoinRequest()
                null
            } else {
                req
            }
        }.getOrNull()
    }

    private fun clearPendingRejoinRequest() {
        prefs.edit().remove(KEY_PENDING_REJOIN_REQUEST).apply()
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
                if (e.endAtMillis != null && e.endAtMillis > e.targetAtMillis) {
                    put("endAtMillis", e.endAtMillis)
                }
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
                            endAtMillis = if (obj.has("endAtMillis") && !obj.isNull("endAtMillis")) {
                                obj.optLong("endAtMillis").takeIf { it > 0L }
                            } else null,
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

    private fun mergeDoodleList(raw: List<DoodleItem>): List<DoodleItem> {
        val sorted = raw.distinctBy { it.id }.sortedByDescending { it.createdAtMillis }
        val recent = sorted.take(10)
        val extraFavs = sorted.drop(10).filter { it.isFavorite }
        return (recent + extraFavs).take(24)
    }

    private fun saveDoodle(item: DoodleItem) {
        val obj = JSONObject().apply {
            put("id", item.id)
            put("senderName", item.senderName)
            put("isMine", item.isMine)
            put("imageBase64", item.imageBase64)
            put("note", item.note)
            put("createdAtMillis", item.createdAtMillis)
            put("isFavorite", item.isFavorite)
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
                createdAtMillis = o.optLong("createdAtMillis", 0L),
                isFavorite = o.optBoolean("isFavorite", false)
            )
        }.getOrNull()
    }

    private fun saveDoodles(items: List<DoodleItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("senderName", item.senderName)
                put("isMine", item.isMine)
                put("imageBase64", item.imageBase64)
                put("note", item.note)
                put("createdAtMillis", item.createdAtMillis)
                put("isFavorite", item.isFavorite)
            })
        }
        prefs.edit().putString(KEY_DOODLES, arr.toString()).apply()
    }

    private fun loadDoodles(): List<DoodleItem> {
        val raw = prefs.getString(KEY_DOODLES, null)
        if (raw.isNullOrBlank()) return listOfNotNull(loadDoodle())
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DoodleItem(
                            id = o.getString("id"),
                            senderName = o.optString("senderName", "Eşin"),
                            isMine = o.optBoolean("isMine", false),
                            imageBase64 = o.getString("imageBase64"),
                            note = o.optString("note", ""),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            isFavorite = o.optBoolean("isFavorite", false)
                        )
                    )
                }
            }
        }.getOrDefault(listOfNotNull(loadDoodle()))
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

    private fun saveCalendarEvents(events: List<CalendarEventItem>) {
        val arr = JSONArray()
        events.forEach { e -> arr.put(D1JsonParser.calendarEventToJson(e)) }
        prefs.edit().putString(KEY_CALENDAR_EVENTS, arr.toString()).apply()
    }

    private fun loadCalendarEvents(): List<CalendarEventItem> {
        val raw = prefs.getString(KEY_CALENDAR_EVENTS, null) ?: return emptyList()
        return runCatching {
            D1JsonParser.parseCalendarEvents(JSONArray(raw))
                .sortedWith(compareBy<CalendarEventItem> { it.startDateKey }.thenBy { it.startTimeMinutes ?: -1 })
        }.getOrDefault(emptyList())
    }

    private fun ensureInitialCalendarEvents(myName: String): List<CalendarEventItem> {
        val existing = loadCalendarEvents()
        if (existing.isNotEmpty()) return existing
        val todayKey = CalendarPolicy.dateKeyFromMillis(System.currentTimeMillis())
        val now = System.currentTimeMillis()
        val samples = listOf(
            CalendarEventItem(
                id = UUID.randomUUID().toString(),
                title = "Film Gecesi & Görüntülü Sohbet",
                description = "Birlikte izleyeceğimiz filmi seçip aynı anda başlatıyoruz.",
                location = "Görüntülü Arama",
                startDateKey = CalendarPolicy.addDays(todayKey, 2),
                endDateKey = CalendarPolicy.addDays(todayKey, 2),
                startTimeMinutes = 21 * 60,
                endTimeMinutes = 23 * 60,
                isAllDay = false,
                category = CalendarCategory.DATE_PLAN,
                ownerScope = CalendarOwnerScope.BOTH,
                availability = CalendarAvailability.FREE,
                recurrence = CalendarRecurrence.WEEKLY,
                createdByName = myName,
                isCreatedByMe = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            CalendarEventItem(
                id = UUID.randomUUID().toString(),
                title = "Vize Sınav Haftası",
                description = "Mesajlara biraz geç dönebilirim.",
                location = "Kampüs",
                startDateKey = CalendarPolicy.addDays(todayKey, 5),
                endDateKey = CalendarPolicy.addDays(todayKey, 7),
                isAllDay = true,
                category = CalendarCategory.EXAM,
                ownerScope = CalendarOwnerScope.ME,
                availability = CalendarAvailability.BUSY,
                recurrence = CalendarRecurrence.NONE,
                createdByName = myName,
                isCreatedByMe = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            CalendarEventItem(
                id = UUID.randomUUID().toString(),
                title = "Hafta Sonu İzin & Buluşma",
                description = "Birlikte kahvaltı ve sahil yürüyüşü planı.",
                location = "İstanbul",
                startDateKey = CalendarPolicy.addDays(todayKey, 12),
                endDateKey = CalendarPolicy.addDays(todayKey, 14),
                isAllDay = true,
                category = CalendarCategory.MEETING,
                ownerScope = CalendarOwnerScope.BOTH,
                availability = CalendarAvailability.FREE,
                recurrence = CalendarRecurrence.NONE,
                createdByName = myName,
                isCreatedByMe = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            CalendarEventItem(
                id = UUID.randomUUID().toString(),
                title = "Ay Dönümü Kutlaması",
                description = "Her ay küçük bir mektup yazalım.",
                startDateKey = CalendarPolicy.addDays(todayKey, 20),
                endDateKey = CalendarPolicy.addDays(todayKey, 20),
                isAllDay = true,
                category = CalendarCategory.SPECIAL,
                ownerScope = CalendarOwnerScope.BOTH,
                availability = CalendarAvailability.FREE,
                recurrence = CalendarRecurrence.MONTHLY,
                createdByName = myName,
                isCreatedByMe = true,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        saveCalendarEvents(samples)
        return samples
    }

    private fun saveTodayCare(care: DailyCareState) {
        val obj = JSONObject().apply {
            put("dateKey", care.dateKey)
            put("my", D1JsonParser.memberCareToJson(care.dateKey, care.my))
            put("partner", D1JsonParser.memberCareToJson(care.dateKey, care.partner))
        }
        prefs.edit().putString(KEY_TODAY_CARE, obj.toString()).apply()
    }

    private fun loadTodayCare(): DailyCareState {
        val todayKey = IkappFormatters.formatDateKey()
        val raw = prefs.getString(KEY_TODAY_CARE, null) ?: return DailyCareState(dateKey = todayKey)
        return runCatching {
            val parsed = D1JsonParser.parseDailyCare(JSONObject(raw))
            if (parsed != null && parsed.dateKey == todayKey) parsed else DailyCareState(dateKey = todayKey)
        }.getOrDefault(DailyCareState(dateKey = todayKey))
    }

    companion object {
        private const val PREFS_NAME = "ikapp_state"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_API_BASE_URL = "d1_api_base_url"
        private const val KEY_LAST_SYNCED_AT = "d1_last_synced_at"
        private const val KEY_USER = "user_json"
        private const val KEY_COUPLE = "couple_json"
        private const val KEY_PAIRING_CODE = "pairing_code_json"
        private const val KEY_PENDING_REJOIN_REQUEST = "pending_rejoin_request_json"
        private const val KEY_EVENTS = "events_json"
        private const val KEY_CALENDAR_EVENTS = "calendar_events_json"
        private const val KEY_HISTORY = "history_json"
        private const val KEY_TODAY_DATE_KEY = "today_date_key"
        private const val KEY_TODAY_MY_ANSWER = "today_my_answer"
        private const val KEY_TODAY_PARTNER_ANSWER = "today_partner_answer"
        private const val KEY_TODAY_CARE = "today_care_json"
        private const val KEY_DOODLE = "p2_doodle_json"
        private const val KEY_DOODLES = "p2_doodles_json"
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
        private const val KEY_HOME_CUSTOMIZATION = "home_customization_v1"
        private const val KEY_CALENDAR_CUSTOMIZATION = "calendar_customization_v1"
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
