package com.example.ikapp.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.data.CalendarPolicy
import com.example.ikapp.core.data.HomeDoodleShowcasePolicy
import com.example.ikapp.core.data.HomePhotoShowcasePolicy
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.model.CalendarCustomization
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CalendarOwnerScope
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.model.DailyQuestionState
import com.example.ikapp.core.model.DoodleItem
import com.example.ikapp.core.model.HomeSectionType
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.core.util.MediaHelper
import com.example.ikapp.feature.moments.MomentsSubTab
import com.example.ikapp.ui.theme.AccentButter
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.InkTertiary
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import com.example.ikapp.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private fun miniCalOwnerColors(
    scope: CalendarOwnerScope,
    customization: CalendarCustomization
): Pair<Color, Color> = when (scope) {
    CalendarOwnerScope.ME -> Color(customization.myColor.colorHex) to Color(customization.myColor.softHex)
    CalendarOwnerScope.PARTNER -> Color(customization.partnerColor.colorHex) to Color(customization.partnerColor.softHex)
    CalendarOwnerScope.BOTH -> Color(customization.sharedColor.colorHex) to Color(customization.sharedColor.softHex)
}

@Composable
internal fun HomeMiniCalendarCard(
    myName: String,
    partnerName: String,
    calendarEvents: List<CalendarEventItem>,
    countdownEvents: List<CountdownEvent>,
    calendarCustomization: CalendarCustomization,
    compactMode: Boolean,
    themeAccent: Color,
    themeSoft: Color,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { CalendarPolicy.dateKeyFromMillis(System.currentTimeMillis()) }
    val todayParsed = remember(todayKey) { CalendarPolicy.parseDateKey(todayKey)!! }

    var visibleYear by remember { mutableIntStateOf(todayParsed.year) }
    var visibleMonth by remember { mutableIntStateOf(todayParsed.month) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }

    val effectiveCountdowns = remember(countdownEvents, calendarCustomization.showCountdowns) {
        if (calendarCustomization.showCountdowns) countdownEvents else emptyList()
    }
    val monthGrid = remember(visibleYear, visibleMonth, todayKey) {
        CalendarPolicy.buildMonthGrid(visibleYear, visibleMonth, todayKey)
    }
    val selectedDayEvents = remember(calendarEvents, selectedDateKey) {
        CalendarPolicy.eventsForDate(calendarEvents, selectedDateKey)
    }
    val selectedDayCountdowns = remember(effectiveCountdowns, selectedDateKey) {
        CalendarPolicy.countdownsForDate(effectiveCountdowns, selectedDateKey)
    }

    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = if (compactMode) 10.dp else 12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Kompakt üst çubuk: Ay geçişi + kişisel renk noktaları + Takvim'e git
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = {
                        val (y, m) = CalendarPolicy.shiftMonth(visibleYear, visibleMonth, -1)
                        visibleYear = y
                        visibleMonth = m
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.ChevronLeft,
                        contentDescription = "Önceki ay",
                        tint = InkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = CalendarPolicy.formatTurkishMonthYear(visibleYear, visibleMonth),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedDateKey = todayKey
                            visibleYear = todayParsed.year
                            visibleMonth = todayParsed.month
                        }
                        .padding(horizontal = 2.dp)
                )
                IconButton(
                    onClick = {
                        val (y, m) = CalendarPolicy.shiftMonth(visibleYear, visibleMonth, 1)
                        visibleYear = y
                        visibleMonth = m
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.ChevronRight,
                        contentDescription = "Sonraki ay",
                        tint = InkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(
                        calendarCustomization.myColor.colorHex,
                        calendarCustomization.partnerColor.colorHex,
                        calendarCustomization.sharedColor.colorHex
                    ).forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                        )
                    }
                }
                Surface(
                    onClick = onOpenCalendar,
                    shape = RoundedCornerShape(12.dp),
                    color = themeSoft
                ) {
                    Text(
                        text = "Takvim →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = themeAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Haftanın günleri
        Row(modifier = Modifier.fillMaxWidth()) {
            CalendarPolicy.WEEKDAY_LABELS_SHORT.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (idx >= 5) themeAccent.copy(alpha = 0.85f) else InkTertiary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(3.dp))

        // Kompakt aylık ızgara
        val rows = remember(monthGrid) { monthGrid.chunked(7) }
        val cellHeight = if (compactMode) 26.dp else 28.dp

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    week.forEach { cell ->
                        val dayEvents = CalendarPolicy.eventsForDate(calendarEvents, cell.dateKey)
                        val activeScopes = remember(dayEvents) {
                            listOf(CalendarOwnerScope.ME, CalendarOwnerScope.PARTNER, CalendarOwnerScope.BOTH)
                                .filter { scope -> dayEvents.any { it.ownerScope == scope } }
                        }
                        val hasCountdown = effectiveCountdowns.any {
                            CalendarPolicy.dateKeyFromMillis(it.targetAtMillis) == cell.dateKey
                        }
                        val selected = cell.dateKey == selectedDateKey
                        val tintedBg = when {
                            selected -> InkPrimary
                            activeScopes.size == 1 && cell.inCurrentMonth ->
                                miniCalOwnerColors(activeScopes.first(), calendarCustomization).second.copy(alpha = 0.72f)
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(cellHeight)
                                .clip(RoundedCornerShape(9.dp))
                                .background(tintedBg)
                                .then(
                                    if (cell.isToday && !selected) {
                                        Modifier.border(1.2.dp, themeAccent, RoundedCornerShape(9.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedDateKey = cell.dateKey }
                                .alpha(if (cell.inCurrentMonth) 1f else 0.28f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${cell.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            color = when {
                                                selected -> Color.White
                                                cell.isToday -> themeAccent
                                                else -> InkPrimary
                                            },
                                            fontWeight = if (selected || cell.isToday || activeScopes.isNotEmpty()) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Medium
                                            }
                                        ),
                                        maxLines = 1
                                    )
                                    if (hasCountdown) {
                                        Text(
                                            text = "★",
                                            fontSize = 6.5.sp,
                                            color = if (selected) AccentButter else WarningAmber
                                        )
                                    }
                                }
                                if (activeScopes.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        activeScopes.forEach { scope ->
                                            val dotColor = if (selected) {
                                                miniCalOwnerColors(scope, calendarCustomization).first.copy(alpha = 0.95f)
                                            } else {
                                                miniCalOwnerColors(scope, calendarCustomization).first
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(3.5.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(7.dp))

        // Seçili günün sade özet şeridi
        Surface(
            onClick = onOpenCalendar,
            shape = RoundedCornerShape(14.dp),
            color = SurfacePill,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val shortDate = CalendarPolicy.formatShortTurkishDate(selectedDateKey)
                val previewCount = selectedDayEvents.size + selectedDayCountdowns.size
                if (previewCount == 0) {
                    Text(
                        text = "$shortDate • Bu gün boş — Plan eklemek için dokun",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = InkSecondary,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    val displayed = buildList {
                        selectedDayCountdowns.forEach { cd ->
                            add(Triple(WarningAmber, "★ ${cd.title}", ""))
                        }
                        selectedDayEvents.forEach { ev ->
                            val dot = miniCalOwnerColors(ev.ownerScope, calendarCustomization).first
                            val scopeLabel = when (ev.ownerScope) {
                                CalendarOwnerScope.ME -> myName.ifBlank { "Ben" }
                                CalendarOwnerScope.PARTNER -> partnerName.ifBlank { "Eşin" }
                                CalendarOwnerScope.BOTH -> "İkimiz"
                            }
                            val timeText = if (ev.isAllDay) scopeLabel else CalendarPolicy.formatEventTimeRange(ev)
                            add(Triple(dot, ev.title, timeText))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = shortDate,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = themeAccent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (displayed.size > 2) {
                            Text(
                                text = "+${displayed.size - 2} plan daha",
                                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary, fontSize = 10.sp)
                            )
                        }
                    }
                    displayed.take(2).forEach { (dotColor, title, meta) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = InkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = InkSecondary,
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BentoCountdownTile(
    primaryEvent: CountdownEvent?,
    nowMillis: Long,
    themeGradStart: Color,
    themeGradEnd: Color,
    onOpenCountdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenCountdown,
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(themeGradStart, themeGradEnd)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = IkappIcons.Calendar,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.24f)
                ) {
                    Text(
                        text = primaryEvent?.let { IkappFormatters.formatShortDate(it.targetAtMillis) } ?: "Ekle",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            if (primaryEvent != null) {
                val b = IkappFormatters.formatCountdownBreakdown(primaryEvent.targetAtMillis, nowMillis)
                Column {
                    Text(
                        text = if (b.days > 0) {
                            "${b.days} gün"
                        } else {
                            "%02d:%02d:%02d".format(b.hours, b.minutes, b.seconds)
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (b.days > 0) 24.sp else 20.sp
                        ),
                        maxLines = 1
                    )
                    if (b.days > 0) {
                        Text(
                            text = "%02d sa %02d dk".format(b.hours, b.minutes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.88f)
                            ),
                            maxLines = 1
                        )
                    }
                }
            } else {
                Text(
                    text = "Tarih Ekle",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1
                )
            }

            Text(
                text = primaryEvent?.title ?: "Bir sonraki buluşma",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun BentoDailyQuestionTile(
    todayQuestion: DailyQuestionState?,
    partnerName: String,
    accentColor: Color,
    onOpenDailyQuestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUnlocked = todayQuestion?.isUnlocked == true
    val statusLabel = when {
        isUnlocked -> "Açıldı ✓"
        todayQuestion?.myAnswer != null -> "Bekleniyor"
        todayQuestion?.partnerHasAnswered == true -> "$partnerName yazdı!"
        else -> "Cevapla"
    }
    val statusColor = if (isUnlocked) SuccessGreen else accentColor

    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(13.dp),
        onClick = onOpenDailyQuestion,
        modifier = modifier.height(132.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isUnlocked) IkappIcons.Unlock else IkappIcons.Lock,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = todayQuestion?.questionText ?: "Bugünün sorusunu gör",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = if (isUnlocked) "Okumak için dokun →" else "Cevabını yaz →",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

private sealed interface MergedDoodleSlide {
    data class Doodle(val item: DoodleItem) : MergedDoodleSlide
    data class Missing(val isMine: Boolean, val partnerName: String) : MergedDoodleSlide
}

private sealed interface MergedPhotoSlide {
    data class Photo(val item: DailyPhotoItem) : MergedPhotoSlide
    data class Missing(val isMine: Boolean, val partnerName: String) : MergedPhotoSlide
}

@Composable
internal fun HomeMergedMomentsCard(
    defaultTab: HomeSectionType,
    doodles: List<DoodleItem>,
    dailyPhotos: List<DailyPhotoItem>,
    partnerName: String,
    cardPadding: PaddingValues,
    accentColor: Color,
    softColor: Color,
    onOpenMoments: (MomentsSubTab) -> Unit,
    onToggleDoodleFavorite: (String) -> Unit,
    onTogglePhotoFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(defaultTab) {
        mutableStateOf(
            if (defaultTab == HomeSectionType.DAILY_PHOTO) {
                HomeSectionType.DAILY_PHOTO
            } else {
                HomeSectionType.LATEST_DOODLE
            }
        )
    }
    val timeFormatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("tr-TR")) }
    val showcaseDoodles = remember(doodles) {
        HomeDoodleShowcasePolicy.selectCoupleShowcaseDoodles(doodles)
    }
    val doodleSlides = remember(showcaseDoodles, partnerName) {
        when {
            showcaseDoodles.isEmpty() -> emptyList()
            showcaseDoodles.size >= 2 -> showcaseDoodles.map { MergedDoodleSlide.Doodle(it) }
            else -> {
                val only = showcaseDoodles.first()
                listOf(
                    MergedDoodleSlide.Doodle(only),
                    MergedDoodleSlide.Missing(isMine = !only.isMine, partnerName = partnerName)
                )
            }
        }
    }
    val showcasePhotos = remember(dailyPhotos) {
        HomePhotoShowcasePolicy.selectCoupleShowcasePhotos(dailyPhotos)
    }
    val photoSlides = remember(showcasePhotos, partnerName) {
        when {
            showcasePhotos.isEmpty() -> emptyList()
            showcasePhotos.size >= 2 -> showcasePhotos.map { MergedPhotoSlide.Photo(it) }
            else -> {
                val only = showcasePhotos.first()
                listOf(
                    MergedPhotoSlide.Photo(only),
                    MergedPhotoSlide.Missing(isMine = !only.isMine, partnerName = partnerName)
                )
            }
        }
    }

    GlassCard(
        cornerRadius = 28.dp,
        contentPadding = cardPadding,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfacePill
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(
                        HomeSectionType.LATEST_DOODLE to "Çizim",
                        HomeSectionType.DAILY_PHOTO to "Fotoğraf"
                    ).forEach { (tab, label) ->
                        val active = selectedTab == tab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) Color.White else Color.Transparent)
                                .clickable { selectedTab = tab }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (active) InkPrimary else InkSecondary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text(
                text = if (selectedTab == HomeSectionType.LATEST_DOODLE) "Çiz →" else "Paylaş →",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onOpenMoments(
                            if (selectedTab == HomeSectionType.LATEST_DOODLE) {
                                MomentsSubTab.DOODLE
                            } else {
                                MomentsSubTab.PHOTO
                            }
                        )
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "mergedMomentsTab"
        ) { tab ->
            if (tab == HomeSectionType.LATEST_DOODLE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMoments(MomentsSubTab.DOODLE) }
                ) {
                    if (doodleSlides.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfacePill)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = IkappIcons.Brush,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "$partnerName için ilk karalamanı bırakmak için dokun 🎨",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        val doodlePagerState = rememberPagerState(pageCount = { doodleSlides.size })
                        val doodlePagerScope = rememberCoroutineScope()
                        HorizontalPager(
                            state = doodlePagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { pageIndex ->
                            when (val slide = doodleSlides[pageIndex]) {
                                is MergedDoodleSlide.Doodle -> {
                                    val bmp = remember(slide.item.id, slide.item.createdAtMillis) {
                                        MediaHelper.decodeBase64ToBitmap(slide.item.imageBase64)
                                    }
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 10f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(Color(MediaHelper.DOODLE_BG_COLOR))
                                                .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp))
                                        ) {
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = slide.item.note.ifBlank { "Son çizim" },
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color(0xAA1F1926),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = "${if (slide.item.isMine) "Sen" else slide.item.senderName} • ${timeFormatter.format(Date(slide.item.createdAtMillis))}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 10.sp
                                                    ),
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = { onToggleDoodleFavorite(slide.item.id) },
                                                shape = CircleShape,
                                                color = Color.White.copy(alpha = 0.92f),
                                                shadowElevation = 3.dp,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                                    .size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (slide.item.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                                                        contentDescription = if (slide.item.isFavorite) "Favoriden çıkar" else "Favorile",
                                                        tint = accentColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (slide.item.note.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = "“${slide.item.note}”",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = InkPrimary,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                is MergedDoodleSlide.Missing -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 10f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(SurfacePill)
                                            .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = IkappIcons.Brush,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Text(
                                                text = if (slide.isMine) {
                                                    "Sen henüz çizim bırakmadın"
                                                } else {
                                                    "${slide.partnerName} henüz çizim bırakmadı"
                                                },
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = InkPrimary,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = if (slide.isMine) {
                                                    "İlk karalamanı çizmek için dokun 🎨"
                                                } else {
                                                    "Çizdiğinde burada görünecek ♡"
                                                },
                                                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (doodleSlides.size > 1) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                doodleSlides.forEachIndexed { idx, _ ->
                                    val selected = idx == doodlePagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .height(7.dp)
                                            .width(if (selected) 22.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) accentColor else softColor)
                                            .clickable {
                                                doodlePagerScope.launch { doodlePagerState.animateScrollToPage(idx) }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMoments(MomentsSubTab.PHOTO) }
                ) {
                    if (photoSlides.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfacePill)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = IkappIcons.Camera,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "$partnerName ile günün ilk anlık karesini paylaşmak için dokun 📸",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        val pagerState = rememberPagerState(pageCount = { photoSlides.size })
                        val pagerScope = rememberCoroutineScope()
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { pageIndex ->
                            when (val slide = photoSlides[pageIndex]) {
                                is MergedPhotoSlide.Photo -> {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        HomePhotoFrame(
                                            photo = slide.item,
                                            aspectRatio = 16f / 10f,
                                            accentColor = accentColor,
                                            onToggleFavorite = { onTogglePhotoFavorite(slide.item.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (slide.item.caption.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = slide.item.caption,
                                                style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                is MergedPhotoSlide.Missing -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 10f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(SurfacePill)
                                            .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = IkappIcons.Camera,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Text(
                                                text = if (slide.isMine) {
                                                    "Sen henüz fotoğraf paylaşmadın"
                                                } else {
                                                    "${slide.partnerName} henüz fotoğraf paylaşmadı"
                                                },
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = InkPrimary,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (photoSlides.size > 1) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                photoSlides.forEachIndexed { idx, _ ->
                                    val selected = idx == pagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .height(7.dp)
                                            .width(if (selected) 22.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) accentColor else softColor)
                                            .clickable {
                                                pagerScope.launch { pagerState.animateScrollToPage(idx) }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
