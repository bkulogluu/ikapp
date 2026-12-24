package com.example.ikapp.core.util

import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class CountdownBreakdown(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isPast: Boolean
)

object IkappFormatters {

    private const val EARTH_RADIUS_KM = 6371.0
    private val trLocale = Locale.forLanguageTag("tr-TR")
    private val secureRandom = SecureRandom()

    /**
     * İki koordinat arasındaki kuş uçuşu mesafeyi km cinsinden hesaplar (Haversine).
     */
    fun calculateDistanceKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Int {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (EARTH_RADIUS_KM * c).roundToInt()
    }

    /**
     * İki saat dilimi arasındaki farkı okunabilir Türkçe metin olarak döner.
     */
    fun calculateTimeDifferenceLabel(
        myTimezoneId: String,
        partnerTimezoneId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val myTz = TimeZone.getTimeZone(myTimezoneId)
        val partnerTz = TimeZone.getTimeZone(partnerTimezoneId)
        val diffMillis = partnerTz.getOffset(nowMillis) - myTz.getOffset(nowMillis)
        val diffHours = diffMillis / (1000 * 60 * 60)
        return when {
            diffHours == 0 -> "Aynı saat"
            diffHours > 0 -> "+$diffHours sa"
            else -> "$diffHours sa"
        }
    }

    /**
     * Hedef tarihe kalan (veya üzerinden geçen) gün, saat, dakika ve saniyeyi ayırır.
     */
    fun formatCountdownBreakdown(
        targetMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): CountdownBreakdown {
        val rawDiff = targetMillis - nowMillis
        val isPast = rawDiff < 0
        val totalSeconds = abs(rawDiff) / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return CountdownBreakdown(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            isPast = isPast
        )
    }

    fun formatDistanceKm(distanceKm: Int): String {
        return when {
            distanceKm <= 1 -> "Yan yana"
            distanceKm >= 1000 -> String.format(trLocale, "%,d km", distanceKm)
            else -> "$distanceKm km"
        }
    }

    fun formatTurkishDate(millis: Long): String {
        return SimpleDateFormat("d MMMM yyyy", trLocale).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("d MMM yyyy", trLocale).format(Date(millis))
    }

    fun formatDateKey(millis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun formatLocalTime(timezoneId: String, nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("HH:mm", trLocale)
        fmt.timeZone = TimeZone.getTimeZone(timezoneId)
        return fmt.format(Date(nowMillis))
    }

    fun formatMmSs(remainingMillis: Long): String {
        val clamped = remainingMillis.coerceAtLeast(0L) / 1000L
        val m = clamped / 60L
        val s = clamped % 60L
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun generateSixDigitCode(randomProvider: () -> Int = { secureRandom.nextInt(1_000_000) }): String {
        val value = abs(randomProvider()) % 1_000_000
        return String.format(Locale.US, "%06d", value)
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 5
    }

    fun isValidPairingCode(code: String): Boolean {
        return code.length == 6 && code.all { it.isDigit() }
    }
}
