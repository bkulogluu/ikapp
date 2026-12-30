package com.example.ikapp.core.model

data class CityPreset(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
)

object CityPresets {
    val all = listOf(
        CityPreset("İstanbul", "Türkiye", 41.0082, 28.9784, "Europe/Istanbul"),
        CityPreset("Ankara", "Türkiye", 39.9334, 32.8597, "Europe/Istanbul"),
        CityPreset("İzmir", "Türkiye", 38.4237, 27.1428, "Europe/Istanbul"),
        CityPreset("Antalya", "Türkiye", 36.8969, 30.7133, "Europe/Istanbul"),
        CityPreset("Bursa", "Türkiye", 40.1885, 29.0610, "Europe/Istanbul"),
        CityPreset("Berlin", "Almanya", 52.5200, 13.4050, "Europe/Berlin"),
        CityPreset("Münih", "Almanya", 48.1351, 11.5820, "Europe/Berlin"),
        CityPreset("Amsterdam", "Hollanda", 52.3676, 4.9041, "Europe/Amsterdam"),
        CityPreset("Londra", "İngiltere", 51.5072, -0.1276, "Europe/London"),
        CityPreset("Paris", "Fransa", 48.8566, 2.3522, "Europe/Paris"),
        CityPreset("Viyana", "Avusturya", 48.2082, 16.3738, "Europe/Vienna"),
        CityPreset("New York", "ABD", 40.7128, -74.0060, "America/New_York"),
        CityPreset("Toronto", "Kanada", 43.6532, -79.3832, "America/Toronto"),
        CityPreset("Tokyo", "Japonya", 35.6762, 139.6503, "Asia/Tokyo")
    )

    fun findByName(name: String): CityPreset =
        all.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: all.first()
}

data class UserProfile(
    val id: String,
    val displayName: String,
    val city: CityPreset,
    val mood: MoodType = MoodType.HAPPY,
    val batteryLevel: Int = 82,
    val deviceToken: String = "",
    val avatarBase64: String? = null
)

enum class MoodType(val label: String, val emoji: String) {
    HAPPY("Mutlu", "😊"),
    MISSING_YOU("Seni özledim", "🥺"),
    IN_LOVE("Çok aşık", "🥰"),
    EXCITED("Heyecanlı", "🤩"),
    CALM("Huzurlu", "😌"),
    TIRED("Yorgun", "😴"),
    HUG_NEEDED("Sarılasım var", "🫂"),
    PLAYFUL("Şımarık", "😜"),
    GRATEFUL("Minnettar", "🤍"),
    STUDYING("Çalışıyor", "📚"),
    SAD("Üzgün", "😢"),
    SLEEPY("Uykulu", "🌙")
}

data class PairingCodeInfo(
    val code: String,
    val expiresAtMillis: Long,
    val isUsed: Boolean = false
)

data class PendingRejoinRequest(
    val requestId: String,
    val requesterToken: String,
    val pairCode: String,
    val expiresAtMillis: Long
)

data class IncomingRejoinRequest(
    val id: String,
    val pairCode: String,
    val displayName: String,
    val cityName: String,
    val createdAtMillis: Long,
    val expiresAtMillis: Long
)

data class CoupleInfo(
    val coupleId: String,
    val roomCode: String,
    val partnerId: String,
    val partnerName: String,
    val partnerCity: CityPreset,
    val partnerMood: MoodType = MoodType.MISSING_YOU,
    val partnerBattery: Int = 64,
    val pairedAtMillis: Long,
    val anniversaryMillis: Long? = null,
    val partnerConnected: Boolean = true,
    val partnerAvatarBase64: String? = null
)

enum class CountdownEventType(val label: String) {
    MEETING("Buluşma"),
    ANNIVERSARY("Yıl Dönümü"),
    BIRTHDAY("Doğum Günü"),
    CUSTOM("Özel Gün")
}

