package com.example.ikapp.core.data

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
    const val CURSOR_SENSOR_RADIUS = 0.11f
    const val CURSOR_MATCH_DISTANCE = CURSOR_SENSOR_RADIUS * 2f
    const val CURSOR_BADGE_RATIO = 0.145f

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
