package com.example.ikapp.core.data

import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.model.DoodleItem
import com.example.ikapp.core.model.HomeCustomization
import com.example.ikapp.core.model.HomeSectionType
import com.example.ikapp.core.model.HomeThemePreset
import java.util.Calendar

/**
 * "Seni Özledim" / Düşünüyorum butonu bekleme süresi politikası.
 */
object NudgeCooldownPolicy {
    const val DEFAULT_COOLDOWN_MS = 15_000L

    fun remainingCooldownSeconds(
        lastSentMillis: Long,
        nowMillis: Long,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS
    ): Int {
        if (lastSentMillis <= 0L) return 0
        val elapsed = nowMillis - lastSentMillis
        if (elapsed >= cooldownMs) return 0
        return ((cooldownMs - elapsed + 999L) / 1000L).toInt().coerceAtLeast(1)
    }
}

/**
 * Zaman ayarlı sesli not kilit politikası.
 * Sunucudaki /voice-notes/:id/audio kontrolünün istemci/test karşılığı.
 */
object VoiceNoteLockPolicy {

    fun isUnlocked(
        isMine: Boolean,
        unlockAtMillis: Long,
        nowMillis: Long
    ): Boolean {
        return isMine || nowMillis >= unlockAtMillis
    }

    fun remainingLockLabel(unlockAtMillis: Long, nowMillis: Long): String {
        val diff = unlockAtMillis - nowMillis
        if (diff <= 0L) return "Açıldı"
        val totalMinutes = (diff + 59_999L) / 60_000L
        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes % (60L * 24L)) / 60L
        val minutes = totalMinutes % 60L
        return when {
            days > 0L -> "$days gün $hours sa sonra açılacak"
            hours > 0L && minutes > 0L -> "$hours sa $minutes dk sonra açılacak"
            hours > 0L -> "$hours sa sonra açılacak"
            else -> "${minutes.coerceAtLeast(1L)} dk sonra açılacak"
        }
    }

    fun nextOccurrenceMillis(
        targetHour: Int,
        targetMinute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
            set(Calendar.MINUTE, targetMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}

/**
 * Arka plan ve ön plan bildirim tekilleştirme & adaptif yoklama politikası.
 */
object PartnerNotificationPolicy {

    fun shouldNotifyById(
        baselineReady: Boolean,
        isMine: Boolean,
        itemId: String?,
        lastNotifiedId: String?
    ): Boolean {
        return baselineReady && !isMine && !itemId.isNullOrBlank() && itemId != lastNotifiedId
    }

    fun shouldNotifyByTimestamp(
        baselineReady: Boolean,
        isMine: Boolean,
        createdAt: Long,
        lastNotifiedTs: Long
    ): Boolean {
        return baselineReady && !isMine && createdAt > 0L && createdAt > lastNotifiedTs
    }

    fun uniqueNotificationId(prefix: String, itemId: String): Int {
        return 4000 + ((("$prefix:$itemId").hashCode() and 0x7fffffff) % 45000)
    }

    fun pollIntervalMillis(isScreenInteractive: Boolean): Long {
        return if (isScreenInteractive) 4_000L else 8_000L
    }
}

/**
 * Eş zamanlı basılı tutma (Birlikte Dokun) kira süresi, imleç algı dairesi ve eşleşme politikası.
 */
object TouchSyncPolicy {
    const val HOLD_LEASE_MS = 4_500L
    const val ACTIVE_HOLD_HEARTBEAT_MS = 250L
    const val IDLE_POLL_MS = 650L
    const val HOLD_VIBRATION_DELAY_MS = 110L
    const val CURSOR_SENSOR_RADIUS = 0.11f
    const val CURSOR_MATCH_DISTANCE = CURSOR_SENSOR_RADIUS * 2f
    const val CURSOR_BADGE_RATIO = 0.145f

    /**
     * Titreşim yalnızca parmak belirli bir süre basılı tutuluyorken ve sensörler çakışıyorken aktif olur.
     * Kısa tıklamalar sensörü konumlandırıp görsel olarak aktif eder ancak titretmez.
     */
    fun shouldVibrateOnTouch(
        isHoldingLongEnough: Boolean,
        isSensorOverlapping: Boolean
    ): Boolean = isHoldingLongEnough && isSensorOverlapping

    /**
     * Mevcut genişlik ve yükseklik sınırları içine sığan en büyük 1:1 kare kenar uzunluğunu hesaplar.
     */
    fun computeAutoSquareSide(availableWidth: Float, availableHeight: Float): Float {
        if (availableWidth <= 0f || availableHeight <= 0f) return 0f
        return minOf(availableWidth, availableHeight)
    }

    fun isPartnerActivelyHolding(
        isHolding: Boolean,
        updatedAtMillis: Long,
        nowMillis: Long,
        leaseMs: Long = HOLD_LEASE_MS
    ): Boolean {
        if (!isHolding || updatedAtMillis <= 0L) return false
        return (nowMillis - updatedAtMillis) <= leaseMs
    }

    fun isBothHoldingSynced(
        myHolding: Boolean,
        partnerIsHolding: Boolean,
        partnerUpdatedAtMillis: Long,
        nowMillis: Long,
        leaseMs: Long = HOLD_LEASE_MS
    ): Boolean {
        return myHolding && isPartnerActivelyHolding(partnerIsHolding, partnerUpdatedAtMillis, nowMillis, leaseMs)
    }

    fun cursorDistance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    fun areCursorsTouching(
        myHolding: Boolean,
        myX: Float,
        myY: Float,
        partnerHolding: Boolean,
        partnerX: Float,
        partnerY: Float,
        matchDistance: Float = CURSOR_MATCH_DISTANCE
    ): Boolean {
        if (!myHolding || !partnerHolding) return false
        return cursorDistance(myX, myY, partnerX, partnerY) <= matchDistance
    }

    /**
     * Tam ekran dikdörtgen alanlarda (portre/yatay) görsel algı daireleriyle (yarıçap = min(W,H) * 0.11)
     * her yönde birebir piksel uyumlu çakışma kontrolü yapar.
     */
    fun areCursorsTouchingInViewport(
        myHolding: Boolean,
        myX: Float,
        myY: Float,
        partnerHolding: Boolean,
        partnerX: Float,
        partnerY: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        matchDistance: Float = CURSOR_MATCH_DISTANCE
    ): Boolean {
        if (!myHolding || !partnerHolding) return false
        val minDim = minOf(viewportWidth, viewportHeight)
        if (minDim <= 0f) {
            return areCursorsTouching(myHolding, myX, myY, partnerHolding, partnerX, partnerY, matchDistance)
        }
        val dx = (myX - partnerX) * (viewportWidth / minDim)
        val dy = (myY - partnerY) * (viewportHeight / minDim)
        return kotlin.math.sqrt(dx * dx + dy * dy) <= matchDistance
    }
}

/**
 * "Biz" sekmesinin kart sırası, görünürlüğü, tema ve motto özelleştirme kuralları.
 */
object HomeCustomizationPolicy {

    const val MAX_MOTTO_LENGTH = 60

    fun moveSection(
        current: HomeCustomization,
        section: HomeSectionType,
        delta: Int
    ): HomeCustomization {
        val list = current.normalizedOrder.toMutableList()
        val idx = list.indexOf(section)
        if (idx < 0) return current
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return current
        list.removeAt(idx)
        list.add(target, section)
        return current.copy(sectionOrder = list)
    }

    fun toggleVisibility(
        current: HomeCustomization,
        section: HomeSectionType
    ): HomeCustomization {
        val hidden = current.hiddenSections.toMutableSet()
        if (hidden.contains(section)) {
            hidden.remove(section)
        } else {
            // En az 1 bölüm görünür kalmalı
            val remainingVisible = current.normalizedOrder.count { it != section && !hidden.contains(it) }
            if (remainingVisible <= 0) return current
            hidden.add(section)
        }
        return current.copy(hiddenSections = hidden)
    }

    fun sanitizeMotto(raw: String): String =
        raw.replace('\n', ' ').replace('\r', ' ').trim().take(MAX_MOTTO_LENGTH)

    fun serialize(config: HomeCustomization): String {
        val orderStr = config.normalizedOrder.joinToString(",") { it.name }
        val hiddenStr = config.hiddenSections.joinToString(",") { it.name }
        val mottoClean = sanitizeMotto(config.customMotto)
        return buildString {
            append("order=").append(orderStr).append('\n')
            append("hidden=").append(hiddenStr).append('\n')
            append("theme=").append(config.themePreset.name).append('\n')
            append("compact=").append(config.compactMode).append('\n')
            append("bento=").append(config.bentoLayout).append('\n')
            append("avatars=").append(config.showProfileAvatars).append('\n')
            append("mergeMoments=").append(config.mergeRecentMoments).append('\n')
            append("heroStatus=").append(config.showStatusPillsInHero).append('\n')
            append("motto=").append(mottoClean)
        }
    }

    fun deserialize(raw: String?): HomeCustomization {
        if (raw.isNullOrBlank()) return HomeCustomization()
        val map = mutableMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val eq = line.indexOf('=')
            if (eq > 0) {
                map[line.substring(0, eq)] = line.substring(eq + 1)
            }
        }
        val rawOrderNames = map["order"]?.split(',')?.filter { it.isNotBlank() }?.toSet()
        val order = map["order"]
            ?.split(',')
            ?.mapNotNull { name -> HomeSectionType.entries.firstOrNull { it.name == name } }
            ?.takeIf { it.isNotEmpty() }
            ?: HomeSectionType.entries

        val parsedHidden = if (map.containsKey("hidden")) {
            map["hidden"]
                ?.split(',')
                ?.mapNotNull { name -> HomeSectionType.entries.firstOrNull { it.name == name } }
                ?.toMutableSet()
                ?: mutableSetOf()
        } else {
            HomeCustomization.DEFAULT_HIDDEN_SECTIONS.toMutableSet()
        }
        if (rawOrderNames != null && !rawOrderNames.contains(HomeSectionType.MINI_CALENDAR.name)) {
            parsedHidden.add(HomeSectionType.MINI_CALENDAR)
        }

        val theme = map["theme"]
            ?.let { name -> HomeThemePreset.entries.firstOrNull { it.name == name } }
            ?: HomeThemePreset.ROMANTIC_CORAL

        val compact = map["compact"] == "true"
        val bento = map["bento"]?.let { it != "false" } ?: true
        val avatars = map["avatars"]?.let { it != "false" } ?: true
        val mergeMoments = map["mergeMoments"]?.let { it != "false" } ?: true
        val heroStatus = map["heroStatus"]?.let { it != "false" } ?: true
        val motto = sanitizeMotto(map["motto"].orEmpty())

        val candidate = HomeCustomization(
            sectionOrder = order,
            hiddenSections = parsedHidden,
            themePreset = theme,
            customMotto = motto,
            compactMode = compact,
            bentoLayout = bento,
            showProfileAvatars = avatars,
            mergeRecentMoments = mergeMoments,
            showStatusPillsInHero = heroStatus
        )
        // Bozuk/tüm bölümleri gizli kayıt geldiyse ilk bölümü tekrar aç
        return if (candidate.hiddenSections.size >= HomeSectionType.entries.size) {
            candidate.copy(hiddenSections = HomeCustomization.DEFAULT_HIDDEN_SECTIONS)
        } else {
            candidate
        }
    }
}

