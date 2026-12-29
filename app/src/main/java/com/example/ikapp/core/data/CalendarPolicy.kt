package com.example.ikapp.core.data

import com.example.ikapp.core.model.CalendarAvailability
import com.example.ikapp.core.model.CalendarCategory
import com.example.ikapp.core.model.CalendarCustomization
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CalendarOwnerScope
import com.example.ikapp.core.model.CalendarPersonalColor
import com.example.ikapp.core.model.CalendarRecurrence
import com.example.ikapp.core.model.CalendarSectionType
import com.example.ikapp.core.model.CountdownEvent
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min

data class ParsedDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
)

data class CalendarDayCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val inCurrentMonth: Boolean,
    val isToday: Boolean,
    val isWeekend: Boolean
)

data class DayAvailabilitySummary(
    val myBusy: Boolean,
    val partnerBusy: Boolean,
    val hasSharedPlan: Boolean,
    val isMutualFree: Boolean,
    val hasTimedConflict: Boolean,
    val hasHolidayOrFreeMarker: Boolean
)

data class FreeDateWindow(
    val startDateKey: String,
    val endDateKey: String,
    val dayCount: Int,
    val hasHolidayOrFreeMarker: Boolean
)

/**
 * API 24+ uyumlu (java.time gerektirmeyen), saf Kotlin ortak takvim tarih ve eşleştirme motoru.
 * DST kaymalarını önlemek için tüm tarih aritmetiği UTC öğlen (12:00) referansıyla yapılır.
 */
object CalendarPolicy {

