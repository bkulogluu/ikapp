package com.example.ikapp.core.data

import com.example.ikapp.core.model.CompanionType
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.roundToInt

object CompanionPolicy {
    private const val DAY_MS = 86_400_000L
    private const val GRACE_MS = 36L * 3_600_000L

    fun stageForPoints(carePoints: Int): Int = when {
        carePoints < 50 -> 1
        carePoints < 140 -> 2
        carePoints < 280 -> 3
        else -> 4
    }

    fun nextStageThreshold(stage: Int): Int = when (stage) {
        1 -> 50
        2 -> 140
        3 -> 280
        else -> 280
    }

    fun previousStageThreshold(stage: Int): Int = when (stage) {
        1 -> 0
        2 -> 50
        3 -> 140
        else -> 280
    }

    fun stageTitle(type: CompanionType, stage: Int): String = when (type) {
        CompanionType.PLANT -> when (stage) {
            1 -> "Tohum"
            2 -> "Minik Filiz"
            3 -> "Tomurcuk"
            else -> "Çiçek Açan Ağaç"
        }
        CompanionType.CAT -> when (stage) {
            1 -> "Uykucu Yavru"
            2 -> "Meraklı Pati"
            3 -> "Oyunbaz Kedi"
            else -> "Kraliyet Kedisi"
        }
    }

    fun computeDecayedHealth(
        storedHealth: Int,
        lastInteractionAt: Long,
        nowMillis: Long
    ): Int {
        val safeHealth = storedHealth.coerceIn(15, 100)
        if (lastInteractionAt <= 0L) return safeHealth
        val elapsed = nowMillis - lastInteractionAt
        if (elapsed <= GRACE_MS) return safeHealth
        val overdueDays = floor((elapsed - GRACE_MS).toDouble() / DAY_MS.toDouble()).toInt() + 1
        return (safeHealth - overdueDays * 15).coerceIn(15, 100)
    }

    fun isConsecutiveDay(prevDateKey: String?, currDateKey: String): Boolean {
        if (prevDateKey.isNullOrBlank() || prevDateKey == currDateKey) return false
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val prevMs = fmt.parse(prevDateKey)?.time ?: return false
            val currMs = fmt.parse(currDateKey)?.time ?: return false
            (currMs - prevMs) == DAY_MS
        }.getOrDefault(false)
    }
}

object TimeCapsulePolicy {
    fun isUnlocked(unlockAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return nowMillis >= unlockAtMillis
    }

    fun remainingTimeLabel(unlockAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = unlockAtMillis - nowMillis
        if (diff <= 0L) return "Açılmaya hazır ✨"
        val totalHours = (diff + 3_599_999L) / 3_600_000L
        val days = totalHours / 24L
        val hours = totalHours % 24L
        return when {
            days >= 30L -> {
                val months = days / 30L
                val remDays = days % 30L
                if (remDays > 0L) "$months ay $remDays gün kaldı" else "$months ay kaldı"
            }
            days > 0L -> if (hours > 0L) "$days gün $hours sa kaldı" else "$days gün kaldı"
            else -> "${hours.coerceAtLeast(1L)} saat kaldı"
        }
    }
}

object QuizMatchPolicy {
    fun computeMatchPercent(myAnswers: List<Int>, partnerAnswers: List<Int>): Int {
        val count = minOf(myAnswers.size, partnerAnswers.size)
        if (count == 0) return 0
        var matches = 0
        for (i in 0 until count) {
            if (myAnswers[i] == partnerAnswers[i]) matches++
        }
        return ((matches.toFloat() / count.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun matchComment(percent: Int): String = when {
        percent >= 80 -> "Ruh eşi enerjisi! Birbirinizi çok iyi okuyorsunuz ♡"
        percent >= 60 -> "Harika uyum! Küçük farklar sizi daha eğlenceli yapıyor."
        percent >= 40 -> "Tatlı bir denge! Sohbete bolca yeni konu çıktı."
        else -> "Zıt kutuplar birbirini çeker — hemen konuşmaya başlayın!"
    }
}
