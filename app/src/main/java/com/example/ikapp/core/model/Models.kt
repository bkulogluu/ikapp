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
    val deviceToken: String = ""
)

enum class MoodType(val label: String, val emoji: String) {
    HAPPY("Mutlu", "😊"),
    MISSING_YOU("Seni özledim", "🥺"),
    IN_LOVE("Çok aşık", "🥰"),
    TIRED("Yorgun", "😴"),
    EXCITED("Heyecanlı", "✨"),
    CALM("Huzurlu", "🌸")
}

data class PairingCodeInfo(
    val code: String,
    val expiresAtMillis: Long,
    val isUsed: Boolean = false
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
    val anniversaryMillis: Long? = null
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
    val createdAtMillis: Long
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

enum class CompanionType(val label: String, val emoji: String, val actionLabel: String) {
    PLANT("Bitki", "🌱", "Sula"),
    CAT("Kedi", "🐱", "Besle")
}

data class CoupleCompanionState(
    val companionType: CompanionType = CompanionType.PLANT,
    val name: String = "Minik Filiz",
    val streakDays: Int = 1,
    val bestStreak: Int = 1,
    val carePoints: Int = 10,
    val stage: Int = 1,
    val health: Int = 100,
    val caredByMeToday: Boolean = false,
    val caredByPartnerToday: Boolean = false,
    val lastInteractionAtMillis: Long = 0L
)

enum class BucketCategory(val label: String, val emoji: String) {
    MEETING("Buluşunca", "📍"),
    WATCH("Film & Dizi", "🎬"),
    FOOD("Yemek & Kafe", "☕"),
    DREAM("Hayaller", "✨")
}

data class BucketListItem(
    val id: String,
    val title: String,
    val category: BucketCategory,
    val isCompleted: Boolean = false,
    val createdByName: String = "",
    val completedByName: String? = null,
    val createdAtMillis: Long = 0L,
    val completedAtMillis: Long? = null
)

data class TimeCapsuleItem(
    val id: String,
    val senderName: String,
    val isMine: Boolean,
    val title: String,
    val moodEmoji: String = "💌",
    val unlockAtMillis: Long,
    val createdAtMillis: Long,
    val isUnlocked: Boolean,
    val openedBody: String? = null
)

data class QuizPackResult(
    val packId: String,
    val myAnswers: List<Int>?,
    val partnerHasSubmitted: Boolean,
    val partnerAnswers: List<Int>?
) {
    val isUnlocked: Boolean get() = myAnswers != null && partnerHasSubmitted && partnerAnswers != null
}

data class IkappUiState(
    val hasSeenOnboarding: Boolean = false,
    val apiBaseUrl: String = "",
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val syncError: String? = null,
    val currentUser: UserProfile? = null,
    val couple: CoupleInfo? = null,
    val activePairingCode: PairingCodeInfo? = null,
    val countdownEvents: List<CountdownEvent> = emptyList(),
    val todayQuestion: DailyQuestionState? = null,
    val questionHistory: List<DailyQuestionHistoryItem> = emptyList(),
    val customQuestions: List<CustomQuestionItem> = emptyList(),
    val companion: CoupleCompanionState? = null,
    val bucketItems: List<BucketListItem> = emptyList(),
    val timeCapsules: List<TimeCapsuleItem> = emptyList(),
    val quizResults: List<QuizPackResult> = emptyList(),
    val latestDoodle: DoodleItem? = null,
    val latestNudge: NudgeItem? = null,
    val todayNudgeCount: Int = 0,
    val lastSentNudgeAtMillis: Long = 0L,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val nudgeCooldownSeconds: Int = 15,
    val liveSyncEnabled: Boolean = true,
    val dailyPhotos: List<DailyPhotoItem> = emptyList(),
    val voiceNotes: List<VoiceNoteItem> = emptyList(),
    val incomingNudgeEvent: NudgeItem? = null,
    val securitySettings: SecuritySettings = SecuritySettings(),
    val isLocked: Boolean = false
) {
    val isRemoteMode: Boolean get() = apiBaseUrl.isNotBlank()
}