data class CountdownEvent(
    val id: String,
    val title: String,
    val type: CountdownEventType,
    val targetAtMillis: Long,
    val endAtMillis: Long? = null,
    val isPrimary: Boolean = false,
    val note: String = ""
)

data class DailyQuestionState(
    val questionId: String,
    val dateKey: String,
    val questionText: String,
    val category: String,
    val myAnswer: String?,
    val partnerHasAnswered: Boolean,
    /**
     * KİLİT KURALI: Her iki taraf da cevaplamadan bu alan daima null döner.
     */
    val partnerAnswer: String?
) {
    val isUnlocked: Boolean get() = myAnswer != null && partnerHasAnswered && partnerAnswer != null
}

data class DailyQuestionHistoryItem(
    val questionId: String,
    val dateKey: String,
    val questionText: String,
    val category: String,
    val myAnswer: String,
    val partnerAnswer: String
)

data class SecuritySettings(
    val isLockEnabled: Boolean = false,
    val hasPin: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val isScreenshotBlocked: Boolean = false,
    val autoLockSeconds: Int = 30
)

data class WidgetSnapshot(
    val myName: String,
    val partnerName: String,
    val myCity: String,
    val partnerCity: String,
    val distanceKm: Int,
    val timeDiffLabel: String,
    val primaryEventTitle: String,
    val daysRemaining: Long,
    val isPaired: Boolean,
    val updatedAtMillis: Long
)

data class DoodleItem(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val imageBase64: String,
    val note: String,
    val createdAtMillis: Long,
    val isFavorite: Boolean = false
)

data class NudgeItem(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val message: String,
    val emoji: String,
    val createdAtMillis: Long
)

data class DailyPhotoItem(
    val id: String,
    val dateKey: String,
    val senderName: String,
    val isMine: Boolean,
    val imageBase64: String,
    val caption: String,
    val createdAtMillis: Long,
    val isFavorite: Boolean = false
)

data class VoiceNoteItem(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val title: String,
    val durationSec: Int,
    val unlockAtMillis: Long,
    val createdAtMillis: Long,
    val isUnlocked: Boolean,
    val localAudioBase64: String? = null,
    val isFavorite: Boolean = false
)

data class DoodleWidgetSnapshot(
    val senderName: String,
    val note: String,
    val imageFilePath: String,
    val updatedAtMillis: Long,
    val isPaired: Boolean
)

enum class HapticStrength(
    val label: String,
    val amplitudeLow: Int,
    val amplitudeHigh: Int,
    val durationScale: Float
) {
    LIGHT("Hafif", 100, 145, 0.8f),
    MEDIUM("Orta", 180, 225, 1.0f),
    STRONG("Güçlü", 255, 255, 1.4f)
}

data class CustomQuestionItem(
    val id: String,
    val creatorName: String,
    val isCreatedByMe: Boolean,
    val questionText: String,
    val category: String,
    val createdAtMillis: Long,
    val myAnswer: String?,
    val partnerHasAnswered: Boolean,
    val partnerAnswer: String?
) {
    val isUnlocked: Boolean get() = myAnswer != null && partnerHasAnswered && partnerAnswer != null
}

data class TouchSyncState(
    val myHolding: Boolean = false,
    val myHasPosition: Boolean = false,
    val myX: Float = 0.5f,
    val myY: Float = 0.5f,
    val partnerHolding: Boolean = false,
    val partnerHasPosition: Boolean = false,
    val partnerX: Float = 0.5f,
    val partnerY: Float = 0.5f,
    val bothHolding: Boolean = false,
    val isMatched: Boolean = false,
    val partnerHoldStartedAtMillis: Long = 0L
)