sealed interface HomeLayoutBlock {
    data class Single(val section: HomeSectionType) : HomeLayoutBlock
    data class TwoColumnRow(val left: HomeSectionType, val right: HomeSectionType) : HomeLayoutBlock
    data class MergedMomentsShowcase(val defaultTab: HomeSectionType) : HomeLayoutBlock
}

object HomeBentoLayoutPolicy {
    fun buildBlocks(
        customization: HomeCustomization,
        allowMultiColumn: Boolean = true
    ): List<HomeLayoutBlock> {
        val visible = customization.visibleSections
        val visibleSet = visible.toSet()
        val useBento = customization.bentoLayout
        val canPair = useBento && allowMultiColumn
        val consumed = mutableSetOf<HomeSectionType>()
        val result = mutableListOf<HomeLayoutBlock>()

        for (section in visible) {
            if (consumed.contains(section)) continue
            when {
                canPair && (section == HomeSectionType.SECRET_TOUCH || section == HomeSectionType.MEAL_WATER) -> {
                    val partner = if (section == HomeSectionType.SECRET_TOUCH) {
                        HomeSectionType.MEAL_WATER
                    } else {
                        HomeSectionType.SECRET_TOUCH
                    }
                    if (visibleSet.contains(partner) && !consumed.contains(partner)) {
                        consumed.add(section)
                        consumed.add(partner)
                        result.add(HomeLayoutBlock.TwoColumnRow(left = section, right = partner))
                    } else {
                        consumed.add(section)
                        result.add(HomeLayoutBlock.Single(section))
                    }
                }

                canPair && (section == HomeSectionType.COUNTDOWN || section == HomeSectionType.DAILY_QUESTION) -> {
                    val partner = if (section == HomeSectionType.COUNTDOWN) {
                        HomeSectionType.DAILY_QUESTION
                    } else {
                        HomeSectionType.COUNTDOWN
                    }
                    if (visibleSet.contains(partner) && !consumed.contains(partner)) {
                        consumed.add(section)
                        consumed.add(partner)
                        result.add(HomeLayoutBlock.TwoColumnRow(left = section, right = partner))
                    } else {
                        consumed.add(section)
                        result.add(HomeLayoutBlock.Single(section))
                    }
                }

                useBento && customization.mergeRecentMoments &&
                    (section == HomeSectionType.LATEST_DOODLE || section == HomeSectionType.DAILY_PHOTO) -> {
                    val partner = if (section == HomeSectionType.LATEST_DOODLE) {
                        HomeSectionType.DAILY_PHOTO
                    } else {
                        HomeSectionType.LATEST_DOODLE
                    }
                    if (visibleSet.contains(partner) && !consumed.contains(partner)) {
                        consumed.add(section)
                        consumed.add(partner)
                        result.add(HomeLayoutBlock.MergedMomentsShowcase(defaultTab = section))
                    } else {
                        consumed.add(section)
                        result.add(HomeLayoutBlock.Single(section))
                    }
                }

                else -> {
                    consumed.add(section)
                    result.add(HomeLayoutBlock.Single(section))
                }
            }
        }
        return result
    }
}