    private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")
    private val TURKISH_MONTHS = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )
    private val TURKISH_MONTHS_SHORT = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"
    )
    private val TURKISH_WEEKDAYS_FULL = listOf(
        "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"
    )
    val WEEKDAY_LABELS_SHORT = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

    fun parseDateKey(raw: String): ParsedDate? {
        val parts = raw.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1970..2200 || m !in 1..12) return null
        val maxDay = daysInMonth(y, m)
        if (d !in 1..maxDay) return null
        return ParsedDate(y, m, d)
    }

    fun formatDateKey(year: Int, month1Based: Int, day: Int): String {
        val m = month1Based.coerceIn(1, 12)
        val d = day.coerceIn(1, daysInMonth(year, m))
        return String.format(Locale.US, "%04d-%02d-%02d", year, m, d)
    }

    fun dateKeyFromMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return formatDateKey(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dateKeyToNoonMillis(dateKey: String, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val parsed = parseDateKey(dateKey) ?: return System.currentTimeMillis()
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(parsed.year, parsed.month - 1, parsed.day, 12, 0, 0)
        }.timeInMillis
    }

    fun daysInMonth(year: Int, month1Based: Int): Int {
        val cal = Calendar.getInstance(UTC_TZ).apply {
            clear()
            set(year, month1Based - 1, 1, 12, 0, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** 1 = Pazartesi .. 7 = Pazar */
    fun dayOfWeekMondayFirst(dateKey: String): Int {
        val cal = utcNoonCalendar(dateKey) ?: return 1
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun daysBetween(startDateKey: String, endDateKey: String): Long {
        val s = utcNoonCalendar(startDateKey) ?: return 0L
        val e = utcNoonCalendar(endDateKey) ?: return 0L
        return (e.timeInMillis - s.timeInMillis) / 86_400_000L
    }

    fun addDays(dateKey: String, deltaDays: Int): String {
        val cal = utcNoonCalendar(dateKey) ?: return dateKey
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatDateKey(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun shiftMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance(UTC_TZ).apply {
            clear()
            set(year, month1Based - 1, 1, 12, 0, 0)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun formatTurkishMonthYear(year: Int, month1Based: Int): String {
        val name = TURKISH_MONTHS.getOrElse(month1Based - 1) { "" }
        return "$name $year"
    }

    fun formatTurkishFullDate(dateKey: String): String {
        val p = parseDateKey(dateKey) ?: return dateKey
        val month = TURKISH_MONTHS.getOrElse(p.month - 1) { "" }
        val dow = TURKISH_WEEKDAYS_FULL.getOrElse(dayOfWeekMondayFirst(dateKey) - 1) { "" }
        return "${p.day} $month ${p.year} • $dow"
    }

    fun formatShortTurkishDate(dateKey: String): String {
        val p = parseDateKey(dateKey) ?: return dateKey
        val month = TURKISH_MONTHS_SHORT.getOrElse(p.month - 1) { "" }
        return "${p.day} $month"
    }

    fun formatMinutesOfDay(minutes: Int?): String {
        if (minutes == null) return "--:--"
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
    }

    fun formatDurationLabel(startMin: Int?, endMin: Int?): String {
        if (startMin == null || endMin == null || endMin <= startMin) return ""
        val total = endMin - startMin
        val h = total / 60
        val m = total % 60
        return when {
            h > 0 && m > 0 -> "$h sa $m dk"
            h > 0 -> "$h sa"
            else -> "$m dk"
        }
    }

    fun formatEventTimeRange(event: CalendarEventItem): String {
        if (event.isAllDay || event.startTimeMinutes == null) return "Tüm gün"
        val start = formatMinutesOfDay(event.startTimeMinutes)
        return if (event.endTimeMinutes != null) {
            val base = "$start – ${formatMinutesOfDay(event.endTimeMinutes)}"
            val dur = if (event.startDateKey == event.endDateKey) {
                formatDurationLabel(event.startTimeMinutes, event.endTimeMinutes)
            } else ""
            if (dur.isNotEmpty()) "$base • $dur" else base
        } else {
            start
        }
    }

    fun combineDateAndMinutes(
        dateKey: String,
        minutesOfDay: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val parsed = parseDateKey(dateKey) ?: return System.currentTimeMillis()
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(parsed.year, parsed.month - 1, parsed.day, clamped / 60, clamped % 60, 0)
        }.timeInMillis
    }

    fun formatCountdownTimeRange(
        targetAtMillis: Long,
        endAtMillis: Long?,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        val startCal = Calendar.getInstance(timeZone).apply { timeInMillis = targetAtMillis }
        val startMin = startCal.get(Calendar.HOUR_OF_DAY) * 60 + startCal.get(Calendar.MINUTE)
        if (endAtMillis != null && endAtMillis > targetAtMillis) {
            val endCal = Calendar.getInstance(timeZone).apply { timeInMillis = endAtMillis }
            val endMin = endCal.get(Calendar.HOUR_OF_DAY) * 60 + endCal.get(Calendar.MINUTE)
            val startStr = formatMinutesOfDay(startMin)
            val endStr = formatMinutesOfDay(endMin)
            val diffMinutes = ((endAtMillis - targetAtMillis) / 60_000L).toInt()
            val dur = if (diffMinutes in 1..(24 * 60 - 1)) {
                formatDurationLabel(0, diffMinutes)
            } else ""
            return if (dur.isNotEmpty()) "$startStr – $endStr • $dur" else "$startStr – $endStr"
        }
        return if (startMin != 0) formatMinutesOfDay(startMin) else null
    }

    fun buildMonthGrid(year: Int, month1Based: Int, todayKey: String): List<CalendarDayCell> {
        val firstKey = formatDateKey(year, month1Based, 1)
        val firstDow = dayOfWeekMondayFirst(firstKey) // 1..7
        val startOffset = -(firstDow - 1)
        return buildList(42) {
            for (i in 0 until 42) {
                val cellKey = addDays(firstKey, startOffset + i)
                val parsed = parseDateKey(cellKey) ?: continue
                val dow = dayOfWeekMondayFirst(cellKey)
                add(
                    CalendarDayCell(
                        dateKey = cellKey,
                        dayOfMonth = parsed.day,
                        inCurrentMonth = parsed.year == year && parsed.month == month1Based,
                        isToday = cellKey == todayKey,
                        isWeekend = dow >= 6
                    )
                )
            }
        }
    }

    fun buildWeekDays(anchorDateKey: String, todayKey: String): List<CalendarDayCell> {
        val anchorParsed = parseDateKey(anchorDateKey)
        val dow = dayOfWeekMondayFirst(anchorDateKey)
        val mondayKey = addDays(anchorDateKey, -(dow - 1))
        return buildList(7) {
            for (i in 0 until 7) {
                val key = addDays(mondayKey, i)
                val parsed = parseDateKey(key) ?: continue
                add(
                    CalendarDayCell(
                        dateKey = key,
                        dayOfMonth = parsed.day,
                        inCurrentMonth = anchorParsed == null || (parsed.year == anchorParsed.year && parsed.month == anchorParsed.month),
                        isToday = key == todayKey,
                        isWeekend = i >= 5
                    )
                )
            }
        }
    }

    fun occursOnDate(event: CalendarEventItem, dateKey: String): Boolean {
        val start = parseDateKey(event.startDateKey) ?: return false
        val end = parseDateKey(event.endDateKey)?.takeIf {
            daysBetween(event.startDateKey, event.endDateKey) >= 0L
        } ?: start
        if (parseDateKey(dateKey) == null) return false

        val normalizedStart = formatDateKey(start.year, start.month, start.day)
        val normalizedEnd = formatDateKey(end.year, end.month, end.day)
        if (dateKey < normalizedStart) return false

        val spanDays = max(0L, daysBetween(normalizedStart, normalizedEnd)).toInt()

        return when (event.recurrence) {
            CalendarRecurrence.NONE -> dateKey <= normalizedEnd

            CalendarRecurrence.WEEKLY -> {
                val diff = daysBetween(normalizedStart, dateKey)
                val mod = ((diff % 7L) + 7L) % 7L
                mod <= spanDays.toLong()
            }

            CalendarRecurrence.MONTHLY -> {
                val target = parseDateKey(dateKey) ?: return false
                val prevMonth = shiftMonth(target.year, target.month, -1)
                val candidates = listOf(prevMonth, target.year to target.month)
                candidates.any { (cy, cm) ->
                    val occDay = min(start.day, daysInMonth(cy, cm))
                    val occStart = formatDateKey(cy, cm, occDay)
                    if (occStart < normalizedStart) return@any false
                    val occEnd = addDays(occStart, spanDays)
                    dateKey in occStart..occEnd
                }
            }

            CalendarRecurrence.YEARLY -> {
                val target = parseDateKey(dateKey) ?: return false
                val candidateYears = listOf(target.year - 1, target.year)
                candidateYears.any { cy ->
                    val occDay = min(start.day, daysInMonth(cy, start.month))
                    val occStart = formatDateKey(cy, start.month, occDay)
                    if (occStart < normalizedStart) return@any false
                    val occEnd = addDays(occStart, spanDays)
                    dateKey in occStart..occEnd
                }
            }
        }
    }

    fun eventsForDate(events: List<CalendarEventItem>, dateKey: String): List<CalendarEventItem> {
        return events
            .filter { occursOnDate(it, dateKey) }
            .sortedWith(
                compareBy<CalendarEventItem> { it.isCompleted }
                    .thenByDescending { it.isAllDay }
                    .thenBy { it.startTimeMinutes ?: Int.MAX_VALUE }
                    .thenBy { it.title.lowercase(Locale.forLanguageTag("tr-TR")) }
            )
    }

    fun countdownsForDate(countdowns: List<CountdownEvent>, dateKey: String): List<CountdownEvent> {
        return countdowns
            .filter { dateKeyFromMillis(it.targetAtMillis) == dateKey }
            .sortedBy { it.targetAtMillis }
    }

    fun evaluateDayStatus(eventsOnDay: List<CalendarEventItem>): DayAvailabilitySummary {
        val active = eventsOnDay.filterNot { it.isCompleted }
        val myBusy = active.any {
            it.availability == CalendarAvailability.BUSY &&
                (it.ownerScope == CalendarOwnerScope.ME || it.ownerScope == CalendarOwnerScope.BOTH)
        }
        val partnerBusy = active.any {
            it.availability == CalendarAvailability.BUSY &&
                (it.ownerScope == CalendarOwnerScope.PARTNER || it.ownerScope == CalendarOwnerScope.BOTH)
        }
        val hasSharedPlan = active.any {
            it.ownerScope == CalendarOwnerScope.BOTH || it.category == CalendarCategory.MEETING
        }
        val hasHolidayOrFreeMarker = active.any {
            it.category == CalendarCategory.HOLIDAY || it.availability == CalendarAvailability.FREE
        }
        val timed = active.filter {
            !it.isAllDay && it.startTimeMinutes != null && it.endTimeMinutes != null && it.endTimeMinutes > it.startTimeMinutes
        }
        var hasTimedConflict = false
        for (i in timed.indices) {
            for (j in i + 1 until timed.size) {
                val a = timed[i]
                val b = timed[j]
                if (a.startTimeMinutes!! < b.endTimeMinutes!! && b.startTimeMinutes!! < a.endTimeMinutes!!) {
                    hasTimedConflict = true
                    break
                }
            }
            if (hasTimedConflict) break
        }
        return DayAvailabilitySummary(
            myBusy = myBusy,
            partnerBusy = partnerBusy,
            hasSharedPlan = hasSharedPlan,
            isMutualFree = !myBusy && !partnerBusy,
            hasTimedConflict = hasTimedConflict,
            hasHolidayOrFreeMarker = hasHolidayOrFreeMarker
        )
    }

    fun findMutualFreeWindows(
        events: List<CalendarEventItem>,
        startDateKey: String,
        horizonDays: Int = 30
    ): List<FreeDateWindow> {
        val windows = mutableListOf<FreeDateWindow>()
        var runStart: String? = null
        var runEnd: String? = null
        var runCount = 0
        var runHasMarker = false

        for (i in 0 until horizonDays) {
            val dayKey = addDays(startDateKey, i)
            val status = evaluateDayStatus(eventsForDate(events, dayKey))
            if (status.isMutualFree) {
                if (runStart == null) {
                    runStart = dayKey
                    runCount = 0
                    runHasMarker = false
                }
                runEnd = dayKey
                runCount++
                if (status.hasHolidayOrFreeMarker) runHasMarker = true
            } else if (runStart != null && runEnd != null) {
                windows.add(FreeDateWindow(runStart, runEnd, runCount, runHasMarker))
                runStart = null
                runEnd = null
                runCount = 0
                runHasMarker = false
            }
        }
        if (runStart != null && runEnd != null) {
            windows.add(FreeDateWindow(runStart, runEnd, runCount, runHasMarker))
        }
        return windows
    }

    fun pickBestFreeWindow(windows: List<FreeDateWindow>): FreeDateWindow? {
        return windows.firstOrNull { it.hasHolidayOrFreeMarker && it.dayCount >= 2 }
            ?: windows.firstOrNull { it.hasHolidayOrFreeMarker }
            ?: windows.firstOrNull { it.dayCount >= 2 }
            ?: windows.firstOrNull()
    }

    private fun utcNoonCalendar(dateKey: String): Calendar? {
        val p = parseDateKey(dateKey) ?: return null
        return Calendar.getInstance(UTC_TZ).apply {
            clear()
            set(p.year, p.month - 1, p.day, 12, 0, 0)
        }
    }
}

/**
 * Ortak Takvim sekmesinin kart sırası, görünürlüğü, tema ve görünüm tercihleri.
 */
object CalendarCustomizationPolicy {

    fun moveSection(
        current: CalendarCustomization,
        section: CalendarSectionType,
        delta: Int
    ): CalendarCustomization {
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
        current: CalendarCustomization,
        section: CalendarSectionType
    ): CalendarCustomization {
        val hidden = current.hiddenSections.toMutableSet()
        if (hidden.contains(section)) {
            hidden.remove(section)
        } else {
            val remainingVisible = current.normalizedOrder.count { it != section && !hidden.contains(it) }
            if (remainingVisible <= 0) return current
            hidden.add(section)
        }
        return current.copy(hiddenSections = hidden)
    }

    fun serialize(config: CalendarCustomization): String {
        val orderStr = config.normalizedOrder.joinToString(",") { it.name }
        val hiddenStr = config.hiddenSections.joinToString(",") { it.name }
        return buildString {
            append("order=").append(orderStr).append('\n')
            append("hidden=").append(hiddenStr).append('\n')
            append("myColor=").append(config.myColor.name).append('\n')
            append("partnerColor=").append(config.partnerColor.name).append('\n')
            append("sharedColor=").append(config.sharedColor.name).append('\n')
            append("showCountdowns=").append(config.showCountdowns).append('\n')
            append("compact=").append(config.compactMode)
        }
    }

    fun deserialize(raw: String?): CalendarCustomization {
        if (raw.isNullOrBlank()) return CalendarCustomization()
        val map = mutableMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val eq = line.indexOf('=')
            if (eq > 0) {
                map[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
            }
        }
        val order = map["order"]
            ?.split(",")
            ?.mapNotNull { token -> CalendarSectionType.entries.firstOrNull { it.name == token } }
            ?.ifEmpty { CalendarSectionType.entries }
            ?: CalendarSectionType.entries
        val hidden = map["hidden"]
            ?.split(",")
            ?.mapNotNull { token -> CalendarSectionType.entries.firstOrNull { it.name == token } }
            ?.toSet()
            ?: emptySet()
        val myColor = map["myColor"]
            ?.let { token -> CalendarPersonalColor.entries.firstOrNull { it.name == token } }
            ?: CalendarPersonalColor.CORAL
        val partnerColor = map["partnerColor"]
            ?.let { token -> CalendarPersonalColor.entries.firstOrNull { it.name == token } }
            ?: CalendarPersonalColor.LAVENDER
        val sharedColor = map["sharedColor"]
            ?.let { token -> CalendarPersonalColor.entries.firstOrNull { it.name == token } }
            ?: CalendarPersonalColor.MINT
        val showCountdowns = map["showCountdowns"]?.toBooleanStrictOrNull() ?: true
        val compact = map["compact"]?.toBooleanStrictOrNull() ?: false

        val normalizedHidden = if (order.all { hidden.contains(it) }) emptySet() else hidden
        return CalendarCustomization(
            sectionOrder = order,
            hiddenSections = normalizedHidden,
            myColor = myColor,
            partnerColor = partnerColor,
            sharedColor = sharedColor,
            showCountdowns = showCountdowns,
            compactMode = compact
        )
    }
}