enum class HomeSectionType(
    val title: String,
    val subtitle: String
) {
    DISTANCE_HERO("Mesafe & Durum", "Avatar, kilometre, saat ve ruh hali"),
    NUDGE("Seni Özledim", "Kalp atışı ve özel mesaj gönderme"),
    SECRET_TOUCH("Gizli Dokunuş", "Tam ekran parmak izi buluşma alanı"),
    MEAL_WATER("Yemek & Su", "Öğün ve su saatleri (tıklayıp büyüt)"),
    COUNTDOWN("Akıllı Geri Sayım", "Bir sonraki buluşma sayacı"),
    DAILY_QUESTION("Günün Sorusu", "Kilitli günlük çift sorusu"),
    LATEST_DOODLE("Son Çizim", "Son çizim önizlemesi, not ve favorileme"),
    DAILY_PHOTO("Günün Karesi", "Anlık fotoğraf önizlemesi ve favorileme"),
    MINI_CALENDAR("Mini Takvim", "Kişisel renkli kompakt ortak takvim özeti"),
    QUICK_ACTIONS("Hızlı Erişim", "Çizim, fotoğraf ve sesli not kısayolları")
}

enum class HomeThemePreset(
    val label: String,
    val gradientStartHex: Long,
    val gradientEndHex: Long,
    val accentHex: Long,
    val softHex: Long
) {
    ROMANTIC_CORAL("Mercan Gül", 0xFFEF7479, 0xFFF397A5, 0xFFEF7479, 0xFFFCE2EB),
    LAVENDER_DREAM("Lavanta", 0xFF7B6CF6, 0xFFB084F7, 0xFF7B6CF6, 0xFFEDE7FE),
    PEACH_SUNSET("Gün Batımı", 0xFFF48C64, 0xFFF7B279, 0xFFEC7A52, 0xFFFFECE2),
    MINT_BREEZE("Nane Esintisi", 0xFF39A994, 0xFF6BC7B4, 0xFF2F9A86, 0xFFE2F7F2),
    MIDNIGHT_ROSE("Gece Gülü", 0xFF3F2B4D, 0xFF8E3B63, 0xFF8E3B63, 0xFFF2E4EC)
}

data class HomeCustomization(
    val sectionOrder: List<HomeSectionType> = HomeSectionType.entries,
    val hiddenSections: Set<HomeSectionType> = DEFAULT_HIDDEN_SECTIONS,
    val themePreset: HomeThemePreset = HomeThemePreset.ROMANTIC_CORAL,
    val customMotto: String = "",
    val compactMode: Boolean = false,
    val bentoLayout: Boolean = true,
    val showProfileAvatars: Boolean = true,
    val mergeRecentMoments: Boolean = true,
    val showStatusPillsInHero: Boolean = true
) {
    companion object {
        val DEFAULT_HIDDEN_SECTIONS: Set<HomeSectionType> = setOf(
            HomeSectionType.MINI_CALENDAR,
            HomeSectionType.QUICK_ACTIONS
        )
    }

    val normalizedOrder: List<HomeSectionType>
        get() {
            val distinct = sectionOrder.distinct()
            val missing = HomeSectionType.entries.filterNot { distinct.contains(it) }
            return distinct + missing
        }

    val visibleSections: List<HomeSectionType>
        get() = normalizedOrder
            .filterNot { hiddenSections.contains(it) }
            .ifEmpty { listOf(HomeSectionType.DISTANCE_HERO) }
}

enum class CalendarCategory(
    val label: String,
    val emoji: String,
    val colorHex: Long,
    val softHex: Long
) {
    MEETING("Buluşma", "✈️", 0xFFEF7479, 0xFFFFE5E7),
    DATE_PLAN("Plan", "💕", 0xFFD94F8A, 0xFFFCE3EE),
    EXAM("Sınav", "📚", 0xFF7B6CF6, 0xFFEDE7FE),
    WORK("İş / Okul", "💼", 0xFF3E7BFA, 0xFFE3ECFF),
    HOLIDAY("Tatil / İzin", "🌴", 0xFF2F9A86, 0xFFDDF3EA),
    SPECIAL("Özel Gün", "🎂", 0xFFD68A2E, 0xFFFFF0D4),
    REMINDER("Hatırlatma", "🔔", 0xFF6E6478, 0xFFF1ECF4)
}