/**
 * "Biz" ekranındaki kaydırılabilir fotoğraf kartı için hem kullanıcının hem eşinin
 * en güncel fotoğrafını (farklı günlerde atılmış olsalar bile) en yeniden eskiye sıralar.
 */
object HomePhotoShowcasePolicy {
    fun selectCoupleShowcasePhotos(photos: List<DailyPhotoItem>): List<DailyPhotoItem> {
        if (photos.isEmpty()) return emptyList()
        val sorted = photos.sortedByDescending { it.createdAtMillis }
        val latestPartner = sorted.firstOrNull { !it.isMine }
        val latestMine = sorted.firstOrNull { it.isMine }
        return listOfNotNull(latestPartner, latestMine).sortedByDescending { it.createdAtMillis }
    }
}

/**
 * "Biz" ekranındaki kaydırılabilir çizim kartı için hem kullanıcının hem eşinin
 * en güncel çizimini en yeniden eskiye sıralar.
 */
object HomeDoodleShowcasePolicy {
    fun selectCoupleShowcaseDoodles(doodles: List<DoodleItem>): List<DoodleItem> {
        if (doodles.isEmpty()) return emptyList()
        val sorted = doodles.sortedByDescending { it.createdAtMillis }
        val latestPartner = sorted.firstOrNull { !it.isMine }
        val latestMine = sorted.firstOrNull { it.isMine }
        return listOfNotNull(latestPartner, latestMine).sortedByDescending { it.createdAtMillis }
    }
}