enum class CalendarOwnerScope(val label: String) {
    BOTH("İkimiz"),
    ME("Ben"),
    PARTNER("Eşin")
}

enum class CalendarAvailability(val label: String, val emoji: String) {
    FREE("Müsait", "🟢"),
    BUSY("Yoğun", "🔴"),
    TENTATIVE("Esnek", "🟡")
}

enum class CalendarRecurrence(val label: String) {
    NONE("Tek seferlik"),
    WEEKLY("Her hafta"),
    MONTHLY("Her ay"),
    YEARLY("Her yıl")
}

data class CalendarEventItem(
    val id: String,
    val title: String,
    val description: String = "",
    val location: String = "",
    val startDateKey: String,
    val endDateKey: String,
    val startTimeMinutes: Int? = null,
    val endTimeMinutes: Int? = null,
    val isAllDay: Boolean = true,
    val category: CalendarCategory = CalendarCategory.DATE_PLAN,
    val ownerScope: CalendarOwnerScope = CalendarOwnerScope.BOTH,
    val availability: CalendarAvailability = CalendarAvailability.FREE,
    val recurrence: CalendarRecurrence = CalendarRecurrence.NONE,
    val isCompleted: Boolean = false,
    val createdByName: String = "",
    val isCreatedByMe: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

enum class CalendarPersonalColor(
    val label: String,
    val colorHex: Long,
    val softHex: Long
) {
    CORAL("Mercan", 0xFFEF7479, 0xFFFFE5E7),
    LAVENDER("Lavanta", 0xFF6E7BF2, 0xFFEAEBFF),
    MINT("Nane", 0xFF2FA48B, 0xFFDDF4EE),
    SKY("Gökyüzü", 0xFF3B82F6, 0xFFE1EEFF),
    ROSE("Gül", 0xFFD94F8A, 0xFFFCE3EE),
    AMBER("Bal", 0xFFD98A2B, 0xFFFFF0D6),
    PLUM("Mürdüm", 0xFF8B5CF6, 0xFFEDE7FE)
}

enum class CalendarSectionType(
    val title: String,
    val subtitle: String
) {
    COLOR_LEGEND("Kişisel Renkler", "Ben, eşim ve ortak renk filtresi"),
    CALENDAR_GRID("Takvim", "Kompakt takvim (tıklayıp tam ekran büyüt)"),
    DAY_PLANS("Günün Planları", "Seçili günün sade plan listesi"),
    UPCOMING("Yaklaşanlar", "Önümüzdeki en yakın planlar")
}

data class CalendarCustomization(
    val sectionOrder: List<CalendarSectionType> = CalendarSectionType.entries,
    val hiddenSections: Set<CalendarSectionType> = emptySet(),
    val myColor: CalendarPersonalColor = CalendarPersonalColor.CORAL,
    val partnerColor: CalendarPersonalColor = CalendarPersonalColor.LAVENDER,
    val sharedColor: CalendarPersonalColor = CalendarPersonalColor.MINT,
    val showCountdowns: Boolean = true,
    val compactMode: Boolean = false
) {
    val normalizedOrder: List<CalendarSectionType>
        get() {
            val distinct = sectionOrder.distinct()
            val missing = CalendarSectionType.entries.filterNot { distinct.contains(it) }
            return distinct + missing
        }

    val visibleSections: List<CalendarSectionType>
        get() = normalizedOrder
            .filterNot { hiddenSections.contains(it) }
            .ifEmpty { listOf(CalendarSectionType.CALENDAR_GRID) }
}

enum class MealSlot(val label: String, val emoji: String) {
    BREAKFAST("Kahvaltı", "🍳"),
    LUNCH("Öğle", "🍽️"),
    DINNER("Akşam", "🌙")
}

data class MemberCareLog(
    val breakfastAtMillis: Long? = null,
    val lunchAtMillis: Long? = null,
    val dinnerAtMillis: Long? = null,
    val snackTimesMillis: List<Long> = emptyList(),
    val waterTimesMillis: List<Long> = emptyList()
) {
    val eatenMealCount: Int
        get() = listOfNotNull(breakfastAtMillis, lunchAtMillis, dinnerAtMillis).size
    val snackCount: Int get() = snackTimesMillis.size
    val lastSnackAtMillis: Long? get() = snackTimesMillis.maxOrNull()
    val waterCount: Int get() = waterTimesMillis.size
    val lastWaterAtMillis: Long? get() = waterTimesMillis.maxOrNull()

    fun mealTime(slot: MealSlot): Long? = when (slot) {
        MealSlot.BREAKFAST -> breakfastAtMillis
        MealSlot.LUNCH -> lunchAtMillis
        MealSlot.DINNER -> dinnerAtMillis
    }

    fun withMealTime(slot: MealSlot, timeMillis: Long?): MemberCareLog = when (slot) {
        MealSlot.BREAKFAST -> copy(breakfastAtMillis = timeMillis)
        MealSlot.LUNCH -> copy(lunchAtMillis = timeMillis)
        MealSlot.DINNER -> copy(dinnerAtMillis = timeMillis)
    }

    fun toggleMeal(slot: MealSlot, nowMillis: Long): MemberCareLog {
        return if (mealTime(slot) != null) withMealTime(slot, null) else withMealTime(slot, nowMillis)
    }

    fun addSnack(nowMillis: Long): MemberCareLog {
        val updated = (snackTimesMillis + nowMillis).sorted().takeLast(24)
        return copy(snackTimesMillis = updated)
    }

    fun removeLastSnack(): MemberCareLog {
        if (snackTimesMillis.isEmpty()) return this
        return copy(snackTimesMillis = snackTimesMillis.dropLast(1))
    }

    fun addWater(nowMillis: Long): MemberCareLog {
        val updated = (waterTimesMillis + nowMillis).sorted().takeLast(24)
        return copy(waterTimesMillis = updated)
    }

    fun removeLastWater(): MemberCareLog {
        if (waterTimesMillis.isEmpty()) return this
        return copy(waterTimesMillis = waterTimesMillis.dropLast(1))
    }
}

data class DailyCareState(
    val dateKey: String,
    val my: MemberCareLog = MemberCareLog(),
    val partner: MemberCareLog = MemberCareLog()
)

data class IkappUiState(
    val hasSeenOnboarding: Boolean = false,
    val apiBaseUrl: String = "",
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val syncError: String? = null,
    val currentUser: UserProfile? = null,
    val couple: CoupleInfo? = null,
    val activePairingCode: PairingCodeInfo? = null,
    val pendingRejoinRequest: PendingRejoinRequest? = null,
    val incomingRejoinRequest: IncomingRejoinRequest? = null,
    val countdownEvents: List<CountdownEvent> = emptyList(),
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val calendarCustomization: CalendarCustomization = CalendarCustomization(),
    val todayQuestion: DailyQuestionState? = null,
    val questionHistory: List<DailyQuestionHistoryItem> = emptyList(),
    val customQuestions: List<CustomQuestionItem> = emptyList(),
    val todayCare: DailyCareState? = null,
    val latestDoodle: DoodleItem? = null,
    val doodles: List<DoodleItem> = emptyList(),
    val latestNudge: NudgeItem? = null,
    val todayNudgeCount: Int = 0,
    val lastSentNudgeAtMillis: Long = 0L,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val nudgeCooldownSeconds: Int = 15,
    val liveSyncEnabled: Boolean = true,
    val dailyPhotos: List<DailyPhotoItem> = emptyList(),
    val voiceNotes: List<VoiceNoteItem> = emptyList(),
    val incomingNudgeEvent: NudgeItem? = null,
    val partnerTouchHolding: Boolean = false,
    val homeCustomization: HomeCustomization = HomeCustomization(),
    val securitySettings: SecuritySettings = SecuritySettings(),
    val isLocked: Boolean = false
) {
    val isRemoteMode: Boolean get() = apiBaseUrl.isNotBlank()
}
